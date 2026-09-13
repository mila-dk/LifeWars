package com.vitaxses.lifesteal;

import org.bukkit.block.Block;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

final class Interactions {

    private Interactions() {
    }

    @SuppressWarnings("deprecation")
    static boolean shouldIgnoreRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) {
            return true;
        }
        if (action == Action.RIGHT_CLICK_BLOCK) {
            Block clicked = event.getClickedBlock();
            return clicked != null && clicked.getType().isInteractable();
        }
        return false;
    }
}
