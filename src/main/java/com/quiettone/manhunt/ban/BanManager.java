package com.quiettone.manhunt.ban;

import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.QuietManhunt;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class BanManager {

    private boolean banPhaseActive = false;
    private BanCategory hunterBan  = null;
    private BanCategory runnerBan  = null;
    private int         timeLeft   = 45;
    private BukkitTask  timerTask;
    private Runnable    onComplete;
    private ManhuntManager manhuntManager;

    public boolean     isBanPhaseActive() { return banPhaseActive; }
    public BanCategory getHunterBan()     { return hunterBan; }
    public BanCategory getRunnerBan()     { return runnerBan; }
    public int         getTimeLeft()      { return timeLeft; }

    public void startBanPhase(ManhuntManager manager, Runnable onComplete) {
        this.manhuntManager = manager;
        this.onComplete     = onComplete;
        this.hunterBan      = null;
        this.runnerBan      = null;
        this.timeLeft       = QuietManhunt.getInstance().getConfig().getInt("ban-phase-duration", 45);
        this.banPhaseActive = true;
        BanPhaseGUI.resetShared();

        Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(), () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                BanPhaseGUI.open(p, this, manager);
            }
        }, 2L);

        Bukkit.broadcastMessage(s("quietmanhunt.ban.phase_start"));

        timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                timeLeft--;

                String bar = buildActionBar();
                Sound tickSound = timeLeft <= 10 ? Sound.BLOCK_NOTE_BLOCK_PLING : Sound.BLOCK_NOTE_BLOCK_HAT;
                float tickPitch = timeLeft <= 10 ? (1.0f + (10 - timeLeft) * 0.1f) : 0.8f;
                float tickVol   = timeLeft <= 10 ? 0.9f : 0.4f;
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.sendActionBar(bar);
                    p.playSound(p.getLocation(), tickSound, tickVol, tickPitch);
                }

                BanPhaseGUI.refreshAll(BanManager.this, manhuntManager);

                if (timeLeft <= 0) {
                    finishBanPhase();
                    cancel();
                }
            }
        }.runTaskTimer(QuietManhunt.getInstance(), 20L, 20L);
    }

    public boolean submitHunterBan(BanCategory category) {
        if (!banPhaseActive || hunterBan != null) return false;
        if (category == runnerBan) return false;
        hunterBan = category;
        Bukkit.broadcastMessage(s("quietmanhunt.ban.hunter_banned", of("category", category.getDisplayName())));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND,   0.8f, 0.6f);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_HURT, 1.0f, 1.0f);
        }
        BanPhaseGUI.refreshAll(this, manhuntManager);
        checkBothDone();
        return true;
    }

    public boolean submitRunnerBan(BanCategory category) {
        if (!banPhaseActive || runnerBan != null) return false;
        if (category == hunterBan) return false;
        runnerBan = category;
        Bukkit.broadcastMessage(s("quietmanhunt.ban.runner_banned", of("category", category.getDisplayName())));
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_LAND,   0.8f, 0.6f);
            p.playSound(p.getLocation(), Sound.ENTITY_WITHER_HURT, 1.0f, 1.0f);
        }
        BanPhaseGUI.refreshAll(this, manhuntManager);
        checkBothDone();
        return true;
    }

    private void checkBothDone() {
        if (hunterBan == null || runnerBan == null) return;
        if (timerTask != null) timerTask.cancel();
        Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(), this::finishBanPhase, 60L);
    }

    private void finishBanPhase() {
        List<BanCategory> all = new ArrayList<>(Arrays.asList(BanCategory.values()));
        Collections.shuffle(all);

        if (hunterBan == null) {
            for (BanCategory c : all) {
                if (c != runnerBan) { hunterBan = c; break; }
            }
            Bukkit.broadcastMessage(s("quietmanhunt.ban.hunter_random", of("category", hunterBan.getDisplayName())));
        }

        if (runnerBan == null) {
            Collections.shuffle(all);
            for (BanCategory c : all) {
                if (c != hunterBan) { runnerBan = c; break; }
            }
            Bukkit.broadcastMessage(s("quietmanhunt.ban.runner_random", of("category", runnerBan.getDisplayName())));
        }

        banPhaseActive = false;

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (BanPhaseGUI.getTitle().equals(p.getOpenInventory().getTitle())) {
                p.closeInventory();
            }
            p.playSound(p.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        }

        Bukkit.broadcastMessage(s("quietmanhunt.ban.separator"));
        Bukkit.broadcastMessage(s("quietmanhunt.ban.hunter_result", of("category", hunterBan.getDisplayName())));
        Bukkit.broadcastMessage(s("quietmanhunt.ban.runner_result", of("category", runnerBan.getDisplayName())));
        Bukkit.broadcastMessage(s("quietmanhunt.ban.separator"));

        if (onComplete != null) onComplete.run();
    }

    public boolean isBanned(Material material) {
        return (hunterBan != null && hunterBan.matches(material))
            || (runnerBan  != null && runnerBan.matches(material));
    }

    public void reset() {
        if (timerTask != null) timerTask.cancel();
        banPhaseActive = false;
        hunterBan = null;
        runnerBan = null;
        timeLeft  = QuietManhunt.getInstance().getConfig().getInt("ban-phase-duration", 45);
        BanPhaseGUI.resetShared();
    }

    private String buildActionBar() {
        String hStr = hunterBan == null ? s("quietmanhunt.ban.actionbar_waiting") : hunterBan.getDisplayName();
        String rStr = runnerBan  == null ? s("quietmanhunt.ban.actionbar_waiting") : runnerBan.getDisplayName();
        return s("quietmanhunt.ban.actionbar",
            of("time", timeLeft, "hunter", hStr, "runner", rStr));
    }
}
