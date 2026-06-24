package com.fellipe.nolichenglow;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class BlockRegistry {
    private final Set<Material> blocks;
    private final Material placeholderBlock;

    private BlockRegistry(Set<Material> blocks, Material placeholderBlock) {
        this.blocks = Collections.unmodifiableSet(blocks);
        this.placeholderBlock = placeholderBlock;
    }

    public static BlockRegistry fromConfig(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        EnumSet<Material> configuredBlocks = EnumSet.noneOf(Material.class);
        List<String> names = config.getStringList("blocks");

        for (String name : names) {
            Material material = parseMaterial(plugin, name);
            if (material == null) {
                continue;
            }
            if (!material.isBlock()) {
                plugin.getLogger().warning("Ignoring non-block material in blocks list: " + name);
                continue;
            }
            configuredBlocks.add(material);
        }

        if (configuredBlocks.isEmpty()) {
            plugin.getLogger().warning("No valid blocks configured; falling back to GLOW_LICHEN.");
            configuredBlocks.add(Material.GLOW_LICHEN);
        }

        Material placeholder = parseMaterial(plugin, config.getString("placeholder-block", "SCULK_VEIN"));
        if (placeholder == null || !placeholder.isBlock()) {
            plugin.getLogger().warning("Invalid placeholder-block; falling back to SCULK_VEIN.");
            placeholder = Material.SCULK_VEIN;
        }
        if (placeholder.createBlockData().getLightEmission() > 0) {
            plugin.getLogger().warning("Configured placeholder emits light; falling back to SCULK_VEIN.");
            placeholder = Material.SCULK_VEIN;
        }
        if (!(placeholder.createBlockData() instanceof MultipleFacing)) {
            plugin.getLogger().warning("Configured placeholder is not multiface; orientation will be visual-only in the pack.");
        }

        return new BlockRegistry(configuredBlocks, placeholder);
    }

    private static Material parseMaterial(JavaPlugin plugin, String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return null;
        }
        try {
            return Material.valueOf(rawName.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            plugin.getLogger().warning("Unknown material in config: " + rawName);
            return null;
        }
    }

    public boolean shouldReplace(Material material) {
        return blocks.contains(material);
    }

    public Set<Material> blocks() {
        return blocks;
    }

    public Material placeholderBlock() {
        return placeholderBlock;
    }
}
