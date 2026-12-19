package com.vitaxses.lifesteal.commands;

import com.vitaxses.lifesteal.CraftingRecipes;
import com.vitaxses.lifesteal.LifeWars;
import com.vitaxses.lifesteal.menu.MenuItems;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class AdminEditRecipes implements CommandExecutor, TabCompleter, Listener {

    private static final String EDITOR_TITLE_PREFIX = "Recipe Editor -  ";
    private static final String PICKER_TITLE_PREFIX = "Item Picker";
    private static final int[] WORKBENCH_GRID_SLOTS = {1, 2, 3, 4, 5, 6, 7, 8, 9};
    /** Slots 0-44 hold content (slot 0 is the pinned custom-heart button); 45-53 are the button row. */
    private static final int PICKER_CONTENT_SIZE = 45;
    private static final int PICKER_SIZE = 54;
    private static final int PICKER_PREVIOUS_SLOT = 45;
    private static final int PICKER_SEARCH_SLOT = 47;
    private static final int PICKER_BACK_SLOT = 49;
    private static final int PICKER_NEXT_SLOT = 53;
    private static final String FILLER_MATERIAL = "BLACK_STAINED_GLASS_PANE";
    private static final String SEARCH_INPUT = "search";
    private static final int SEARCH_LENGTH = 48;
    private static final int DIALOG_INPUT_WIDTH = 200;
    private static final ClickCallback.Options DIALOG_CLICK = ClickCallback.Options.builder()
            .uses(ClickCallback.UNLIMITED_USES)
            .lifetime(Duration.ofMinutes(5))
            .build();
    private static final Sound SOUND_OPEN = Sound.sound(Key.key("block.chest.open"), Sound.Source.MASTER, 1f, 1f);
    private static final Sound SOUND_CLICK = Sound.sound(Key.key("ui.button.click"), Sound.Source.MASTER, 0.5f, 1f);
    private static final Sound SOUND_CLOSE = Sound.sound(Key.key("block.chest.close"), Sound.Source.MASTER, 1f, 1f);
    private static final List<String> OPTIONS = List.of(CraftingRecipes.HEART_ID, CraftingRecipes.REVIVE_BOOK_ID);
    private static final List<String> EDITOR_HINT_LORE = List.of(
            "<gray>Left click to choose, shift-right click to clear."
    );
    private static final List<String> PICKER_HINT_LORE = List.of(
            "<gray>Click to use this item for the selected recipe slot."
    );

    private static final List<Material> PICKABLE_MATERIALS = Arrays.stream(Material.values())
            .filter(Material::isItem)
            .filter(material -> !material.isLegacy())
            .filter(material -> material != Material.AIR)
            .sorted(Comparator.comparing(Material::name))
            .toList();
    private static final List<String> PICKABLE_NAMES = PICKABLE_MATERIALS.stream()
            .map(material -> normalizedName(material.name()))
            .toList();

    private final LifeWars main;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public AdminEditRecipes(LifeWars main) {
        this.main = main;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(main.getPrefixedMessageComponent("needToBePlayer"));
            return true;
        }

        if (args.length != 1) {
            player.sendMessage(main.formatPrefixedMessageComponent(
                    "usageError", "%usage%", "/admineditrecipes <heart|revivebook>"));
            return true;
        }

        String recipeId = args[0].toLowerCase(Locale.ROOT);
        if (!OPTIONS.contains(recipeId)) {
            player.sendMessage(main.formatPrefixedMessageComponent(
                    "usageError", "%usage%", "/admineditrecipes <heart|revivebook>"));
            return true;
        }

        Session session = new Session(recipeId, main.getCraftingRecipes().getRecipeGrid(recipeId));
        sessions.put(player.getUniqueId(), session);
        openEditor(player, session);
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String @NotNull [] args) {
        if (args.length == 1) {
            return StringUtil.copyPartialMatches(args[0], OPTIONS, new ArrayList<>());
        }
        return List.of();
    }

    @EventHandler
    public void onEditorClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }

        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof SessionHolder(String recipeId, boolean editor))) {
            return;
        }

        if (!recipeId.equals(session.recipeId)) {
            return;
        }

        if (editor) {
            handleEditorClick(event, player, session);
        } else {
            handlePickerClick(event, player, session);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }

        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof SessionHolder holder)) {
            return;
        }

        if (!holder.recipeId().equals(session.recipeId)) {
            return;
        }

        if (session.transitioningInventory) {
            session.transitioningInventory = false;
            return;
        }

        sound(player, "close");
        saveAndFinishSession(player, session);
    }

    private void handleEditorClick(InventoryClickEvent event, Player player, Session session) {
        event.setCancelled(true);

        if (event.getRawSlot() == 0) {
            return;
        }

        int index = toGridIndex(event.getRawSlot());
        if (index < 0) {
            return;
        }

        if (event.getClick() == ClickType.SHIFT_RIGHT) {
            session.gridTokens[index] = "AIR";
            setEditorSlot(event.getView().getTopInventory(), index, "AIR");
            sound(player, "click");
            return;
        }

        if (event.getClick() == ClickType.LEFT) {
            session.selectedGridIndex = index;
            session.pickerPage = 0;
            sound(player, "click");
            switchToPicker(player, session);
        }
    }

    private void handlePickerClick(InventoryClickEvent event, Player player, Session session) {
        event.setCancelled(true);

        if (event.getRawSlot() >= PICKER_CONTENT_SIZE && event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int rawSlot = event.getRawSlot();
        List<Material> matches = matchingMaterials(session.pickerQuery);
        int pages = pageCount(matches.size());
        int page = Math.clamp(session.pickerPage, 0, pages - 1);

        if (rawSlot == 0) {
            sound(player, "click");
            applyPickerSelection(player, session, CraftingRecipes.CUSTOM_HEART_TOKEN);
            return;
        }

        if (rawSlot == PICKER_PREVIOUS_SLOT && page > 0) {
            sound(player, "click");
            session.pickerPage--;
            switchToPicker(player, session);
            return;
        }
        if (rawSlot == PICKER_SEARCH_SLOT) {
            sound(player, "click");
            askSearch(player, session);
            return;
        }
        if (rawSlot == PICKER_BACK_SLOT) {
            sound(player, "click");
            switchToEditor(player, session);
            return;
        }
        if (rawSlot == PICKER_NEXT_SLOT && page + 1 < pages) {
            sound(player, "click");
            session.pickerPage++;
            switchToPicker(player, session);
            return;
        }

        if (rawSlot < 1 || rawSlot >= PICKER_CONTENT_SIZE) {
            return;
        }

        int materialIndex = page * (PICKER_CONTENT_SIZE - 1) + rawSlot - 1;
        if (materialIndex < 0 || materialIndex >= matches.size()) {
            return;
        }

        sound(player, "click");
        applyPickerSelection(player, session, matches.get(materialIndex).name());
    }

    private void applyPickerSelection(Player player, Session session, String token) {
        if (session.selectedGridIndex < 0 || session.selectedGridIndex >= 9) {
            return;
        }

        session.gridTokens[session.selectedGridIndex] = token;
        switchToEditor(player, session);
    }

    private void openEditor(Player player, Session session) {
        Inventory editor = Bukkit.createInventory(new SessionHolder(session.recipeId, true), InventoryType.WORKBENCH,
                Component.text(EDITOR_TITLE_PREFIX + session.recipeId));

        ItemStack resultItem;
        if (CraftingRecipes.HEART_ID.equals(session.recipeId)) {
            resultItem = main.createHeartItem(1);
        } else {
            resultItem = main.createReviveBook();
        }
        if (editor instanceof CraftingInventory crafting) {
            crafting.setResult(resultItem);
            ItemStack[] matrix = new ItemStack[9];
            for (int i = 0; i < 9; i++) {
                matrix[i] = withLore(tokenToIcon(session.gridTokens[i]), EDITOR_HINT_LORE);
            }
            crafting.setMatrix(matrix);
        } else {
            editor.setItem(0, resultItem);
            for (int i = 0; i < 9; i++) {
                setEditorSlot(editor, i, session.gridTokens[i]);
            }
        }

        player.closeDialog();
        player.openInventory(editor);
        sound(player, "open");
    }

    private void openPicker(Player player, Session session) {
        List<Material> matches = matchingMaterials(session.pickerQuery);
        int perPage = PICKER_CONTENT_SIZE - 1;
        int pages = pageCount(matches.size());
        int page = Math.clamp(session.pickerPage, 0, pages - 1);
        session.pickerPage = page;

        String title = PICKER_TITLE_PREFIX + " (page " + (page + 1) + "/" + pages + ")"
                + (session.pickerQuery.isEmpty() ? "" : " - \"" + session.pickerQuery + "\"");
        Inventory picker = Bukkit.createInventory(new SessionHolder(session.recipeId, false), PICKER_SIZE,
                MiniMessage.miniMessage().deserialize("<gray>" + title));

        picker.setItem(0, MenuItems.item(Material.NETHER_STAR, "<bold><#d9252e>Use Custom Heart Item",
                PICKER_HINT_LORE, true));

        int start = page * perPage;
        for (int slot = 1; slot < PICKER_CONTENT_SIZE; slot++) {
            int index = start + slot - 1;
            if (index >= matches.size()) {
                break;
            }
            Material material = matches.get(index);
            picker.setItem(slot, MenuItems.item(material, "<white>" + displayName(material), PICKER_HINT_LORE, false));
        }

        ItemStack filler = MenuItems.filler(FILLER_MATERIAL);
        for (int slot = PICKER_CONTENT_SIZE; slot < PICKER_SIZE; slot++) {
            picker.setItem(slot, filler);
        }
        if (page > 0) {
            picker.setItem(PICKER_PREVIOUS_SLOT, MenuItems.item(Material.ARROW, "<yellow>Previous Page",
                    List.of(), false));
        }
        picker.setItem(PICKER_SEARCH_SLOT, MenuItems.item(Material.OAK_SIGN, "<yellow>Search",
                session.pickerQuery.isEmpty() ? List.of("<gray>Click to search by name")
                        : List.of("<gray>Searching: <white>" + session.pickerQuery, "<gray>Click to change"), false));
        picker.setItem(PICKER_BACK_SLOT, MenuItems.item(Material.BARRIER, "<red>Back to Recipe", List.of(), false));
        if (page + 1 < pages) {
            picker.setItem(PICKER_NEXT_SLOT, MenuItems.item(Material.ARROW, "<yellow>Next Page", List.of(), false));
        }

        player.closeDialog();
        player.openInventory(picker);
        sound(player, "open");
    }

    private void setEditorSlot(Inventory editor, int gridIndex, String token) {
        ItemStack icon = withLore(tokenToIcon(token), EDITOR_HINT_LORE);
        if (editor instanceof CraftingInventory crafting) {
            ItemStack[] matrix = crafting.getMatrix();
            if (matrix.length < 9) {
                matrix = Arrays.copyOf(matrix, 9);
            }
            matrix[gridIndex] = icon;
            crafting.setMatrix(matrix);
            return;
        }

        int rawSlot = WORKBENCH_GRID_SLOTS[gridIndex];
        editor.setItem(rawSlot, icon);
    }

    private ItemStack tokenToIcon(String token) {
        if (token == null || token.equalsIgnoreCase("AIR")) {
            return MenuItems.item(Material.GRAY_STAINED_GLASS_PANE, "<gray>Empty", List.of(), false);
        }

        if (main.getCraftingRecipes().isCustomHeartToken(token)) {
            ItemStack heart = main.createHeartItem(1);
            ItemMeta meta = heart.getItemMeta();
            if (meta != null) {
                List<Component> lore = new ArrayList<>();
                List<Component> existingLore = meta.lore();
                if (existingLore != null) {
                    lore.addAll(existingLore);
                }
                lore.add(MiniMessage.miniMessage().deserialize("<gray>Used as custom heart ingredient"));
                meta.lore(lore);
                heart.setItemMeta(meta);
            }
            return heart;
        }

        Material material = resolveMaterialToken(token);
        if (material == null || material == Material.AIR) {
            return MenuItems.item(Material.GRAY_STAINED_GLASS_PANE, "<gray>Empty", List.of(), false);
        }
        return MenuItems.item(material, "<white>" + displayName(material), List.of(), false);
    }

    private ItemStack withLore(ItemStack item, List<String> loreLines) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            meta = Bukkit.getItemFactory().getItemMeta(item.getType());
        }
        if (meta == null) {
            return item;
        }

        List<Component> lore = new ArrayList<>();
        List<Component> existingLore = meta.lore();
        if (existingLore != null) {
            lore.addAll(existingLore);
        }
        for (String line : loreLines) {
            lore.add(MiniMessage.miniMessage().deserialize(line));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    /** "Ancient Debris" rather than ANCIENT_DEBRIS. */
    private static String displayName(Material material) {
        String name = material.name();
        String[] words = name.toLowerCase(Locale.ROOT).split("_");
        StringBuilder out = new StringBuilder(name.length());
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word, 1, word.length());
        }
        return out.toString();
    }

    private static String normalizedName(String material) {
        return material.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    private static String[] searchWords(String search) {
        return search.strip().toLowerCase(Locale.ROOT).split("[ _]+");
    }

    /** Every item whose name contains every word of the search, in the picker's paging order. */
    private static List<Material> matchingMaterials(String search) {
        String query = search == null ? "" : search.strip();
        if (query.isEmpty()) {
            return PICKABLE_MATERIALS;
        }
        String[] words = searchWords(query);
        List<Material> found = new ArrayList<>();
        for (int index = 0; index < PICKABLE_MATERIALS.size(); index++) {
            if (matchesWords(PICKABLE_NAMES.get(index), words)) {
                found.add(PICKABLE_MATERIALS.get(index));
            }
        }
        return found;
    }

    private static boolean matchesWords(String name, String[] words) {
        for (String word : words) {
            if (!word.isEmpty() && !name.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static int pageCount(int matchCount) {
        int perPage = PICKER_CONTENT_SIZE - 1;
        return Math.max(1, (matchCount + perPage - 1) / perPage);
    }

    private void sound(Player player, String key) {
        Sound sound = switch (key) {
            case "open" -> SOUND_OPEN;
            case "click" -> SOUND_CLICK;
            case "close" -> SOUND_CLOSE;
            default -> null;
        };
        if (sound != null) {
            player.playSound(sound);
        }
    }

    private int toGridIndex(int rawSlot) {
        for (int i = 0; i < WORKBENCH_GRID_SLOTS.length; i++) {
            if (WORKBENCH_GRID_SLOTS[i] == rawSlot) {
                return i;
            }
        }
        return -1;
    }

    private void saveAndFinishSession(Player player, Session session) {
        persistSession(player, session);
        sessions.remove(player.getUniqueId());
    }

    private void persistSession(Player player, Session session) {
        if (!sessionDiffersFromOriginal(session)) {
            return;
        }
        main.getCraftingRecipes().saveRecipeGrid(session.recipeId, session.gridTokens);
        main.getCraftingRecipes().registerRecipe();
        player.sendActionBar(main.getMessageComponent("messages.recipeSavedActionbar"));
        session.markCurrentAsOriginal();
    }

    private void switchToEditor(Player player, Session session) {
        session.transitioningInventory = true;
        Bukkit.getScheduler().runTask(main, () -> openEditor(player, session));
    }

    private void switchToPicker(Player player, Session session) {
        session.transitioningInventory = true;
        Bukkit.getScheduler().runTask(main, () -> openPicker(player, session));
    }

    /** The search box of the picker, as a menu is no place to type into. */
    private void askSearch(Player player, Session session) {
        session.transitioningInventory = true;
        DialogInput input = DialogInput.text(SEARCH_INPUT, Component.text("Search"))
                .initial(session.pickerQuery)
                .maxLength(SEARCH_LENGTH)
                .width(DIALOG_INPUT_WIDTH)
                .build();

        ActionButton search = pressButton(Component.text("Search"), (view, audience) -> {
            String typed = view.getText(SEARCH_INPUT);
            runSync(() -> {
                session.pickerQuery = typed == null ? "" : typed.strip();
                session.pickerPage = 0;
                openPicker(player, session);
            });
        });
        ActionButton back = pressButton(Component.text("Back"),
                (view, audience) -> runSync(() -> openPicker(player, session)));

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(Component.text("Search Items"))
                        .canCloseWithEscape(true)
                        .pause(false)
                        .afterAction(DialogBase.DialogAfterAction.CLOSE)
                        .inputs(List.of(input))
                        .build())
                .type(DialogType.multiAction(List.of(search))
                        .exitAction(back)
                        .columns(1)
                        .build()));

        player.closeInventory();
        player.showDialog(dialog);
    }

    private static ActionButton pressButton(Component label, DialogActionCallback callback) {
        return ActionButton.builder(label)
                .action(DialogAction.customClick(callback, DIALOG_CLICK))
                .build();
    }

    /** A dialog button may not run on the main thread. */
    private void runSync(Runnable work) {
        if (Bukkit.isPrimaryThread()) {
            work.run();
        } else if (main.isEnabled()) {
            Bukkit.getScheduler().runTask(main, work);
        }
    }

    private @Nullable Material resolveMaterialToken(String token) {
        return main.getCraftingRecipes().resolveMaterialToken(token);
    }

    private boolean sessionDiffersFromOriginal(Session session) {
        return !Arrays.equals(session.gridTokens, session.originalGridTokens);
    }

    private static final class Session {
        private final String recipeId;
        private final String[] gridTokens;
        private final String[] originalGridTokens;
        private boolean transitioningInventory;
        private int selectedGridIndex = -1;
        private int pickerPage;
        private String pickerQuery = "";

        private Session(String recipeId, String[] gridTokens) {
            this.recipeId = recipeId;
            this.gridTokens = Arrays.copyOf(gridTokens, 9);
            this.originalGridTokens = Arrays.copyOf(gridTokens, 9);
        }

        private void markCurrentAsOriginal() {
            System.arraycopy(gridTokens, 0, originalGridTokens, 0, 9);
        }
    }

    private record SessionHolder(String recipeId, boolean editor) implements InventoryHolder {
        @Override
        public @NotNull Inventory getInventory() {
            return Bukkit.createInventory(this, 9);
        }
    }
}

