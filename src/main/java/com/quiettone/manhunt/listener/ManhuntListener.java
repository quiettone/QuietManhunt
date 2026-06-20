package com.quiettone.manhunt.listener;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.QuietManhunt;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class ManhuntListener implements Listener {

    private final ManhuntManager manager;

    public ManhuntListener(ManhuntManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (manager.getState() == GameState.RUNNING) return;
        if (!(event.getDamager() instanceof Player) || !(event.getEntity() instanceof Player)) return;
        event.setCancelled(true);
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        if (manager.getState() != GameState.RUNNING) return;
        UUID uuid = event.getEntity().getUniqueId();
        if (!manager.isRunner(uuid)) return;
        manager.endGame(s("quietmanhunt.end.runner_died", of("player", event.getEntity().getName())));
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (manager.getState() == GameState.ENDED) {
            World mainWorld = Bukkit.getWorlds().get(0);
            event.setRespawnLocation(mainWorld.getSpawnLocation());
            player.setBedSpawnLocation(null, true);
            Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(),
                () -> player.setGameMode(GameMode.SPECTATOR), 1L);
            return;
        }

        if (manager.getState() == GameState.RUNNING && manager.isHunter(uuid)) {
            Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(),
                () -> player.getInventory().addItem(manager.createCompass()), 1L);
        }
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        if (manager.getState() != GameState.COUNTDOWN) return;
        if (!manager.isHunter(event.getPlayer().getUniqueId())) return;

        var from = event.getFrom();
        var to   = event.getTo();

        if (from.getBlockX() != to.getBlockX()
            || from.getBlockY() != to.getBlockY()
            || from.getBlockZ() != to.getBlockZ()) {
            to.setX(from.getX());
            to.setY(from.getY());
            to.setZ(from.getZ());
            event.setTo(to);
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (manager.getState() != GameState.COUNTDOWN) return;
        if (manager.isHunter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        if (manager.getState() != GameState.COUNTDOWN) return;
        if (manager.isHunter(event.getPlayer().getUniqueId())) event.setCancelled(true);
    }

    @EventHandler
    public void onEnderDragonDeath(EntityDeathEvent event) {
        if (manager.getState() != GameState.RUNNING) return;
        Entity entity = event.getEntity();
        if (!(entity instanceof EnderDragon)) return;
        manager.endGame(s("quietmanhunt.end.dragon_killed", no()));
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (manager.getState() != GameState.RUNNING) return;
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (!manager.isHunter(uuid)) return;
        Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(),
            () -> player.getInventory().addItem(manager.createCompass()), 5L);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();

        if (manager.getState() == GameState.IDLE) {
            manager.getRunners().remove(uuid);
            manager.getHunters().remove(uuid);
            return;
        }

        if (manager.getState() == GameState.RUNNING && manager.isRunner(uuid)) {
            manager.endGame(s("quietmanhunt.end.runner_left", of("player", event.getPlayer().getName())));
        }
    }
}
