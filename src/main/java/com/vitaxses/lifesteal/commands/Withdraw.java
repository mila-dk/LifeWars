package com.vitaxses.lifesteal.commands;

import com.vitaxses.lifesteal.LifeWars;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class Withdraw implements CommandExecutor {

    private static final int MAX_HEARTS = Integer.MAX_VALUE / 2;

    private final LifeWars main;

    public Withdraw(LifeWars main) {
        this.main = main;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender commandSender, @NotNull Command command,
                             @NotNull String label, @NotNull String @NonNull [] args) {
        if (!main.getBoolean("features.withdrawCommandEnabled", "WithdrawCm", true)) {
            commandSender.sendMessage(main.getPrefixedMessageComponent("disabledInConfigMsg"));
            return true;
        }

        if (!(commandSender instanceof Player player)) {
            commandSender.sendMessage(main.getPrefixedMessageComponent("needToBePlayer"));
            return true;
        }

        int hearts = 1;
        if (args.length > 0) {
            try {
                hearts = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
                sendUsage(player);
                return true;
            }
        }

        if (hearts < 1) {
            player.sendMessage(main.getPrefixedMessageComponent("withdrawMin"));
            return true;
        }

        if (hearts > MAX_HEARTS) {
            sendUsage(player);
            return true;
        }

        withdrawHearts(player, hearts);
        return true;
    }

    private void sendUsage(Player player) {
        player.sendMessage(main.formatPrefixedMessageComponent("usageError", "%usage%", "/withdraw <amount>"));
    }

    private void withdrawHearts(Player player, int hearts) {
        AttributeInstance healthAttribute = player.getAttribute(Attribute.MAX_HEALTH);
        if (healthAttribute == null) {
            return;
        }

        double newHealth = healthAttribute.getBaseValue() - (hearts * 2);
        if (newHealth <= 1) {
            player.sendMessage(main.getPrefixedMessageComponent("noWithdraw"));
            return;
        }

        Map<Integer, ItemStack> leftover = player.getInventory().addItem(main.createHeartItem(hearts));
        if (!leftover.isEmpty()) {
            int notAdded = leftover.values().stream().mapToInt(ItemStack::getAmount).sum();
            int added = hearts - notAdded;
            if (added > 0) {
                player.getInventory().removeItem(main.createHeartItem(added));
            }
            player.sendMessage(main.getPrefixedMessageComponent("inventoryFull"));
            return;
        }

        healthAttribute.setBaseValue(newHealth);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 1.5f, 1.5f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_DEATH, 1.5f, 1.5f);
        player.sendMessage(main.formatPrefixedMessageComponent(
                "successWithdraw", "%amount%", String.valueOf(hearts), "%item%", "Heart(s)"));
    }
}
