package com.fellipe.nolichenglow;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;

public final class ChunkMigrationListener implements Listener {
    private final PlaceholderManager placeholderManager;

    public ChunkMigrationListener(PlaceholderManager placeholderManager) {
        this.placeholderManager = placeholderManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        placeholderManager.reassertAndMigrate(event.getChunk());
    }
}
