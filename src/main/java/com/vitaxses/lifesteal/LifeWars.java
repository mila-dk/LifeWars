package com.vitaxses.lifesteal;

import com.vitaxses.lifesteal.commands.*;
import com.vitaxses.lifesteal.menu.ItemPicker;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class LifeWars extends JavaPlugin {

    private static final String DEFAULT_HEART_ITEM_ID = "lifewars_defaultheart";

    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private NamespacedKey itemIdKey;
    private Method customModelDataComponentSetter;
    private Method customModelDataComponentGetter;
    private boolean customModelDataComponentChecked;

    private File bannedPlayersFile;
    private YamlConfiguration bannedPlayersConfig;
    private final Set<UUID> bannedPlayers = new LinkedHashSet<>();
    private CraftingRecipes craftingRecipes;
    private ItemPicker itemPicker;

    private void loadBannedPlayersFile() {
        bannedPlayersFile = new File(getDataFolder(), "BannedPlayers.yml");
        if (!bannedPlayersFile.exists()) {
            try {
                if (!bannedPlayersFile.createNewFile()) {
                    getLogger().warning("Could not create BannedPlayers.yml");
                }
            } catch (IOException e) {
                getLogger().severe("Error while creating BannedPlayers.yml");
                throw new RuntimeException(e);
            }
        }
        bannedPlayersConfig = YamlConfiguration.loadConfiguration(bannedPlayersFile);
        loadBannedPlayers();
    }

    private void loadBannedPlayers() {
        bannedPlayers.clear();
        boolean migrated = false;

        for (String entry : bannedPlayersConfig.getStringList("banned-players")) {
            UUID uuid = parseUuid(entry);
            if (uuid == null) {
                var offlinePlayer = Bukkit.getOfflinePlayerIfCached(entry);
                if (offlinePlayer != null) {
                    uuid = offlinePlayer.getUniqueId();
                    getLogger().info("Migrating banned player from name to UUID: " + entry + " -> " + uuid);
                    migrated = true;
                }
            }
            if (uuid != null) {
                bannedPlayers.add(uuid);
            }
        }

        if (migrated) saveBannedPlayers();
    }

    private static UUID parseUuid(String value) {
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private void saveBannedPlayers() {
        bannedPlayersConfig.set("banned-players", bannedPlayers.stream().map(UUID::toString).toList());
        try {
            bannedPlayersConfig.save(bannedPlayersFile);
        } catch (IOException e) {
            getLogger().warning("Error saving BannedPlayers.yml: " + e.getMessage());
        }
    }

    public boolean isBanned(UUID uuid) {
        return bannedPlayers.contains(uuid);
    }

    public void banPlayer(UUID uuid) {
        if (bannedPlayers.add(uuid)) saveBannedPlayers();
    }

    public void unbanPlayer(UUID uuid) {
        if (bannedPlayers.remove(uuid)) saveBannedPlayers();
    }

    public void banAndKickPlayer(Player player) {
        banPlayer(player.getUniqueId());
        player.kick(getMessageComponent("eliminatedJoin"));
    }

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();
        itemIdKey = new NamespacedKey(this, "item_id");

        loadBannedPlayersFile();

        itemPicker = new ItemPicker(this);

        requireCommand("reloadconfig").setExecutor(new ReloadConfig(this));
        requireCommand("withdraw").setExecutor(new Withdraw(this));
        requireCommand("eliminate").setExecutor(new Eliminate(this));
        requireCommand("adminrevive").setExecutor(new AdminRevive(this));
        requireCommand("sethealth").setExecutor(new SetHealth(this));
        requireCommand("editconfig").setExecutor(new EditConfig(this));
        requireCommand("editconfig").setTabCompleter(new EditConfigTab());

        AdminSpawnItem adminSpawnItem = new AdminSpawnItem(this);
        requireCommand("adminspawnitem").setExecutor(adminSpawnItem);

        craftingRecipes = new CraftingRecipes(this);
        craftingRecipes.registerRecipe();

        AdminEditRecipes adminEditRecipes = new AdminEditRecipes(this);
        requireCommand("admineditrecipes").setExecutor(adminEditRecipes);
        requireCommand("admineditrecipes").setTabCompleter(adminEditRecipes);

        getServer().getPluginManager().registerEvents(new CoreLifesteal(this), this);
        getServer().getPluginManager().registerEvents(new RevivePlayers(this), this);
        getServer().getPluginManager().registerEvents(adminEditRecipes, this);
    }

    public CraftingRecipes getCraftingRecipes() {
        return craftingRecipes;
    }

    @Override
    public void reloadConfig() {
        super.reloadConfig();
        getConfig().options().copyDefaults(true);
        if (getConfig().getDefaults() != null) {
            boolean dirty = false;
            for (String key : getConfig().getDefaults().getKeys(true)) {
                if (!getConfig().getDefaults().isConfigurationSection(key) && !getConfig().isSet(key)) {
                    getConfig().set(key, getConfig().getDefaults().get(key));
                    dirty = true;
                }
            }
            if (dirty) saveConfig();
        }
    }

    private PluginCommand requireCommand(String name) {
        PluginCommand command = getCommand(name);
        if (command == null) {
            throw new IllegalStateException("Missing command in plugin.yml: " + name);
        }
        return command;
    }

    public boolean getBoolean(String modernPath, String legacyPath, boolean defaultValue) {
        if (getConfig().contains(modernPath)) return getConfig().getBoolean(modernPath);
        if (legacyPath != null && getConfig().contains(legacyPath)) return getConfig().getBoolean(legacyPath);
        return defaultValue;
    }

    public int getInt(String modernPath, String legacyPath, int defaultValue) {
        if (getConfig().contains(modernPath)) return getConfig().getInt(modernPath);
        if (legacyPath != null && getConfig().contains(legacyPath)) return getConfig().getInt(legacyPath);
        return defaultValue;
    }

    public String getString(String modernPath, String legacyPath, String defaultValue) {
        if (getConfig().contains(modernPath)) return getConfig().getString(modernPath, defaultValue);
        if (legacyPath != null && getConfig().contains(legacyPath)) return getConfig().getString(legacyPath, defaultValue);
        return defaultValue;
    }

    public List<Component> getLore(String modernPath, String legacyPath, List<String> defaultLines) {
        List<String> lines = getConfigStrings(modernPath);
        if (lines.isEmpty() && legacyPath != null) {
            lines = getConfigStrings(legacyPath);
        }
        if (lines.isEmpty()) {
            lines = new ArrayList<>(defaultLines);
        }

        List<Component> lore = new ArrayList<>(lines.size());
        for (String line : lines) {
            lore.add(deserializeText(line));
        }
        return lore;
    }

    private List<String> getConfigStrings(String path) {
        if (!getConfig().contains(path)) {
            return List.of();
        }
        if (getConfig().isList(path)) {
            return getConfig().getStringList(path);
        }

        String value = getConfig().getString(path);
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return List.of(value);
    }


    public Component deserializeText(String raw) {
        if (raw == null) return Component.empty();
        if (raw.contains("<") && raw.contains(">")) {
            try {
                return miniMessage.deserialize(raw);
            } catch (Exception ignored) {
            }
        }
        return LegacyComponentSerializer.legacyAmpersand().deserialize(raw);
    }

    private String getRawMessage(String key) {
        String modernPath = "messages." + key;
        if (getConfig().contains(modernPath)) return getConfig().getString(modernPath, key);
        return getConfig().getString(key, key);
    }

    public Component getMessageComponent(String key) {
        return formatMessageComponent(key);
    }

    public Component formatMessageComponent(String key, String... replacements) {
        String message = getRawMessage(key);
        for (int i = 0; i + 1 < replacements.length; i += 2) {
            message = message.replace(replacements[i], replacements[i + 1]);
        }
        return deserializeText(message);
    }

    public Component getPrefixedMessageComponent(String key) {
        return formatPrefixedMessageComponent(key);
    }

    public Component formatPrefixedMessageComponent(String key, String... replacements) {
        Component prefix = deserializeText(getConfig().getString("messages.prefix", ""));
        Component message = formatMessageComponent(key, replacements);
        if (prefix.equals(Component.empty())) return message;
        return prefix.append(Component.space()).append(message);
    }

    private Component heartName() {
        return deserializeText(getString("items.heartName", "HeartName", "<bold>Heart"));
    }

    private Component reviveBookName() {
        return deserializeText(getString("items.reviveBookName", "ReviveItemName", "<aqua>Revive Book"));
    }

    public ItemStack createHeartItem(int amount) {
        ItemStack heart = new ItemStack(Material.NETHER_STAR, amount);
        ItemMeta meta = heart.getItemMeta();
        meta.displayName(heartName());
        meta.lore(getLore("items.heartLore", "HeartLore", List.of("<gray>Right click to use heart")));

        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, DEFAULT_HEART_ITEM_ID);
        applyCustomModelDataStrings(meta);
        heart.setItemMeta(meta);
        return heart;
    }

    private void applyCustomModelDataStrings(ItemMeta meta) {
        try {
            if (!customModelDataComponentChecked) {
                customModelDataComponentChecked = true;
                Class<?> componentClass = Class.forName("org.bukkit.inventory.meta.components.CustomModelDataComponent");
                customModelDataComponentGetter = ItemMeta.class.getMethod("getCustomModelDataComponent");
                customModelDataComponentSetter = ItemMeta.class.getMethod("setCustomModelDataComponent", componentClass);
            }
            if (customModelDataComponentGetter == null || customModelDataComponentSetter == null) return;

            Object component = customModelDataComponentGetter.invoke(meta);
            Method setStrings = component.getClass().getMethod("setStrings", List.class);
            setStrings.invoke(component, List.of(DEFAULT_HEART_ITEM_ID));
            customModelDataComponentSetter.invoke(meta, component);
        } catch (Exception ignored) {
        }
    }

    public ItemStack createReviveBook() {
        ItemStack reviveBook = new ItemStack(Material.ENCHANTED_BOOK, 1);
        ItemMeta meta = reviveBook.getItemMeta();
        meta.displayName(reviveBookName());
        meta.lore(getLore(
                "items.reviveBookLore",
                "ReviveItemLore",
                List.of("<dark_aqua>Rename this book with the player name to revive")
        ));
        reviveBook.setItemMeta(meta);
        return reviveBook;
    }

    public boolean isHeartItem(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() != Material.NETHER_STAR || !itemStack.hasItemMeta()) {
            return false;
        }
        String itemId = itemStack.getItemMeta().getPersistentDataContainer().get(itemIdKey, PersistentDataType.STRING);
        return DEFAULT_HEART_ITEM_ID.equals(itemId);
    }

    public boolean convertLegacyHeart(ItemStack itemStack) {
        if (!getBoolean("gameplay.convertLegacyHearts", null, true)) return false;
        if (itemStack == null || itemStack.getType() != Material.NETHER_STAR || !itemStack.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = itemStack.getItemMeta();
        if (meta.getPersistentDataContainer().has(itemIdKey, PersistentDataType.STRING)) return false;
        if (!heartName().equals(meta.displayName())) return false;

        List<Component> lore = meta.lore();
        if (lore == null || lore.isEmpty()
                || !lore.equals(getLore("items.heartLore", "HeartLore", List.of("<gray>Right click to use heart")))) {
            return false;
        }

        meta.getPersistentDataContainer().set(itemIdKey, PersistentDataType.STRING, DEFAULT_HEART_ITEM_ID);
        applyCustomModelDataStrings(meta);
        itemStack.setItemMeta(meta);
        return true;
    }

    public int convertLegacyHearts(Player player) {
        int converted = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (convertLegacyHeart(item)) converted++;
        }
        for (ItemStack item : player.getEnderChest().getContents()) {
            if (convertLegacyHeart(item)) converted++;
        }
        return converted;
    }

    public String getReviveBookTemplateNamePlain() {
        return toPlainText(reviveBookName());
    }

    public String toPlainText(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component == null ? Component.empty() : component);
    }

    public void openItemPicker(Player player) {
        itemPicker.open(player);
    }

    @Override
    public void onDisable() {
        if (itemPicker != null) {
            itemPicker.stop();
        }
    }
}
