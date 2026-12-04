package dev.ciel.JESTownyCombatTag;

import dev.ciel.JESTownyCombatTag.combat.CombatHandler;
import dev.ciel.JESTownyCombatTag.combat.bossbar.BossBarTask;
import dev.ciel.JESTownyCombatTag.combat.listener.CombatListener;
import dev.ciel.JESTownyCombatTag.combat.listener.CommandListener;
import dev.ciel.JESTownyCombatTag.combat.listener.PlayerItemCooldownListener;
import dev.ciel.JESTownyCombatTag.combat.listener.SpawnProtectionListener;
import dev.ciel.JESTownyCombatTag.commands.CombatPrefCommand;
import dev.ciel.JESTownyCombatTag.commands.CombatTagCommand;
import dev.ciel.JESTownyCombatTag.commands.SpawnProtPrefCommand;
import dev.ciel.JESTownyCombatTag.config.Config;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public final class JESTownyCombatTag extends JavaPlugin {

    private static JESTownyCombatTag instance;

    public static JESTownyCombatTag getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;

        Config.init(getConfig());
        saveConfig();
        setupListeners();
        setupCommands();
        CombatHandler.start(this);
        runTasks();
    }

    private void setupListeners() {
        getServer().getPluginManager().registerEvents(new CombatListener(), this);
        getServer().getPluginManager().registerEvents(new CommandListener(), this);
        getServer().getPluginManager().registerEvents(new PlayerItemCooldownListener(), this);
        getServer().getPluginManager().registerEvents(new SpawnProtectionListener(this), this);
    }

    private void setupCommands() {
        CombatTagCommand combatTag = new CombatTagCommand();
        Objects.requireNonNull(getCommand("combattag")).setExecutor(combatTag);
        Objects.requireNonNull(getCommand("townycombattag")).setExecutor(combatTag);
        Objects.requireNonNull(getCommand("combatpref")).setExecutor(new CombatPrefCommand());
        Objects.requireNonNull(getCommand("spawnprotpref")).setExecutor(new SpawnProtPrefCommand());
    }

    private void runTasks() {
        new BossBarTask().runTaskTimer(this, 10, 10);
    }
}
