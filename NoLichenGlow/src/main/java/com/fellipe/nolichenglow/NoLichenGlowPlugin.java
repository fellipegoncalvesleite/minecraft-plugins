package com.fellipe.nolichenglow;

import java.util.Set;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class NoLichenGlowPlugin extends JavaPlugin {
    private NamespacedKey recordsKey;
    private NamespacedKey migratedKey;
    private BlockRegistry blockRegistry;
    private PlaceholderManager placeholderManager;
    private ResourcePackService resourcePackService;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.recordsKey = new NamespacedKey(this, "records");
        this.migratedKey = new NamespacedKey(this, "migrated");
        this.blockRegistry = BlockRegistry.fromConfig(this);
        this.placeholderManager = new PlaceholderManager(this, recordsKey, migratedKey, blockRegistry);
        this.resourcePackService = ResourcePackService.fromConfig(this);

        getServer().getPluginManager().registerEvents(new PlacementListener(this, blockRegistry, placeholderManager), this);
        getServer().getPluginManager().registerEvents(new PlaceholderBreakListener(placeholderManager), this);
        getServer().getPluginManager().registerEvents(new ChunkMigrationListener(placeholderManager), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinResourcePackListener(resourcePackService), this);

        logStartup();
    }

    private void logStartup() {
        Set<Material> blocks = blockRegistry.blocks();
        getLogger().info("Replacing " + blocks + " with " + blockRegistry.placeholderBlock() + ".");
        if (!resourcePackService.isConfigured()) {
            getLogger().warning("resource-pack.url is empty; players will not be auto-sent the visual pack.");
        }
    }
}
