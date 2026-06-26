package com.fellipe.nolichenglow;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerJoinResourcePackListener implements Listener {
    private final ResourcePackService resourcePackService;

    public PlayerJoinResourcePackListener(ResourcePackService resourcePackService) {
        this.resourcePackService = resourcePackService;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        resourcePackService.sendTo(event.getPlayer());
    }
}
