package com.quiettone.manhunt.ban;

import com.quiettone.manhunt.ManhuntManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Arrays;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class BanPhaseGUI {

    public static String getTitle() { return ChatColor.DARK_RED + s("quietmanhunt.gui.ban.title"); }

    static final int   SLOT_TIMER             = 4;
    static final int   SLOT_HUNTER_INDICATOR  = 0;
    static final int   SLOT_RUNNER_INDICATOR  = 8;
    static final int[] CATEGORY_SLOTS         = {
        18, 19, 20, 21, 22, 23, 24, 25, 26,
        27, 28, 29, 30, 31
    };
    static final int SLOT_HUNTER_STATUS   = 36;
    static final int SLOT_RUNNER_STATUS   = 44;
    static final int SLOT_HELP            = 49;

    private static Inventory shared;

    public static void open(Player player, BanManager banManager, ManhuntManager manager) {
        if (shared == null) {
            shared = Bukkit.createInventory(null, 54, getTitle());
            fillGlass(shared);
            setHelp(shared);
        }
        updateDynamic(shared, banManager);
        player.openInventory(shared);
    }

    public static void refreshAll(BanManager banManager, ManhuntManager manager) {
        if (shared == null) return;
        updateDynamic(shared, banManager);
    }

    public static void resetShared() {
        shared = null;
    }

    public static BanCategory getCategoryAt(int rawSlot) {
        for (int i = 0; i < CATEGORY_SLOTS.length; i++) {
            if (CATEGORY_SLOTS[i] == rawSlot) {
                BanCategory[] cats = BanCategory.values();
                return i < cats.length ? cats[i] : null;
            }
        }
        return null;
    }

    private static void fillGlass(Inventory inv) {
        ItemStack black  = glass(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack purple = glass(Material.PURPLE_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) inv.setItem(i, black);
        for (int col = 0; col < 9; col++) {
            inv.setItem(col,      purple);
            inv.setItem(45 + col, purple);
        }
    }

    private static void setHelp(Inventory inv) {
        inv.setItem(SLOT_HELP, item(Material.PAPER,
            s("quietmanhunt.gui.ban.help_title"),
            s("quietmanhunt.gui.ban.help_lore1"),
            s("quietmanhunt.gui.ban.help_lore2")));
    }

    private static void updateDynamic(Inventory inv, BanManager bm) {
        BanCategory hunterBan = bm.getHunterBan();
        BanCategory runnerBan = bm.getRunnerBan();
        int tl = bm.getTimeLeft();

        inv.setItem(SLOT_TIMER, item(Material.CLOCK,
            s("quietmanhunt.gui.ban.timer", of("time", tl)),
            s("quietmanhunt.gui.ban.timer_lore1"),
            s("quietmanhunt.gui.ban.timer_lore2")));

        if (hunterBan != null) {
            inv.setItem(SLOT_HUNTER_INDICATOR, item(Material.RED_STAINED_GLASS_PANE,
                s("quietmanhunt.gui.ban.hunter_has"),
                s("quietmanhunt.gui.ban.hunter_has_lore", of("category", hunterBan.getDisplayName()))));
        } else {
            inv.setItem(SLOT_HUNTER_INDICATOR, item(Material.RED_STAINED_GLASS_PANE,
                s("quietmanhunt.gui.ban.hunter_pending"),
                s("quietmanhunt.gui.ban.hunter_pending_lore")));
        }

        if (runnerBan != null) {
            inv.setItem(SLOT_RUNNER_INDICATOR, item(Material.BLUE_STAINED_GLASS_PANE,
                s("quietmanhunt.gui.ban.runner_has"),
                s("quietmanhunt.gui.ban.runner_has_lore", of("category", runnerBan.getDisplayName()))));
        } else {
            inv.setItem(SLOT_RUNNER_INDICATOR, item(Material.BLUE_STAINED_GLASS_PANE,
                s("quietmanhunt.gui.ban.runner_pending"),
                s("quietmanhunt.gui.ban.runner_pending_lore")));
        }

        BanCategory[] cats = BanCategory.values();
        for (int i = 0; i < CATEGORY_SLOTS.length; i++) {
            if (i >= cats.length) {
                inv.setItem(CATEGORY_SLOTS[i], glass(Material.BLACK_STAINED_GLASS_PANE));
                continue;
            }
            BanCategory cat  = cats[i];
            int         slot = CATEGORY_SLOTS[i];

            if (cat == hunterBan) {
                inv.setItem(slot, item(cat.getIcon(),
                    ChatColor.RED + "" + ChatColor.STRIKETHROUGH + cat.getDisplayName(),
                    s("quietmanhunt.gui.ban.cat_banned_hunter"),
                    s("quietmanhunt.gui.ban.cat_unselectable")));
            } else if (cat == runnerBan) {
                inv.setItem(slot, item(cat.getIcon(),
                    ChatColor.GREEN + "" + ChatColor.STRIKETHROUGH + cat.getDisplayName(),
                    s("quietmanhunt.gui.ban.cat_banned_runner"),
                    s("quietmanhunt.gui.ban.cat_unselectable")));
            } else {
                String num = ChatColor.DARK_GRAY + "[" + (i + 1) + "] ";
                inv.setItem(slot, item(cat.getIcon(),
                    ChatColor.GOLD + num + ChatColor.WHITE + cat.getDisplayName(),
                    s("quietmanhunt.gui.ban.cat_click"),
                    s("quietmanhunt.gui.ban.cat_or_cmd", of("num", i + 1))));
            }
        }

        if (hunterBan != null) {
            inv.setItem(SLOT_HUNTER_STATUS, item(Material.RED_CONCRETE,
                s("quietmanhunt.gui.ban.status_hunter_title"),
                hunterBan.getDisplayName(),
                s("quietmanhunt.gui.ban.status_banned")));
        } else {
            inv.setItem(SLOT_HUNTER_STATUS, item(Material.GRAY_CONCRETE,
                s("quietmanhunt.gui.ban.status_hunter_title"),
                s("quietmanhunt.gui.ban.status_waiting")));
        }

        if (runnerBan != null) {
            inv.setItem(SLOT_RUNNER_STATUS, item(Material.LIME_CONCRETE,
                s("quietmanhunt.gui.ban.status_runner_title"),
                runnerBan.getDisplayName(),
                s("quietmanhunt.gui.ban.status_banned")));
        } else {
            inv.setItem(SLOT_RUNNER_STATUS, item(Material.GRAY_CONCRETE,
                s("quietmanhunt.gui.ban.status_runner_title"),
                s("quietmanhunt.gui.ban.status_waiting")));
        }
    }

    private static ItemStack item(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack glass(Material mat) {
        ItemStack item = new ItemStack(mat);
        ItemMeta  meta = item.getItemMeta();
        meta.setDisplayName(" ");
        item.setItemMeta(meta);
        return item;
    }
}
