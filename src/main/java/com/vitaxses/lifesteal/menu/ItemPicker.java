package com.vitaxses.lifesteal.menu;

import com.vitaxses.lifesteal.LifeWars;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public final class ItemPicker {
    private static final Sound SOUND_OPEN = Sound.sound(Key.key("block.chest.open"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound SOUND_CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.5f, 1f);

    private final LifeWars plugin;
    private final MenuListener<ItemPickerMenu> listener;

    public ItemPicker(LifeWars plugin) {
        this.plugin = plugin;
        this.listener = new MenuListener<>(
                plugin,
                ItemPickerMenu.class,
                this::onClick,
                player -> {}
        );
    }

    public void open(Player player) {
        ItemPickerMenu menu = new ItemPickerMenu(27);
        Inventory inventory = Bukkit.createInventory(menu, 27, Component.text("Item Picker"));
        menu.setInventory(inventory);

        ItemStack filler = MenuItems.filler("BLACK_STAINED_GLASS_PANE");
        for (int i = 0; i < 27; i++) {
            inventory.setItem(i, filler);
        }

        ItemStack heart = MenuItems.item(
                Material.NETHER_STAR,
                "<bold><#d9252e>Heart",
                List.of("<gray>Right-click to use!", "<gray>Grants +1 max hearts"),
                true
        );
        inventory.setItem(13, heart);
        menu.put(13, ItemPickerMenu.ItemType.HEART);

        ItemStack reviveBook = MenuItems.item(
                Material.ENCHANTED_BOOK,
                "<aqua>Revive Book",
                List.of("<dark_aqua>Rename to player name", "<dark_aqua>Right-click to revive"),
                true
        );
        inventory.setItem(14, reviveBook);
        menu.put(14, ItemPickerMenu.ItemType.REVIVE_BOOK);

        player.openInventory(inventory);
        player.playSound(SOUND_OPEN);
    }

    private void onClick(ItemPickerMenu menu, Player player, int rawSlot) {
        ItemPickerMenu.ItemType itemType = menu.at(rawSlot);
        if (itemType == null) return;

        player.playSound(SOUND_CLICK);

        switch (itemType) {
            case HEART -> {
                player.getInventory().addItem(plugin.createHeartItem(1));
                player.closeInventory();
            }
            case REVIVE_BOOK -> {
                player.getInventory().addItem(plugin.createReviveBook());
                player.closeInventory();
            }
        }
    }

    public void stop() {
        listener.stop();
    }
}
