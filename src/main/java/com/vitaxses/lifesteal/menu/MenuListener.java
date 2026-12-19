package com.vitaxses.lifesteal.menu;

import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

public final class MenuListener<M extends InventoryHolder> implements Listener {
    @FunctionalInterface
    public interface Clicks<M> {
        void click(M menu, Player player, int rawSlot);
    }

    @FunctionalInterface
    public interface DetailedClicks<M> {
        void click(M menu, Player player, int rawSlot, ClickType button);
    }

    private final Class<M> type;
    private final DetailedClicks<M> clicks;
    private final Consumer<Player> closed;

    public MenuListener(JavaPlugin plugin, Class<M> type, Clicks<M> clicks, Consumer<Player> closed) {
        this(plugin, type, (menu, player, rawSlot, button) -> clicks.click(menu, player, rawSlot), closed);
    }

    public MenuListener(JavaPlugin plugin, Class<M> type, DetailedClicks<M> clicks, Consumer<Player> closed) {
        this.type = type;
        this.clicks = clicks;
        this.closed = closed;
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder(false);
        if (!type.isInstance(holder)) return;
        event.setCancelled(true);
        if (event.getWhoClicked() instanceof Player player) {
            clicks.click(type.cast(holder), player, event.getRawSlot(), event.getClick());
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (type.isInstance(event.getInventory().getHolder(false))) event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getReason() != InventoryCloseEvent.Reason.PLAYER) return;
        if (type.isInstance(event.getInventory().getHolder(false)) && event.getPlayer() instanceof Player player) {
            closed.accept(player);
        }
    }

    public void stop() {
        HandlerList.unregisterAll(this);
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (type.isInstance(player.getOpenInventory().getTopInventory().getHolder(false))) player.closeInventory();
        }
    }
}
