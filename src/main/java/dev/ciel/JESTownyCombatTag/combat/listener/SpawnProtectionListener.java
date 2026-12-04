package dev.ciel.JESTownyCombatTag.combat.listener;

import com.palmergames.bukkit.towny.TownyAPI;
import com.palmergames.bukkit.towny.event.SpawnEvent;
import com.palmergames.bukkit.towny.event.teleport.CancelledTownyTeleportEvent;
import com.palmergames.bukkit.towny.object.Resident;
import com.palmergames.bukkit.towny.object.WorldCoord;
import dev.ciel.JESTownyCombatTag.manager.ResidentMetadataManager;
import dev.ciel.JESTownyCombatTag.object.SpawnProtPref;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SpawnProtectionListener implements Listener {
    private final Map<UUID, Integer> playerChunkCountMap = new HashMap<>();

    private static final int CHUNK_DISTANCE = 8;

    @EventHandler
    public void onSpawnEvent(SpawnEvent event) {
        if (!event.isCancelled()) {
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();

            playerChunkCountMap.put(playerId, CHUNK_DISTANCE);
        }
    }

    @EventHandler
    public void onRespawnEvent(PlayerRespawnEvent event) {
            Player player = event.getPlayer();
            UUID playerId = player.getUniqueId();

            playerChunkCountMap.put(playerId, CHUNK_DISTANCE);
    }

    @EventHandler
    public void onSpawnEventCancelled(CancelledTownyTeleportEvent event) {
        Resident teleporter = event.getResident();
        Player residentAsPlayer = TownyAPI.getInstance().getPlayer(teleporter);
        if (residentAsPlayer == null)
            return;
        UUID playerId = residentAsPlayer.getUniqueId();

        playerChunkCountMap.remove(playerId);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        if (!playerChunkCountMap.containsKey(playerId))
            return;

        if (event.getFrom().getBlockX() >> 4 == event.getTo().getBlockX() >> 4
                && event.getFrom().getBlockZ() >> 4 == event.getTo().getBlockZ() >> 4
                && event.getFrom().getWorld().equals(event.getTo().getWorld()))
            return;

        int remainingChunks = getRemainingChunks(playerId);
        if (remainingChunks <= 0)
            return;

        remainingChunks--;
        updateRemainingChunks(playerId, remainingChunks);

        Resident playerAsResident = TownyAPI.getInstance().getResident(player);
        ResidentMetadataManager rmm = new ResidentMetadataManager();
        if (rmm.getResidentSpawnProtPref(playerAsResident) == SpawnProtPref.HIDE)
            return;

        Component message;
        if (remainingChunks > 0) {
            message = Component.text()
                    .append(Component.text("[Towny] ", NamedTextColor.GOLD))
                    .append(Component.text("You have " + remainingChunks + " chunks left before losing items on death!", NamedTextColor.RED))
                    .build();
        } else {
            message = Component.text()
                    .append(Component.text("[Towny] ", NamedTextColor.GOLD))
                    .append(Component.text("You will now lose your items if you die! Run ", NamedTextColor.RED))
                    .append(Component.text("/spawnprotpref hide", NamedTextColor.GREEN))
                    .append(Component.text(" to disable chunk notification warnings", NamedTextColor.RED))
                    .build();
        }
        player.sendMessage(message);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        playerChunkCountMap.remove(event.getPlayer().getUniqueId());
    }

    private int getRemainingChunks(UUID playerId) {
        return playerChunkCountMap.getOrDefault(playerId, CHUNK_DISTANCE);
    }

    private void updateRemainingChunks(UUID playerId, int remainingChunks) {
        playerChunkCountMap.put(playerId, remainingChunks);
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        final WorldCoord coord = WorldCoord.parseWorldCoord(event.getEntity().getLocation());
        if (TownyAPI.getInstance().isWilderness(coord))
            return;

        if (playerChunkCountMap.containsKey(playerId)) {
            int remainingChunks = getRemainingChunks(playerId);
            if (remainingChunks > 0) {
                event.setKeepInventory(true);
                event.setKeepLevel(true);
                event.getDrops().clear();
                event.setDroppedExp(0);

                playerChunkCountMap.remove(playerId);
            }
        }
    }
}

