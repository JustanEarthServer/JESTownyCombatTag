package dev.ciel.JESTownyCombatTag.combat.listener;

import dev.ciel.JESTownyCombatTag.JESTownyCombatTag;
import io.papermc.paper.event.player.PlayerItemCooldownEvent;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class PlayerItemCooldownListener implements Listener {

    @EventHandler
    public void onPlayerItemCooldown(PlayerItemCooldownEvent event) {
        if (event.getType() != Material.ENDER_PEARL)
            return;

        event.setCooldown(JESTownyCombatTag.getInstance().getConfig().getInt("ender_pearl_cooldown_ticks", 240));
    }
}
