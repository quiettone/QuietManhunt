package com.quiettone.manhunt;

import com.quiettone.manhunt.ban.BanManager;
import com.quiettone.manhunt.command.BanCommand;
import com.quiettone.manhunt.command.ManhuntCommand;
import com.quiettone.manhunt.command.PrepareCommand;
import com.quiettone.manhunt.command.RandomCommand;
import com.quiettone.manhunt.listener.BanEnforcementListener;
import com.quiettone.manhunt.listener.ChatListener;
import com.quiettone.manhunt.listener.GUIListener;
import com.quiettone.manhunt.listener.ManhuntListener;
import org.bukkit.plugin.java.JavaPlugin;

public class QuietManhunt extends JavaPlugin {

    private static QuietManhunt instance;
    private ManhuntManager manager;
    private PrepareCommand prepareCommand;
    private BanManager     banManager;

    @Override
    public void onEnable() {
        instance       = this;

        saveDefaultConfig();
        QuietManhuntMessages.init(this);

        printWatermark();

        manager        = new ManhuntManager();
        prepareCommand = new PrepareCommand(this);
        banManager     = new BanManager();

        getCommand("quiet_manhunt").setExecutor(new ManhuntCommand(manager));
        getCommand("quietprepare").setExecutor(prepareCommand);
        getCommand("quiet_random").setExecutor(new RandomCommand(manager));
        getCommand("ban").setExecutor(new BanCommand(banManager, manager));

        getServer().getPluginManager().registerEvents(new GUIListener(manager), this);
        getServer().getPluginManager().registerEvents(new ManhuntListener(manager), this);
        getServer().getPluginManager().registerEvents(new ChatListener(manager), this);
        getServer().getPluginManager().registerEvents(new BanEnforcementListener(banManager, manager), this);
    }

    @Override
    public void onDisable() {
        if (manager != null && manager.getState() != GameState.IDLE) {
            manager.reset();
        }
    }

    private void printWatermark() {
        getLogger().info("§r");
        getLogger().info("  ____        _      _   __  __             _    ");
        getLogger().info(" / __ \\      (_)    | | |  \\/  |           | |   ");
        getLogger().info("| |  | |_   _ _  ___| |_| \\  / | __ _ _ __ | |_ ");
        getLogger().info("| |  | | | | | |/ _ \\ __| |\\/| |/ _` | '_ \\| __|");
        getLogger().info("| |__| | |_| | |  __/ |_| |  | | (_| | | | | |_ ");
        getLogger().info(" \\___\\_\\\\__,_|_|\\___|\\__|_|  |_|\\__,_|_| |_|\\__|");
        getLogger().info("§r");
        getLogger().info("  QuietManhunt v" + getDescription().getVersion() + " — by QuietTone");
        getLogger().info("§r");
    }

    public static QuietManhunt getInstance()   { return instance; }
    public ManhuntManager getManager()          { return manager; }
    public PrepareCommand  getPrepareCommand()   { return prepareCommand; }
    public BanManager      getBanManager()       { return banManager; }
}
