package com.vitaxses.lifesteal.menu;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class MenuItems {

    private MenuItems() {}

    public static ItemStack item(Material material, String name, List<String> lore, boolean glint) {
        ItemStack item = new ItemStack(material == null || !material.isItem() ? Material.LODESTONE : material);
        describe(item, item.getItemMeta(), name, lore, glint);
        return item;
    }

    public static ItemStack filler(String materialName) {
        Material material = Material.matchMaterial(materialName);
        if (material == null || !material.isItem()) material = Material.GRAY_STAINED_GLASS_PANE;
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.empty());
        meta.lore(List.of());
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_DESTROYS, ItemFlag.HIDE_PLACED_ON);
        meta.setHideTooltip(true);
        item.setItemMeta(meta);
        return item;
    }

    private static void describe(ItemStack item, ItemMeta meta, String name, List<String> lore, boolean glint) {
        meta.displayName(line(name));
        List<Component> lines = new ArrayList<>(lore.size());
        for (String raw : lore) lines.add(line(raw));
        meta.lore(lines);
        if (glint) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
    }

    private static Component line(String text) {
        if (text == null || text.isEmpty()) return Component.empty();
        
        Component component;
        if (text.contains("<") && text.contains(">")) {
            try {
                component = MiniMessage.miniMessage().deserialize(text);
            } catch (Exception ignored) {
                component = LegacyComponentSerializer.legacyAmpersand().deserialize(text);
            }
        } else {
            component = LegacyComponentSerializer.legacyAmpersand().deserialize(text);
        }
        return component.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
