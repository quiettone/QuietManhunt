package com.quiettone.manhunt.command;

import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.QuietManhunt;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.generator.structure.Structure;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.StructureSearchResult;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class PrepareCommand implements CommandExecutor {

    private final JavaPlugin plugin;
    private final List<Location> visitedLocations = new ArrayList<>();
    private final Random rng = new Random();

    public PrepareCommand(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("quiet.manhunt")) {
            sender.sendMessage(text(sender, "quietmanhunt.error.op_only", no()));
            return true;
        }
        runPrepare(Bukkit.getWorlds().get(0), null);
        return true;
    }

    public void runPrepare(World world, Runnable onReady) {
        Bukkit.broadcastMessage(s("quietmanhunt.prepare.searching"));

        Structure villagePlains = Registry.STRUCTURE.get(NamespacedKey.minecraft("village_plains"));
        if (villagePlains == null) {
            Bukkit.broadcastMessage(s("quietmanhunt.prepare.no_structure"));
            if (onReady != null) onReady.run();
            return;
        }

        searchVillage(world, villagePlains, buildSearchCenter(world), false, onReady);
    }

    private void searchVillage(World world, Structure villagePlains, Location center, boolean isRetry, Runnable onReady) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            int biomeRadius = QuietManhunt.getInstance().getConfig().getInt("biome-search-radius", 15000);
            Location plains = world.locateNearestBiome(center, Biome.PLAINS, biomeRadius);

            if (plains == null) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    Bukkit.broadcastMessage(s("quietmanhunt.prepare.no_biome"));
                    if (onReady != null) onReady.run();
                });
                return;
            }
            plains.setY(64);
            final Location finalPlains = plains;

            Bukkit.getScheduler().runTask(plugin, () -> {
                StructureSearchResult result = world.locateNearestStructure(finalPlains, villagePlains, 500, false);

                if (result == null || isVisited(result.getLocation())) {
                    if (isRetry) {
                        Bukkit.broadcastMessage(s("quietmanhunt.prepare.no_new_village"));
                        if (onReady != null) onReady.run();
                    } else {
                        searchVillage(world, villagePlains, randomOffset(world, 4000, 7000), true, onReady);
                    }
                    return;
                }

                spawnAtVillage(world, result.getLocation(), onReady);
            });
        });
    }

    private void spawnAtVillage(World world, Location villageLoc, Runnable onReady) {
        if (isVisited(villageLoc)) {
            Bukkit.broadcastMessage(s("quietmanhunt.prepare.no_new_village"));
            if (onReady != null) onReady.run();
            return;
        }

        visitedLocations.add(villageLoc.clone());

        double angle = rng.nextDouble() * 2 * Math.PI;
        int dist = QuietManhunt.getInstance().getConfig().getInt("village-spawn-distance", 50);
        int x = villageLoc.getBlockX() + (int) (Math.cos(angle) * dist);
        int z = villageLoc.getBlockZ() + (int) (Math.sin(angle) * dist);
        int y = world.getHighestBlockYAt(x, z) + 1;
        for (int attempt = 0; attempt < 10; attempt++) {
            Material surface = world.getBlockAt(x, y - 1, z).getType();
            if (surface != Material.WATER && surface != Material.LAVA) break;
            angle = rng.nextDouble() * 2 * Math.PI;
            x = villageLoc.getBlockX() + (int) (Math.cos(angle) * dist);
            z = villageLoc.getBlockZ() + (int) (Math.sin(angle) * dist);
            y = world.getHighestBlockYAt(x, z) + 1;
        }
        final Location spawnLoc = new Location(world, x + 0.5, y, z + 0.5);

        double dx = x - villageLoc.getBlockX();
        double dz = z - villageLoc.getBlockZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.01) { dx = 1; dz = 0; len = 1; }
        final double awayAngle = Math.atan2(dz / len, dx / len);

        ManhuntManager mgr = QuietManhunt.getInstance().getManager();
        List<UUID> hunterList = new ArrayList<>(mgr.getHunters());
        int hunterCount = Math.max(1, hunterList.size());

        Map<UUID, Location> playerSpawns = new HashMap<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID uuid = p.getUniqueId();
            if (mgr.isHunter(uuid)) {
                int idx = hunterList.indexOf(uuid);
                double spread = hunterCount > 1
                    ? (Math.PI / 3.0) * (idx - (hunterCount - 1) / 2.0) / (hunterCount - 1)
                    : 0;
                double hAngle = awayAngle + spread;
                int hx = x + (int) (Math.cos(hAngle) * 25);
                int hz = z + (int) (Math.sin(hAngle) * 25);
                int hy = world.getHighestBlockYAt(hx, hz) + 1;
                if (world.getBlockAt(hx, hy - 1, hz).getType() == Material.WATER
                        || world.getBlockAt(hx, hy - 1, hz).getType() == Material.LAVA) {
                    hx = x + (int) (Math.cos(hAngle) * 25) + rng.nextInt(7) - 3;
                    hz = z + (int) (Math.sin(hAngle) * 25) + rng.nextInt(7) - 3;
                    hy = world.getHighestBlockYAt(hx, hz) + 1;
                }
                playerSpawns.put(uuid, new Location(world, hx + 0.5, hy, hz + 0.5));
            } else {
                playerSpawns.put(uuid, spawnLoc);
            }
        }

        Bukkit.broadcastMessage(s("quietmanhunt.prepare.loading_chunks"));

        Set<Long> loadedKeys = new HashSet<>();
        List<CompletableFuture<?>> futures = new ArrayList<>();

        for (Location loc : playerSpawns.values()) {
            int cx0 = loc.getBlockX() >> 4, cz0 = loc.getBlockZ() >> 4;
            for (int cx = cx0 - 4; cx <= cx0 + 4; cx++) {
                for (int cz = cz0 - 4; cz <= cz0 + 4; cz++) {
                    long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
                    if (loadedKeys.add(key)) futures.add(world.getChunkAtAsync(cx, cz));
                }
            }
        }
        int chunkX = x >> 4, chunkZ = z >> 4;
        for (int cx = chunkX - 4; cx <= chunkX + 4; cx++) {
            for (int cz = chunkZ - 4; cz <= chunkZ + 4; cz++) {
                long key = ((long) cx << 32) | (cz & 0xFFFFFFFFL);
                if (loadedKeys.add(key)) futures.add(world.getChunkAtAsync(cx, cz));
            }
        }

        final int finalX = x, finalY = y, finalZ = z;
        String loadingSubtitle = s("quietmanhunt.prepare.loading_subtitle");

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
            .thenRun(() -> Bukkit.getScheduler().runTask(plugin, () -> {
                world.setSpawnLocation(spawnLoc);

                for (Player p : Bukkit.getOnlinePlayers()) {
                    p.setGameMode(GameMode.ADVENTURE);
                    p.setFlying(false);
                    p.setAllowFlight(false);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 6000, 1, false, false));
                    p.sendTitle("", loadingSubtitle, 5, 40, 5);
                }

                List<CompletableFuture<Boolean>> tpFutures = new ArrayList<>();
                for (Player p : Bukkit.getOnlinePlayers()) {
                    tpFutures.add(p.teleportAsync(playerSpawns.getOrDefault(p.getUniqueId(), spawnLoc)));
                }

                CompletableFuture.allOf(tpFutures.toArray(new CompletableFuture[0]))
                    .thenRun(() -> Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        Bukkit.broadcastMessage(s("quietmanhunt.prepare.found",
                            of("x", finalX, "y", finalY, "z", finalZ)));

                        Bukkit.getScheduler().runTaskLater(plugin, () -> {
                            for (Player p : Bukkit.getOnlinePlayers()) {
                                p.removePotionEffect(PotionEffectType.BLINDNESS);
                                p.sendTitle("", "", 5, 1, 10);
                            }
                            if (onReady != null) onReady.run();
                        }, 60L);
                    }, 0L));
            }));
    }

    private Location buildSearchCenter(World world) {
        if (visitedLocations.isEmpty()) return world.getSpawnLocation();
        return randomOffset(world, 3000, 6000);
    }

    private Location randomOffset(World world, int minDist, int maxDist) {
        double angle = rng.nextDouble() * 2 * Math.PI;
        int dist = minDist + rng.nextInt(maxDist - minDist);
        int x = (int) (Math.cos(angle) * dist);
        int z = (int) (Math.sin(angle) * dist);
        return new Location(world, x, 64, z);
    }

    private boolean isVisited(Location loc) {
        return visitedLocations.stream().anyMatch(v ->
            v.getWorld().equals(loc.getWorld())
            && Math.abs(v.getBlockX() - loc.getBlockX()) < 500
            && Math.abs(v.getBlockZ() - loc.getBlockZ()) < 500);
    }
}
