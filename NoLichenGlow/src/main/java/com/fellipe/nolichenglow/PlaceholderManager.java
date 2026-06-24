package com.fellipe.nolichenglow;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Chunk;
import org.bukkit.ChunkSnapshot;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlaceholderManager {
    private static final String RECORD_SEPARATOR = "\n";

    private final JavaPlugin plugin;
    private final NamespacedKey recordsKey;
    private final NamespacedKey migratedKey;
    private final BlockRegistry blockRegistry;
    private final Set<Long> migratingChunks = ConcurrentHashMap.newKeySet();

    public PlaceholderManager(JavaPlugin plugin, NamespacedKey recordsKey, NamespacedKey migratedKey, BlockRegistry blockRegistry) {
        this.plugin = plugin;
        this.recordsKey = recordsKey;
        this.migratedKey = migratedKey;
        this.blockRegistry = blockRegistry;
    }

    public void replacePlacedBlock(Block block, Material originalBlock, BlockData originalData) {
        Set<BlockFace> faces = extractFaces(originalData);
        applyPlaceholder(block, faces, isWaterlogged(originalData));
        upsertRecord(block.getChunk(), fromBlock(block, originalBlock, faces));
    }

    public Optional<PlaceholderRecord> removeIfManaged(Block block) {
        Chunk chunk = block.getChunk();
        Map<String, PlaceholderRecord> records = readRecords(chunk);
        PlaceholderRecord record = fromBlock(block, block.getType(), Set.of());
        PlaceholderRecord removed = records.remove(key(record));
        if (removed == null) {
            return Optional.empty();
        }
        writeRecords(chunk, records.values());
        return Optional.of(removed);
    }

    public void reassertAndMigrate(Chunk chunk) {
        reassertExisting(chunk);

        if (isMigrated(chunk)) {
            return;
        }
        // Guard against scheduling a second scan if the chunk reloads before the
        // first one finishes (it is only marked migrated once the scan applies).
        if (!migratingChunks.add(chunk.getChunkKey())) {
            return;
        }

        // Capture the chunk once on the main thread (a fast bulk copy), then do the
        // full-volume scan off-thread so chunk loading never blocks the server.
        ChunkSnapshot snapshot = chunk.getChunkSnapshot(false, false, false);
        World world = chunk.getWorld();
        int chunkX = chunk.getX();
        int chunkZ = chunk.getZ();
        long chunkKey = chunk.getChunkKey();

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            List<PlaceholderRecord> candidates = scanSnapshot(snapshot, world);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                try {
                    applyMigration(world, chunkX, chunkZ, candidates);
                } finally {
                    migratingChunks.remove(chunkKey);
                }
            });
        });
    }

    private void reassertExisting(Chunk chunk) {
        Map<String, PlaceholderRecord> records = readRecords(chunk);
        List<String> stale = new ArrayList<>();
        for (Map.Entry<String, PlaceholderRecord> entry : records.entrySet()) {
            PlaceholderRecord record = entry.getValue();
            Block block = blockAt(chunk, record);
            Material type = block.getType();
            if (type == blockRegistry.placeholderBlock()) {
                // Already our placeholder (the world save persists it); nothing to do.
                continue;
            }
            if (blockRegistry.shouldReplace(type)) {
                // A real source block reappeared at a tracked spot; re-disguise it.
                BlockData data = block.getBlockData();
                applyPlaceholder(block, extractFaces(data), isWaterlogged(data));
                continue;
            }
            // The placeholder was removed/changed by something we don't intercept
            // (explosion, piston, liquid, fire, external edit). Stop tracking it
            // instead of resurrecting the placeholder onto whatever is there now.
            stale.add(entry.getKey());
        }
        if (!stale.isEmpty()) {
            stale.forEach(records::remove);
            writeRecords(chunk, records.values());
        }
    }

    // Reads only the snapshot; safe to run off the main thread. Empty sections
    // (sky, untouched bands) are skipped so most of the volume is never visited.
    private List<PlaceholderRecord> scanSnapshot(ChunkSnapshot snapshot, World world) {
        List<PlaceholderRecord> found = new ArrayList<>();
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();
        for (int baseY = minY; baseY < maxY; baseY += 16) {
            if (snapshot.isSectionEmpty(Math.floorDiv(baseY, 16))) {
                continue;
            }
            int top = Math.min(baseY + 16, maxY);
            for (int y = baseY; y < top; y++) {
                for (int x = 0; x < 16; x++) {
                    for (int z = 0; z < 16; z++) {
                        Material material = snapshot.getBlockType(x, y, z);
                        if (!blockRegistry.shouldReplace(material)) {
                            continue;
                        }
                        Set<BlockFace> faces = extractFaces(snapshot.getBlockData(x, y, z));
                        found.add(new PlaceholderRecord(x, y, z, material, faces));
                    }
                }
            }
        }
        return found;
    }

    // Applies the candidates found by the off-thread scan; runs on the main thread.
    private void applyMigration(World world, int chunkX, int chunkZ, List<PlaceholderRecord> candidates) {
        if (!world.isChunkLoaded(chunkX, chunkZ)) {
            // Chunk unloaded before we could apply; stays unmigrated and retries on next load.
            return;
        }
        Chunk chunk = world.getChunkAt(chunkX, chunkZ);
        if (isMigrated(chunk)) {
            return;
        }

        Map<String, PlaceholderRecord> records = readRecords(chunk);
        int migrated = 0;
        for (PlaceholderRecord candidate : candidates) {
            Block block = chunk.getBlock(candidate.localX(), candidate.y(), candidate.localZ());
            if (!blockRegistry.shouldReplace(block.getType())) {
                // Block changed between the snapshot and now; leave it alone.
                continue;
            }
            applyPlaceholder(block, candidate.faces(), isWaterlogged(block.getBlockData()));
            records.put(key(candidate), candidate);
            migrated++;
        }
        writeRecords(chunk, records.values());

        markMigrated(chunk);
        if (migrated > 0) {
            plugin.getLogger().info("Migrated " + migrated + " glow block(s) in chunk "
                + chunkX + "," + chunkZ + " (" + world.getName() + ").");
        }
    }

    public Set<BlockFace> extractFaces(BlockData blockData) {
        if (!(blockData instanceof MultipleFacing multipleFacing)) {
            return Set.of();
        }
        return Set.copyOf(multipleFacing.getFaces());
    }

    private void applyPlaceholder(Block block, Set<BlockFace> faces, boolean waterlogged) {
        BlockData blockData = blockRegistry.placeholderBlock().createBlockData();
        if (blockData instanceof MultipleFacing multipleFacing) {
            for (BlockFace allowedFace : multipleFacing.getAllowedFaces()) {
                multipleFacing.setFace(allowedFace, faces.contains(allowedFace));
            }
        }
        if (blockData instanceof Waterlogged waterloggable) {
            waterloggable.setWaterlogged(waterlogged);
        }
        block.setBlockData(blockData, false);
    }

    private boolean isWaterlogged(BlockData data) {
        return data instanceof Waterlogged waterloggable && waterloggable.isWaterlogged();
    }

    private PlaceholderRecord fromBlock(Block block, Material originalBlock, Set<BlockFace> faces) {
        Location location = block.getLocation();
        return new PlaceholderRecord(
            location.getBlockX() & 15,
            location.getBlockY(),
            location.getBlockZ() & 15,
            originalBlock,
            Set.copyOf(faces)
        );
    }

    private Block blockAt(Chunk chunk, PlaceholderRecord record) {
        return chunk.getBlock(record.localX(), record.y(), record.localZ());
    }

    private void upsertRecord(Chunk chunk, PlaceholderRecord record) {
        Map<String, PlaceholderRecord> records = readRecords(chunk);
        records.put(key(record), record);
        writeRecords(chunk, records.values());
    }

    private Map<String, PlaceholderRecord> readRecords(Chunk chunk) {
        String raw = chunk.getPersistentDataContainer().get(recordsKey, PersistentDataType.STRING);
        Map<String, PlaceholderRecord> records = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return records;
        }

        for (String line : raw.split(RECORD_SEPARATOR)) {
            PlaceholderRecord.deserialize(line).ifPresent(record -> records.put(key(record), record));
        }
        return records;
    }

    private void writeRecords(Chunk chunk, Iterable<PlaceholderRecord> records) {
        List<String> lines = new ArrayList<>();
        for (PlaceholderRecord record : records) {
            lines.add(record.serialize());
        }

        PersistentDataContainer container = chunk.getPersistentDataContainer();
        if (lines.isEmpty()) {
            container.remove(recordsKey);
            return;
        }
        container.set(recordsKey, PersistentDataType.STRING, String.join(RECORD_SEPARATOR, lines));
    }

    private String key(PlaceholderRecord record) {
        return record.localX() + ":" + record.y() + ":" + record.localZ();
    }

    private boolean isMigrated(Chunk chunk) {
        Byte migrated = chunk.getPersistentDataContainer().get(migratedKey, PersistentDataType.BYTE);
        return migrated != null && migrated == (byte) 1;
    }

    private void markMigrated(Chunk chunk) {
        chunk.getPersistentDataContainer().set(migratedKey, PersistentDataType.BYTE, (byte) 1);
    }
}
