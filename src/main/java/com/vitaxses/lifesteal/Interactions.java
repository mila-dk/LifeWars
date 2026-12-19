package com.vitaxses.lifesteal;

import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Openable;
import org.bukkit.block.data.Powerable;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;

final class Interactions {

    private Interactions() {
    }

    static boolean shouldIgnoreRightClick(PlayerInteractEvent event) {
        Action action = event.getAction();

        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) {
            return true;
        }

        if (action == Action.RIGHT_CLICK_BLOCK) {
            Block clicked = event.getClickedBlock();
            if (clicked == null) {
                return false;
            }
            BlockData data = clicked.getBlockData();
            return data instanceof Openable
                    || data instanceof Powerable;
        }
        return false;
    }
}