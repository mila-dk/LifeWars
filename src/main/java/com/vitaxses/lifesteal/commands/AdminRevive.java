package com.vitaxses.lifesteal.commands;

import com.vitaxses.lifesteal.LifeWars;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public class AdminRevive implements CommandExecutor {

    private final LifeWars main;

    public AdminRevive(LifeWars main) {
        this.main = main;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String @NonNull [] args) {
        if (args.length != 1) {
            sender.sendMessage(main.formatPrefixedMessageComponent("usageError", "%usage%", "/adminrevive <player>"));
            return true;
        }

        String playerName = args[0];
        OfflinePlayer target = Bukkit.getOfflinePlayer(playerName);

        if (!main.isBanned(target.getUniqueId())) {
            sender.sendMessage(main.getPrefixedMessageComponent("onlyReviveElimPlayers"));
            return true;
        }

        main.unbanPlayer(target.getUniqueId());

        if (main.getBoolean("messages.announceAdminRevive", null, true)) {
            Bukkit.broadcast(main.formatPrefixedMessageComponent("reviveSuccess", "%player%", playerName));
        } else {
            sender.sendMessage(main.formatPrefixedMessageComponent("reviveSuccess", "%player%", playerName));
        }

        return true;
    }
}
