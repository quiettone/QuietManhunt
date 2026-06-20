package com.quiettone.manhunt.listener;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.QuietManhunt;
import com.quiettone.manhunt.ban.BanManager;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class BanEnforcementListener implements Listener {

    private static final long WARN_COOLDOWN_MS = 5_000L;

    private final BanManager      banManager;
    private final ManhuntManager  manhuntManager;
    private final Map<UUID, Long> lastWarnTime = new HashMap<>();

    public BanEnforcementListener(BanManager banManager, ManhuntManager manhuntManager) {
        this.banManager     = banManager;
        this.manhuntManager = manhuntManager;
        startInventoryScan();
    }

    @EventHandler
    public void onCraft(PrepareItemCraftEvent event) {
        if (manhuntManager.getState() != GameState.RUNNING) return;
        var result = event.getInventory().getResult();
        if (result == null || result.getType() == Material.AIR) return;
        if (banManager.isBanned(result.getType())) {
            event.getInventory().setResult(new ItemStack(Material.AIR));
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (manhuntManager.getState() != GameState.RUNNING) return;
        if (banManager.isBanned(event.getItem().getItemStack().getType())) {
            event.setCancelled(true);
            warnPlayer(player);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (manhuntManager.getState() != GameState.RUNNING) return;

        boolean clickedInContainer = event.getClickedInventory() != null
                && event.getClickedInventory() != event.getView().getBottomInventory();

        if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && clickedInContainer) {
            ItemStack item = event.getCurrentItem();
            if (item != null && banManager.isBanned(item.getType())) {
                event.setCancelled(true);
                warnPlayer(player);
            }
            return;
        }

        if (clickedInContainer) {
            ItemStack item = event.getCurrentItem();
            if (item != null && banManager.isBanned(item.getType())) {
                event.setCancelled(true);
                warnPlayer(player);
            }
        }
    }

    private void startInventoryScan() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (manhuntManager.getState() != GameState.RUNNING) return;
                for (Player p : org.bukkit.Bukkit.getOnlinePlayers()) {
                    for (int i = 0; i < p.getInventory().getSize(); i++) {
                        ItemStack item = p.getInventory().getItem(i);
                        if (item == null || item.getType() == Material.AIR) continue;
                        if (banManager.isBanned(item.getType())) {
                            p.getInventory().setItem(i, null);
                            p.getWorld().dropItemNaturally(p.getLocation(), item);
                            warnPlayer(p);
                        }
                    }
                }
            }
        }.runTaskTimer(QuietManhunt.getInstance(), 40L, 40L);
    }

    private void warnPlayer(Player player) {
        long now = System.currentTimeMillis();
        if (now - lastWarnTime.getOrDefault(player.getUniqueId(), 0L) >= WARN_COOLDOWN_MS) {
            lastWarnTime.put(player.getUniqueId(), now);
            player.sendMessage(text(player, "quietmanhunt.ban.banned_item", no()));
        }
    }
}
