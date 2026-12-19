package com.vitaxses.lifesteal.menu;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jspecify.annotations.NonNull;

public final class ItemPickerMenu implements InventoryHolder {
    private final ItemType[] squares;
    private Inventory inventory;

    ItemPickerMenu(int size) {
        this.squares = new ItemType[size];
    }

    void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    void put(int square, ItemType itemType) {
        squares[square] = itemType;
    }

    public ItemType at(int rawSlot) {
        return rawSlot < 0 || rawSlot >= squares.length ? null : squares[rawSlot];
    }

    @Override
    public @NonNull Inventory getInventory() {
        return inventory;
    }

    public enum ItemType {
        HEART,
        REVIVE_BOOK
    }
}
