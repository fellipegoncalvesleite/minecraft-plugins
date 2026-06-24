package com.fellipe.nolichenglow;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;

public record PlaceholderRecord(int localX, int y, int localZ, Material originalBlock, Set<BlockFace> faces) {
    private static final String FIELD_SEPARATOR = ",";
    private static final String FACE_SEPARATOR = "\\+";

    public String serialize() {
        String serializedFaces = faces.stream()
            .map(Enum::name)
            .sorted()
            .collect(Collectors.joining("+"));
        return localX + FIELD_SEPARATOR + y + FIELD_SEPARATOR + localZ + FIELD_SEPARATOR
            + originalBlock.name() + FIELD_SEPARATOR + serializedFaces;
    }

    public static Optional<PlaceholderRecord> deserialize(String raw) {
        String[] parts = raw.split(FIELD_SEPARATOR, -1);
        if (parts.length != 5) {
            return Optional.empty();
        }

        try {
            int localX = Integer.parseInt(parts[0]);
            int y = Integer.parseInt(parts[1]);
            int localZ = Integer.parseInt(parts[2]);
            Material originalBlock = Material.valueOf(parts[3].toUpperCase(Locale.ROOT));
            Set<BlockFace> faces = parseFaces(parts[4]);

            return Optional.of(new PlaceholderRecord(localX, y, localZ, originalBlock, faces));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private static Set<BlockFace> parseFaces(String rawFaces) {
        if (rawFaces == null || rawFaces.isBlank()) {
            return Collections.emptySet();
        }

        EnumSet<BlockFace> faces = EnumSet.noneOf(BlockFace.class);
        for (String rawFace : rawFaces.split(FACE_SEPARATOR)) {
            if (!rawFace.isBlank()) {
                faces.add(BlockFace.valueOf(rawFace.toUpperCase(Locale.ROOT)));
            }
        }
        return Collections.unmodifiableSet(faces);
    }
}
