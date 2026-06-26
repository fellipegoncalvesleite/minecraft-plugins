package com.fellipe.nolichenglow;

import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

public final class PlaceholderBreakListener implements Listener {
    private final PlaceholderManager placeholderManager;

    public PlaceholderBreakListener(PlaceholderManager placeholderManager) {
        this.placeholderManager = placeholderManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Optional<PlaceholderRecord> removed = placeholderManager.removeIfManaged(event.getBlock());
        if (removed.isEmpty()) {
            return;
        }

        // The world holds the placeholder block, so vanilla would drop the wrong item.
        // Suppress that and reproduce glow lichen's own loot: only with shears, one
        // item per currently attached face.
        event.setDropItems(false);

        Player player = event.getPlayer();
        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return;
        }
        if (player.getInventory().getItemInMainHand().getType() != Material.SHEARS) {
            return;
        }
        int count = placeholderManager.extractFaces(event.getBlock().getBlockData()).size();
        if (count <= 0) {
            return;
        }
        event.getBlock().getWorld().dropItemNaturally(
            event.getBlock().getLocation().toCenterLocation(),
            new ItemStack(removed.get().originalBlock(), count)
        );
    }
}
