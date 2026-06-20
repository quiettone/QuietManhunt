package com.quiettone.manhunt.listener;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class ChatListener implements Listener {

    private final ManhuntManager manager;

    public ChatListener(ManhuntManager manager) {
        this.manager = manager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        GameState state = manager.getState();
        if (state != GameState.RUNNING && state != GameState.COUNTDOWN) return;

        UUID uuid = event.getPlayer().getUniqueId();
        boolean isHunter = manager.isHunter(uuid);
        boolean isRunner = manager.isRunner(uuid);
        if (!isHunter && !isRunner) return;

        event.getRecipients().clear();

        if (isHunter) {
            for (UUID id : manager.getHunters()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) event.getRecipients().add(p);
            }
            event.setFormat(s("quietmanhunt.chat.hunter_format"));
        } else {
            for (UUID id : manager.getRunners()) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) event.getRecipients().add(p);
            }
            event.setFormat(s("quietmanhunt.chat.runner_format"));
        }
    }
}
