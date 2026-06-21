package com.quiettone.manhunt;

import org.bukkit.*;
import org.bukkit.advancement.Advancement;
import org.bukkit.advancement.AdvancementProgress;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class ManhuntManager {

    private final Set<UUID> runners = new LinkedHashSet<>();
    private final Set<UUID> hunters = new LinkedHashSet<>();
    private final Map<UUID, Location> portalCache = new HashMap<>();
    private long lastPortalSearch = 0;
    private int timerSeconds = 0;
    private boolean autoPrepare = true;
    private boolean rankedMode  = false;
    private GameState state = GameState.IDLE;
    private BukkitTask countdownTask;
    private BukkitTask compassTask;

    public Set<UUID> getRunners() { return runners; }
    public Set<UUID> getHunters() { return hunters; }
    public int getTimerSeconds() { return timerSeconds; }
    public boolean isAutoPrepare()   { return autoPrepare; }
    public void toggleAutoPrepare()  { autoPrepare = !autoPrepare; }
    public boolean isRankedMode()    { return rankedMode; }
    public void toggleRankedMode()   { rankedMode = !rankedMode; }
    public GameState getState() { return state; }

    public boolean isRunner(UUID uuid) { return runners.contains(uuid); }
    public boolean isHunter(UUID uuid) { return hunters.contains(uuid); }

    public void addTime(int seconds) { timerSeconds = Math.max(0, timerSeconds + seconds); }
    public void resetTimer() { timerSeconds = 0; }

    public void toggleRunner(UUID uuid) {
        if (runners.contains(uuid)) {
            runners.remove(uuid);
        } else {
            hunters.remove(uuid);
            runners.add(uuid);
        }
    }

    public void toggleHunter(UUID uuid) {
        if (hunters.contains(uuid)) {
            hunters.remove(uuid);
        } else {
            runners.remove(uuid);
            hunters.add(uuid);
        }
    }

    public ItemStack createCompass() {
        ItemStack compass = new ItemStack(Material.COMPASS);
        ItemMeta meta = compass.getItemMeta();
        meta.setDisplayName(s("quietmanhunt.compass.name"));
        meta.addEnchant(Enchantment.VANISHING_CURSE, 1, true);
        meta.setLore(List.of(s("quietmanhunt.compass.lore")));
        compass.setItemMeta(meta);
        return compass;
    }

    public void startGame() {
        if (state != GameState.IDLE) return;
        preparePlayersForGame();
        if (rankedMode) {
            state = GameState.BANNING;
            QuietManhunt.getInstance().getBanManager().startBanPhase(this, () -> {
                if (timerSeconds > 0) startCountdown();
                else beginGame();
            });
        } else if (timerSeconds > 0) {
            startCountdown();
        } else {
            beginGame();
        }
    }

    private void startCountdown() {
        state = GameState.COUNTDOWN;
        int durationTicks = timerSeconds * 20 + 40;

        for (UUID uuid : hunters) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, durationTicks, 1, false, false));
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOW, durationTicks, 254, false, false));
        }

        final int[] remaining = {timerSeconds};

        countdownTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (remaining[0] <= 0) {
                    for (UUID uuid : hunters) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p == null) continue;
                        p.removePotionEffect(PotionEffectType.BLINDNESS);
                        p.removePotionEffect(PotionEffectType.SLOW);
                        p.sendTitle(text(p, "quietmanhunt.countdown.go", no()), "", 5, 20, 10);
                        p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
                    }
                    beginGame();
                    cancel();
                    return;
                }

                String countNum = String.valueOf(remaining[0]);
                for (UUID uuid : hunters) {
                    Player p = Bukkit.getPlayer(uuid);
                    if (p == null) continue;
                    p.sendTitle(countNum, text(p, "quietmanhunt.countdown.hunter_subtitle", no()), 5, 25, 5);
                    p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, remaining[0] <= 5 ? 1.5f : 1f);
                }
                if (remaining[0] <= 5) {
                    for (UUID uuid : runners) {
                        Player p = Bukkit.getPlayer(uuid);
                        if (p == null) continue;
                        p.sendTitle(countNum, text(p, "quietmanhunt.countdown.runner_subtitle", no()), 5, 25, 5);
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.5f);
                    }
                }
                remaining[0]--;
            }
        }.runTaskTimer(QuietManhunt.getInstance(), 0, 20);
    }

    private void beginGame() {
        state = GameState.RUNNING;

        for (UUID uuid : runners) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.sendTitle(
                text(p, "quietmanhunt.game.grace_title", no()),
                text(p, "quietmanhunt.game.grace_subtitle", no()),
                5, 40, 10);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1f);
        }

        for (UUID uuid : hunters) {
            Player p = Bukkit.getPlayer(uuid);
            if (p == null) continue;
            p.getInventory().addItem(createCompass());
            p.sendTitle(
                text(p, "quietmanhunt.game.start_title", no()),
                text(p, "quietmanhunt.game.start_subtitle", no()),
                5, 40, 10);
            p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.2f);
        }

        for (World w : Bukkit.getWorlds()) {
            w.setTime(1000);
            w.setStorm(false);
            w.setThundering(false);
        }

        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule locator_bar false");

        compassTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (state != GameState.RUNNING) { cancel(); return; }
                updateCompasses();
            }
        }.runTaskTimer(QuietManhunt.getInstance(), 0, 2);
    }

    private void updateCompasses() {
        boolean doPortalSearch = System.currentTimeMillis() - lastPortalSearch > 3000;

        for (UUID hunterId : hunters) {
            Player hunter = Bukkit.getPlayer(hunterId);
            if (hunter == null) continue;

            Player nearestRunner = null;
            double nearestDistSq = Double.MAX_VALUE;
            for (UUID runnerId : runners) {
                Player runner = Bukkit.getPlayer(runnerId);
                if (runner == null) continue;
                if (!runner.getWorld().equals(hunter.getWorld())) continue;
                double distSq = runner.getLocation().distanceSquared(hunter.getLocation());
                if (distSq < nearestDistSq) {
                    nearestDistSq = distSq;
                    nearestRunner = runner;
                }
            }

            if (nearestRunner != null) {
                hunter.setCompassTarget(nearestRunner.getLocation());
                portalCache.remove(hunterId);
                continue;
            }

            // Runner is in a different dimension — point to nearest portal
            if (doPortalSearch || !portalCache.containsKey(hunterId)) {
                Player anyRunner = getAnyOnlineRunner();
                if (anyRunner != null) {
                    Material portalMat = getPortalMaterial(hunter.getWorld(), anyRunner.getWorld());
                    if (portalMat != null) {
                        Location portal = findNearestPortal(hunter.getLocation(), portalMat);
                        if (portal != null) portalCache.put(hunterId, portal);
                    }
                }
            }

            Location cached = portalCache.get(hunterId);
            if (cached != null) hunter.setCompassTarget(cached);
        }

        if (doPortalSearch) lastPortalSearch = System.currentTimeMillis();
    }

    private Player getAnyOnlineRunner() {
        for (UUID runnerId : runners) {
            Player p = Bukkit.getPlayer(runnerId);
            if (p != null) return p;
        }
        return null;
    }

    private Material getPortalMaterial(World hunterWorld, World runnerWorld) {
        World.Environment h = hunterWorld.getEnvironment();
        World.Environment r = runnerWorld.getEnvironment();
        if ((h == World.Environment.NORMAL  && r == World.Environment.NETHER) ||
            (h == World.Environment.NETHER  && r == World.Environment.NORMAL)) {
            return Material.NETHER_PORTAL;
        }
        if (h == World.Environment.NORMAL   && r == World.Environment.THE_END) {
            return Material.END_PORTAL;
        }
        if (h == World.Environment.THE_END  && r == World.Environment.NORMAL) {
            return Material.END_PORTAL;
        }
        return null;
    }

    private Location findNearestPortal(Location from, Material portalBlock) {
        World world = from.getWorld();
        int cx = from.getBlockX();
        int cz = from.getBlockZ();

        int yMin, yMax;
        if (portalBlock == Material.END_PORTAL) {
            yMin = 0; yMax = 80;
        } else if (world.getEnvironment() == World.Environment.NETHER) {
            yMin = 0; yMax = 128;
        } else {
            yMin = 0; yMax = 200;
        }

        Location nearest = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (int dx = -128; dx <= 128; dx += 4) {
            for (int dz = -128; dz <= 128; dz += 4) {
                for (int y = yMin; y <= yMax; y++) {
                    if (world.getBlockAt(cx + dx, y, cz + dz).getType() == portalBlock) {
                        Location loc = new Location(world, cx + dx, y, cz + dz);
                        double dist = from.distanceSquared(loc);
                        if (dist < nearestDistSq) {
                            nearestDistSq = dist;
                            nearest = loc;
                        }
                        break;
                    }
                }
            }
        }

        return nearest;
    }

    public void endGame(String reason) {
        if (state == GameState.ENDED) return;
        state = GameState.ENDED;
        if (countdownTask != null) countdownTask.cancel();
        if (compassTask != null) compassTask.cancel();

        Bukkit.broadcastMessage("§8[§5QuietTone§8] " + s("quietmanhunt.game.over_broadcast", of("reason", reason)));

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendTitle(text(p, "quietmanhunt.game.over_title", no()), reason, 5, 60, 15);
            p.setBedSpawnLocation(null, true);
        }

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.setGameMode(GameMode.SPECTATOR);
                }
            }
        }.runTaskLater(QuietManhunt.getInstance(), 60L);
    }

    private void preparePlayersForGame() {
        for (World w : Bukkit.getWorlds()) {
            for (var e : w.getEntities()) {
                if (e instanceof Item) e.remove();
            }
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.setGameMode(GameMode.SURVIVAL);
            p.getInventory().clear();
            p.setBedSpawnLocation(null, true);
            p.setHealth(20.0);
            p.setFoodLevel(20);
            p.setSaturation(20f);
            p.setExp(0f);
            p.setLevel(0);
            p.setFireTicks(0);
            for (PotionEffect effect : p.getActivePotionEffects()) {
                p.removePotionEffect(effect.getType());
            }
            resetAdvancements(p);
        }
    }

    private void resetAdvancements(Player p) {
        Iterator<Advancement> it = Bukkit.getServer().advancementIterator();
        while (it.hasNext()) {
            Advancement adv = it.next();
            AdvancementProgress progress = p.getAdvancementProgress(adv);
            for (String c : progress.getAwardedCriteria()) {
                progress.revokeCriteria(c);
            }
        }
    }

    public void reset() {
        if (countdownTask != null) countdownTask.cancel();
        if (compassTask != null) compassTask.cancel();
        QuietManhunt.getInstance().getBanManager().reset();
        runners.clear();
        hunters.clear();
        portalCache.clear();
        lastPortalSearch = 0;
        timerSeconds = 0;
        rankedMode   = false;
        autoPrepare  = true;
        state = GameState.IDLE;
    }
}
