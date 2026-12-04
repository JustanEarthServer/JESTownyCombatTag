package dev.ciel.JESTownyCombatTag.combat.listener;

import dev.ciel.JESTownyCombatTag.JESTownyCombatTag;
import dev.ciel.JESTownyCombatTag.combat.CombatHandler;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.List;

public class CommandListener implements Listener {

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPreProcessCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();

        if (!CombatHandler.isTagged(player) || player.hasPermission("emccom.combattag.bypass"))
            return;

        String message = event.getMessage().substring(1).trim().replaceAll("\s+", " ").toLowerCase();
        String label = message.split(" ", 2)[0];
        if (label.contains(":"))
            message = message.substring(label.indexOf(':') + 1);

        List<String> blocked = JESTownyCombatTag.getInstance().getConfig().getStringList("blocked_commands");
        for (String blockedCommand : blocked) {
            blockedCommand = blockedCommand.toLowerCase();
            if (message.equals(blockedCommand) || message.startsWith(blockedCommand + " ")) {
                event.setCancelled(true);
                player.sendMessage(ChatColor.RED + "You can't use that command while being in combat.");
                return;
            }
        }
    }
}
