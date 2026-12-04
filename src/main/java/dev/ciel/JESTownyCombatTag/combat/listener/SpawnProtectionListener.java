package dev.ciel.JESTownyCombatTag.combat.listener;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.event.SpawnEvent;
import com.palmergames.bukkit.towny.event.teleport.CancelledTownyTeleportEvent;
import dev.ciel.JESTownyCombatTag.JESTownyCombatTag;
import dev.ciel.JESTownyCombatTag.combat.CombatHandler;
import dev.ciel.JESTownyCombatTag.manager.ResidentMetadataManager;
import dev.ciel.JESTownyCombatTag.object.SpawnProtPref;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public class SpawnProtectionListener implements Listener {

    private static class Protection {
        double remaining;
        final double total;
        Location last;
        final BossBar bar;

        Protection(double total, BossBar bar) {
            this.remaining = total;
            this.total = total;
            this.bar = bar;
        }
    }

    private final JESTownyCombatTag plugin;
    private final Map<UUID, Protection> protections = new HashMap<>();

    public SpawnProtectionListener(JESTownyCombatTag plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 5L, 5L);
    }

    private void protect(Player player) {
        unprotect(player);

        double blocks = plugin.getConfig().getDouble("spawn_protection_blocks", 128);
        if (blocks <= 0)
            return;

        BossBar bar = null;
        ResidentMetadataManager rmm = new ResidentMetadataManager();
        if (rmm.getResidentSpawnProtPref(TownyAPI.getInstance().getResident(player)) != SpawnProtPref.HIDE) {
            bar = BossBar.bossBar(Component.empty(), 1f, BossBar.Color.GREEN, BossBar.Overlay.PROGRESS);
            player.showBossBar(bar);
        }

        Protection protection = new Protection(blocks, bar);
        protections.put(player.getUniqueId(), protection);
        updateBar(protection);
    }

    private void unprotect(Player player) {
        Protection protection = protections.remove(player.getUniqueId());
        if (protection != null && protection.bar != null)
            player.hideBossBar(protection.bar);
    }

    private void tick() {
        Iterator<Map.Entry<UUID, Protection>> iterator = protections.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Protection> entry = iterator.next();
            Player player = Bukkit.getPlayer(entry.getKey());
            Protection protection = entry.getValue();
            if (player == null) {
                iterator.remove();
                continue;
            }

            Location now = player.getLocation();
            Location last = protection.last;
            protection.last = now;
            if (last == null || !last.getWorld().equals(now.getWorld()))
                continue;

            double dx = now.getX() - last.getX();
            double dz = now.getZ() - last.getZ();
            double walked = Math.sqrt(dx * dx + dz * dz);
            if (walked == 0)
                continue;

            protection.remaining -= walked;
            if (protection.remaining > 0) {
                updateBar(protection);
                continue;
            }

            iterator.remove();
            if (protection.bar != null) {
                player.hideBossBar(protection.bar);
                player.sendMessage(Component.text()
                        .append(Component.text("[Towny] ", NamedTextColor.GOLD))
                        .append(Component.text("You will now lose your items if you die! Run ", NamedTextColor.RED))
                        .append(Component.text("/spawnprotpref hide", NamedTextColor.GREEN))
                        .append(Component.text(" to hide spawn protection warnings", NamedTextColor.RED))
                        .build());
            }
        }
    }

    private BossBar.Color midColor() {
        try {
            return BossBar.Color.valueOf(plugin.getConfig().getString("spawn_protection_mid_color", "PINK").toUpperCase());
        } catch (IllegalArgumentException e) {
            return BossBar.Color.PINK;
        }
    }

    private void updateBar(Protection protection) {
        if (protection.bar == null)
            return;

        float progress = (float) Math.max(0, Math.min(1, protection.remaining / protection.total));
        BossBar.Color color = progress >= 0.9f ? BossBar.Color.GREEN : progress >= 0.2f ? midColor() : BossBar.Color.RED;
        NamedTextColor textColor = switch (color) {
            case PINK -> NamedTextColor.LIGHT_PURPLE;
            case BLUE -> NamedTextColor.BLUE;
            case RED -> NamedTextColor.RED;
            case GREEN -> NamedTextColor.GREEN;
            case YELLOW -> NamedTextColor.YELLOW;
            case PURPLE -> NamedTextColor.DARK_PURPLE;
            case WHITE -> NamedTextColor.WHITE;
        };

        protection.bar.name(Component.text()
                .append(Component.text("Spawn Protection", textColor, TextDecoration.BOLD))
                .append(Component.text(": ", NamedTextColor.GRAY))
                .append(Component.text((int) Math.ceil(protection.remaining) + " blocks", textColor))
                .build());
        protection.bar.progress(progress);
        protection.bar.color(color);
    }

    @EventHandler
    public void onSpawnEvent(SpawnEvent event) {
        if (!event.isCancelled())
            protect(event.getPlayer());
    }

    @EventHandler
    public void onRespawnEvent(PlayerRespawnEvent event) {
        protect(event.getPlayer());
    }

    @EventHandler
    public void onSpawnEventCancelled(CancelledTownyTeleportEvent event) {
        Player player = TownyAPI.getInstance().getPlayer(event.getResident());
        if (player != null)
            unprotect(player);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Player player = event.getPlayer();
        PlayerTeleportEvent.TeleportCause cause = event.getCause();
        if ((cause == PlayerTeleportEvent.TeleportCause.COMMAND || cause == PlayerTeleportEvent.TeleportCause.PLUGIN)
                && plugin.getConfig().getBoolean("spawn_protection_on_teleport", true)
                && !CombatHandler.isTagged(player)
                && (!event.getFrom().getWorld().equals(event.getTo().getWorld()) || event.getFrom().distanceSquared(event.getTo()) > 32 * 32)) {
            protect(player);
            return;
        }

        Protection protection = protections.get(player.getUniqueId());
        if (protection != null)
            protection.last = event.getTo().clone();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        unprotect(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        Protection protection = protections.get(player.getUniqueId());
        unprotect(player);

        if (protection == null || protection.remaining <= 0 || CombatListener.isLoggingOut(player))
            return;

        event.setKeepInventory(true);
        event.setKeepLevel(true);
        event.getDrops().clear();
        event.setDroppedExp(0);
    }
}
