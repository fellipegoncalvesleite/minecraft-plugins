package com.fellipe.nolichenglow;

import java.net.URI;
import java.util.UUID;
import net.kyori.adventure.resource.ResourcePackInfo;
import net.kyori.adventure.resource.ResourcePackRequest;
import net.kyori.adventure.text.Component;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class ResourcePackService {
    private final ResourcePackRequest request;

    private ResourcePackService(ResourcePackRequest request) {
        this.request = request;
    }

    public static ResourcePackService fromConfig(JavaPlugin plugin) {
        FileConfiguration config = plugin.getConfig();
        String url = config.getString("resource-pack.url", "").trim();
        String sha1 = config.getString("resource-pack.sha1", "").trim().toLowerCase();
        boolean required = config.getBoolean("resource-pack.required", true);
        String prompt = config.getString("resource-pack.prompt", "");

        if (url.isBlank()) {
            return new ResourcePackService(null);
        }
        if (!sha1.matches("[0-9a-f]{40}")) {
            plugin.getLogger().warning("resource-pack.sha1 must be a 40-character lowercase hex SHA-1; pack push disabled.");
            return new ResourcePackService(null);
        }

        ResourcePackInfo info = ResourcePackInfo.resourcePackInfo()
            .id(UUID.nameUUIDFromBytes(("NoLichenGlow:" + url).getBytes(java.nio.charset.StandardCharsets.UTF_8)))
            .uri(URI.create(url))
            .hash(sha1)
            .build();

        ResourcePackRequest request = ResourcePackRequest.resourcePackRequest()
            .packs(info)
            .required(required)
            .replace(true)
            .prompt(Component.text(prompt))
            .build();

        return new ResourcePackService(request);
    }

    public boolean isConfigured() {
        return request != null;
    }

    public void sendTo(Player player) {
        if (request != null) {
            player.sendResourcePacks(request);
        }
    }
}
