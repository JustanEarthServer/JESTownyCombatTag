package dev.ciel.JESTownyCombatTag.config;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class Config {

    public static void init(FileConfiguration config) {
        config.addDefault("ender_pearl_cooldown_ticks", 240);
        config.addDefault("spawn_protection_blocks", 128);
        config.addDefault("spawn_protection_on_teleport", true);
        config.addDefault("spawn_protection_mid_color", "PINK");
        config.addDefault("blocked_commands", List.of(
                "t spawn", "town spawn", "tw spawn", "n spawn", "nat spawn", "nation spawn",
                "res spawn", "resident spawn", "player spawn",
                "warp", "warps", "home", "homes", "spawn", "back", "tpa", "tpahere", "tpaccept", "tpyes",
                "rtp", "wild", "trade", "suicide"));

        config.options().copyDefaults(true);
    }
}
