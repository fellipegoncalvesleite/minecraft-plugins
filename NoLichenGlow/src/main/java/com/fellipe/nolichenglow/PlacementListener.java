package com.fellipe.nolichenglow;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

public final class PlacementListener implements Listener {
    private final JavaPlugin plugin;
    private final BlockRegistry blockRegistry;
    private final PlaceholderManager placeholderManager;

    public PlacementListener(JavaPlugin plugin, BlockRegistry blockRegistry, PlaceholderManager placeholderManager) {
        this.plugin = plugin;
        this.blockRegistry = blockRegistry;
        this.placeholderManager = placeholderManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        Block placed = event.getBlockPlaced();
        Material material = placed.getType();
        if (!blockRegistry.shouldReplace(material)) {
            return;
        }

        // Capture the placed state (faces + waterlogged) before cancelling reverts it.
        BlockData originalData = placed.getBlockData();
        event.setCancelled(true);
        consumePlacedItem(event);

        plugin.getServer().getScheduler().runTask(plugin, () ->
            placeholderManager.replacePlacedBlock(placed, material, originalData)
        );
    }

    private void consumePlacedItem(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }

        EquipmentSlot hand = event.getHand();
        ItemStack item = hand == EquipmentSlot.OFF_HAND
            ? player.getInventory().getItemInOffHand()
            : player.getInventory().getItemInMainHand();
        if (item.getType() == Material.AIR || item.getAmount() <= 0) {
            return;
        }

        item.setAmount(item.getAmount() - 1);
    }
}
