package com.vitaxses.lifesteal;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.connection.PlayerConfigurationConnection;
import io.papermc.paper.connection.PlayerConnection;
import io.papermc.paper.connection.PlayerLoginConnection;
import io.papermc.paper.event.connection.PlayerConnectionValidateLoginEvent;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class CoreLifesteal implements Listener {

    private final LifeWars main;

    public CoreLifesteal(LifeWars main) {
        this.main = main;
    }

    @EventHandler
    public void onValidateLogin(PlayerConnectionValidateLoginEvent event) {
        UUID uuid = connectionUuid(event.getConnection());
        if (uuid != null && main.isBanned(uuid)) {
            event.kickMessage(main.getMessageComponent("eliminatedJoin"));
        }
    }

    private static UUID connectionUuid(PlayerConnection connection) {
        PlayerProfile profile = switch (connection) {
            case PlayerLoginConnection login -> login.getAuthenticatedProfile();
            case PlayerConfigurationConnection configuring -> configuring.getProfile();
            default -> null;
        };
        return profile == null ? null : profile.getId();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        int converted = main.convertLegacyHearts(event.getPlayer());
        if (converted > 0) {
            main.getLogger().info("Converted " + converted + " legacy heart stack(s) for " + event.getPlayer().getName());
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();

        if (killer != null) {
            handleKillerHealthGain(killer);
        }

        AttributeInstance victimHealth = victim.getAttribute(Attribute.MAX_HEALTH);
        if (victimHealth == null) return;

        double newHealth = victimHealth.getBaseValue() - 2.0;

        if (newHealth <= 1) {
            handleElimination(victim);
            return;
        }

        victimHealth.setBaseValue(newHealth);
    }

    private void handleKillerHealthGain(Player killer) {
        AttributeInstance killerHealth = killer.getAttribute(Attribute.MAX_HEALTH);
        if (killerHealth == null) return;

        int maxHealthCap = main.getInt("gameplay.maxHealth", "MaxHealthPoints", 40);
        double newHealth = killerHealth.getBaseValue() + 2.0;

        if (newHealth > maxHealthCap) {
            newHealth = maxHealthCap;
            if (main.getBoolean("gameplay.dropHeartsIfMax", null, true)) {
                dropHeartAt(killer);
            } else {
                giveHeart(killer);
            }
        }

        killerHealth.setBaseValue(newHealth);
    }

    private void handleElimination(Player player) {
        int reviveHealth = main.getInt("gameplay.reviveHealth", "ReviveHealth", 10);
        player.getInventory().clear();

        AttributeInstance health = player.getAttribute(Attribute.MAX_HEALTH);
        if (health != null) {
            health.setBaseValue(reviveHealth);
        }

        main.banAndKickPlayer(player);
    }

    private void giveHeart(Player player) {
        player.getInventory().addItem(main.createHeartItem(1));
    }

    private void dropHeartAt(Player player) {
        player.getWorld().dropItemNaturally(player.getLocation(), main.createHeartItem(1));
    }

    @EventHandler
    public void onHeartEquip(PlayerInteractEvent event) {
        if (!main.getBoolean("features.heartUseEnabled", "Use/EquipHearts", true)) {
            return;
        }

        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        if (Interactions.shouldIgnoreRightClick(event)) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();
        AttributeInstance healthAttribute = player.getAttribute(Attribute.MAX_HEALTH);

        if (item.getType() != Material.NETHER_STAR || healthAttribute == null) {
            return;
        }

        main.convertLegacyHeart(item);
        if (!main.isHeartItem(item)) {
            return;
        }

        int maxHealthCap = main.getInt("gameplay.maxHealth", "MaxHealthPoints", 40);
        double newHealth = healthAttribute.getBaseValue() + 2.0;

        if (newHealth > maxHealthCap) {
            player.sendMessage(main.formatPrefixedMessageComponent(
                    "maxHeartLimitReached", "%limit%", String.valueOf(maxHealthCap / 2)));
            healthAttribute.setBaseValue(maxHealthCap);
            return;
        }

        healthAttribute.setBaseValue(newHealth);
        item.setAmount(item.getAmount() - 1);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_HURT, 0.5f, 0.5f);
        player.playSound(player.getLocation(), Sound.ENTITY_ARROW_HIT_PLAYER, 1.5f, 1.5f);
    }
}
