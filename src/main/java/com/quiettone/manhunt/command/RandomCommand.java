package com.quiettone.manhunt.command;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.QuietManhunt;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class RandomCommand implements CommandExecutor {

    private static final Random RANDOM = new Random();

    private final ManhuntManager manager;

    public RandomCommand(ManhuntManager manager) {
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (manager.getState() == GameState.COUNTDOWN || manager.getState() == GameState.RUNNING) {
            sender.sendMessage(text(sender, "quietmanhunt.error.game_running", no()));
            return true;
        }

        List<? extends Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (online.size() < 2) {
            sender.sendMessage(text(sender, "quietmanhunt.error.need_2_players", no()));
            return true;
        }

        if (manager.getState() == GameState.ENDED) {
            manager.reset();
        }

        manager.getRunners().clear();
        manager.getHunters().clear();

        Player runner = online.get(RANDOM.nextInt(online.size()));
        manager.toggleRunner(runner.getUniqueId());

        for (Player p : online) {
            if (!p.equals(runner)) manager.toggleHunter(p.getUniqueId());
        }

        List<Integer> times = QuietManhunt.getInstance().getConfig()
            .getIntegerList("random-times");
        if (times.isEmpty()) times = List.of(0);
        int time = times.get(RANDOM.nextInt(times.size()));
        manager.resetTimer();
        manager.addTime(time);

        String timeDisplay = time == 0 ? s("quietmanhunt.random.no_time") : time + "s";

        Bukkit.broadcastMessage(s("quietmanhunt.random.result",
            of("player", runner.getName(), "time", timeDisplay)));

        return true;
    }
}
