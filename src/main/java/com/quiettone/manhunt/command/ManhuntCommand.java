package com.quiettone.manhunt.command;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.gui.ManhuntGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class ManhuntCommand implements CommandExecutor {

    private final ManhuntManager manager;

    public ManhuntCommand(ManhuntManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(text(null, "quietmanhunt.error.players_only", no()));
            return true;
        }

        GameState state = manager.getState();
        if (state == GameState.BANNING || state == GameState.COUNTDOWN || state == GameState.RUNNING) {
            player.sendMessage(text(player, "quietmanhunt.error.game_running", no()));
            return true;
        }

        if (manager.getState() == GameState.ENDED) {
            manager.reset();
        }

        ManhuntGUI.open(player, manager);
        return true;
    }
}
