package com.quiettone.manhunt.listener;

import com.quiettone.manhunt.GameState;
import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.SelectionMode;
import com.quiettone.manhunt.QuietManhunt;
import com.quiettone.manhunt.ban.BanCategory;
import com.quiettone.manhunt.ban.BanManager;
import com.quiettone.manhunt.ban.BanPhaseGUI;
import com.quiettone.manhunt.gui.ManhuntGUI;
import com.quiettone.manhunt.gui.PlayerSelectGUI;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Arrays;
import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class GUIListener implements Listener {

    private final ManhuntManager manager;

    public GUIListener(ManhuntManager manager) {
        this.manager = manager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().getTitle();

        if (title.equals(ManhuntGUI.TITLE)) {
            event.setCancelled(true);
            handleMainGUI(player, event);
        } else if (title.equals(PlayerSelectGUI.getRunnerTitle())) {
            event.setCancelled(true);
            handleSelectGUI(player, event, SelectionMode.RUNNER);
        } else if (title.equals(PlayerSelectGUI.getHunterTitle())) {
            event.setCancelled(true);
            handleSelectGUI(player, event, SelectionMode.HUNTER);
        } else if (title.equals(BanPhaseGUI.getTitle())) {
            event.setCancelled(true);
            handleBanGUI(player, event);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        String title = event.getView().getTitle();
        if (title.equals(ManhuntGUI.TITLE)
                || title.equals(PlayerSelectGUI.getRunnerTitle())
                || title.equals(PlayerSelectGUI.getHunterTitle())
                || title.equals(BanPhaseGUI.getTitle())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        String title = event.getView().getTitle();

        if (title.equals(ManhuntGUI.TITLE)
                || title.equals(PlayerSelectGUI.getRunnerTitle())
                || title.equals(PlayerSelectGUI.getHunterTitle())
                || title.equals(BanPhaseGUI.getTitle())) {
            player.setItemOnCursor(null);
        }

        if (title.equals(PlayerSelectGUI.getRunnerTitle()) || title.equals(PlayerSelectGUI.getHunterTitle())) {
            Bukkit.getScheduler().runTaskLater(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager), 1L);
        }
    }

    private void handleMainGUI(Player player, InventoryClickEvent event) {
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == ManhuntGUI.getSlotTimer()) {
            if (event.getClick() == ClickType.SHIFT_LEFT) {
                manager.resetTimer();
            } else if (event.getClick() == ClickType.LEFT) {
                manager.addTime(10);
            }
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager));
            return;
        }

        if (slot == ManhuntGUI.getSlotRanked()) {
            manager.toggleRankedMode();
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager));
            return;
        }

        if (slot == ManhuntGUI.getSlotEnderPearl()) {
            manager.toggleAutoPrepare();
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager));
            return;
        }

        if (slot == ManhuntGUI.getSlotStart()) {
            if (manager.getRunners().isEmpty() || manager.getHunters().isEmpty()) {
                player.sendMessage(text(player, "quietmanhunt.error.need_runner_hunter", no()));
                return;
            }
            if (manager.getState() != GameState.IDLE) {
                player.sendMessage(text(player, "quietmanhunt.error.game_active", no()));
                return;
            }
            player.closeInventory();
            if (manager.isAutoPrepare()) {
                QuietManhunt.getInstance().getPrepareCommand()
                    .runPrepare(player.getWorld(), manager::startGame);
            } else {
                manager.startGame();
            }
            return;
        }

        if (slot == ManhuntGUI.getSlotAddRunner()) {
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> PlayerSelectGUI.open(player, manager, SelectionMode.RUNNER));
            return;
        }

        if (slot == ManhuntGUI.getSlotAddHunter()) {
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> PlayerSelectGUI.open(player, manager, SelectionMode.HUNTER));
            return;
        }

        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType() != Material.PLAYER_HEAD) return;

        UUID target = getSkullOwner(item);
        if (target == null) return;

        if (Arrays.stream(ManhuntGUI.getRunnerSlots()).anyMatch(s -> s == slot)) {
            manager.toggleRunner(target);
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager));
        } else if (Arrays.stream(ManhuntGUI.getHunterSlots()).anyMatch(s -> s == slot)) {
            manager.toggleHunter(target);
            Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
                () -> ManhuntGUI.open(player, manager));
        }
    }

    private void handleBanGUI(Player player, InventoryClickEvent event) {
        int slot = event.getRawSlot();
        BanCategory category = BanPhaseGUI.getCategoryAt(slot);
        if (category == null) return;

        BanManager banManager = QuietManhunt.getInstance().getBanManager();
        if (!banManager.isBanPhaseActive()) return;

        UUID uuid = player.getUniqueId();

        if (manager.isHunter(uuid)) {
            if (banManager.getHunterBan() != null) {
                player.sendMessage(text(player, "quietmanhunt.ban.hunter_already",
                    of("category", banManager.getHunterBan().getDisplayName())));
                return;
            }
            if (category == banManager.getRunnerBan()) {
                player.sendMessage(text(player, "quietmanhunt.ban.already_banned_by_other", no()));
                return;
            }
            banManager.submitHunterBan(category);

        } else if (manager.isRunner(uuid)) {
            if (banManager.getRunnerBan() != null) {
                player.sendMessage(text(player, "quietmanhunt.ban.runner_already",
                    of("category", banManager.getRunnerBan().getDisplayName())));
                return;
            }
            if (category == banManager.getHunterBan()) {
                player.sendMessage(text(player, "quietmanhunt.ban.already_banned_by_other", no()));
                return;
            }
            banManager.submitRunnerBan(category);

        } else {
            player.sendMessage(text(player, "quietmanhunt.ban.not_in_game", no()));
        }
    }

    private void handleSelectGUI(Player player, InventoryClickEvent event, SelectionMode mode) {
        ItemStack item = event.getCurrentItem();
        if (item == null || item.getType() != Material.PLAYER_HEAD) return;

        UUID target = getSkullOwner(item);
        if (target == null) return;

        if (mode == SelectionMode.RUNNER) {
            manager.toggleRunner(target);
        } else {
            manager.toggleHunter(target);
        }

        Bukkit.getScheduler().runTask(QuietManhunt.getInstance(),
            () -> PlayerSelectGUI.open(player, manager, mode));
    }

    private UUID getSkullOwner(ItemStack item) {
        if (!(item.getItemMeta() instanceof SkullMeta meta)) return null;
        if (meta.getOwningPlayer() == null) return null;
        return meta.getOwningPlayer().getUniqueId();
    }
}
