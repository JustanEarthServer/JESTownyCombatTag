package dev.ciel.JESTownyCombatTag.combat.listener;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.event.damage.TownyPlayerDamagePlayerEvent;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.TownBlock;
import com.palmergames.bukkit.towny.object.TownBlockType;
import com.palmergames.bukkit.towny.object.TownyWorld;
import com.palmergames.util.TimeTools;
import dev.ciel.JESTownyCombatTag.combat.CombatHandler;
import dev.ciel.JESTownyCombatTag.combat.bossbar.BossBarTask;
import dev.ciel.JESTownyCombatTag.manager.ResidentMetadataManager;
import dev.ciel.JESTownyCombatTag.object.CombatPref;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.*;

import static dev.ciel.JESTownyCombatTag.object.CombatPref.UNSAFE;

public class CombatListener implements Listener {

    List<String> messagesList = Arrays.asList(
            "used Combat Log! It's a One-Hit KO!",
            "was killed for logging out in combat.",
            "surrendered to the disconnect button.",
            "combat-logged! Shame on them!"
    );

    Random random = new Random();
    CombatLogMessages messageSelector = new CombatLogMessages(random, messagesList);

    public static final long TAG_TIME = 30 * 1000;
    public final static int effectDurationTicks = (int)(TimeTools.convertToTicks(TAG_TIME/1000));

    private static final Set<UUID> deathsForLoggingOut = new HashSet<>();

    public static boolean isLoggingOut(Player player) {
        return deathsForLoggingOut.contains(player.getUniqueId());
    }
    private final Set<UUID> riptideWarned = new HashSet<>();

    // Prevent claim hopping
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPvP(TownyPlayerDamagePlayerEvent event) {
        if (!event.isCancelled())
            return;

        TownyWorld world = TownyAPI.getInstance().getTownyWorld(event.getVictimPlayer().getWorld().getName());
        Player attacker = event.getAttackingPlayer();
        Player victim = event.getVictimPlayer();
        Resident attackerAsResident = TownyAPI.getInstance().getResident(attacker);
        ResidentMetadataManager rmm = new ResidentMetadataManager();
        CombatPref combatPrefOfAttacker = rmm.getResidentCombatPref(attackerAsResident);

        if (world == null || !world.isPVP() || !CombatHandler.isTagged(victim)) {
            return;
        }

        if (CombatHandler.isTagged(victim)) { // If the victim is tagged
            if (combatPrefOfAttacker == UNSAFE || CombatHandler.isTagged(attacker)) {
                event.setCancelled(false); // Allow combat if attacker is UNSAFE or already tagged
            } else {
                return; // Otherwise, return without allowing combat
            }
        }
        event.setCancelled(false);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player damaged))
            return;

        Player damager;

        if (event.getDamager() instanceof Player player) {
            damager = player;
        } else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            damager = shooter;
        } else {
            return;
        }

        if (damager.equals(damaged))
            return;

        CombatHandler.applyTag(damager);
        CombatHandler.applyTag(damaged);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        riptideWarned.remove(player.getUniqueId());
        BossBarTask.remove(player);

        if (!CombatHandler.isTagged(player))
            return;

        CombatHandler.removeTag(player);

        if (event.getReason() == PlayerQuitEvent.QuitReason.KICKED || Bukkit.isStopping())
            return;

        TownBlock townBlock = TownyAPI.getInstance().getTownBlock(player.getLocation());
        if (townBlock != null && townBlock.getType() == TownBlockType.ARENA && townBlock.hasTown())
            return;

        deathsForLoggingOut.add(player.getUniqueId());
        player.setHealth(0.0);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        if (deathsForLoggingOut.remove(player.getUniqueId()))
            event.deathMessage(Component.text(player.getName() + " " + messageSelector.getRandomMessage()));

        CombatHandler.removeTag(player);
    }

    @EventHandler
    public void onKill(PlayerDeathEvent event) {
        Player player = event.getEntity();
        Player killer = player.getKiller();
        if (killer == null || killer.equals(player) || !CombatHandler.isTagged(killer))
            return;

        CombatHandler.removeTag(killer);
        killer.sendMessage(ChatColor.GREEN + "Your enemy is dead. You are no longer in combat.");
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (event.getInventory().getType() != InventoryType.ENDER_CHEST)
            return;

        if (!(event.getPlayer() instanceof Player player))
            return;

        if (!CombatHandler.isTagged(player))
            return;

        event.setCancelled(true);
        player.sendMessage(ChatColor.RED + "You can't use your ender chest while being in combat.");
    }

    @EventHandler
    public void onRiptide(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!player.isRiptiding() || !CombatHandler.isTagged(player)) {
            riptideWarned.remove(player.getUniqueId());
            return;
        }

        event.setCancelled(true);
        if (riptideWarned.add(player.getUniqueId()))
            player.sendMessage(ChatColor.RED + "The riptide enchantment is disabled in combat.");
    }

    @EventHandler
    public void onElytraFly(PlayerMoveEvent event) {
        Player player = event.getPlayer();

        if (!player.isGliding() || !CombatHandler.isTagged(player))
            return;

        player.setGliding(false);
        player.sendMessage(ChatColor.RED + "Elytras aren't enabled in combat.");
    }

    @EventHandler(ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (!event.isGliding() || !(event.getEntity() instanceof Player player) || !CombatHandler.isTagged(player))
            return;

        event.setCancelled(true);
        player.sendMessage(ChatColor.RED + "Elytras aren't enabled in combat.");
    }
}
