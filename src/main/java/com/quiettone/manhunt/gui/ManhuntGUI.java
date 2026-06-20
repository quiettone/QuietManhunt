package com.quiettone.manhunt.gui;

import com.quiettone.manhunt.ManhuntManager;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

@SuppressWarnings("deprecation")
public class ManhuntGUI {

    public static final String TITLE = ChatColor.DARK_RED + "⚔ Manhunt";

    private static final int[] RUNNER_SLOTS = {9, 10, 11, 12, 18, 19, 20, 21, 27, 28, 29, 30};
    private static final int[] HUNTER_SLOTS = {14, 15, 16, 17, 23, 24, 25, 26, 32, 33, 34, 35};

    private static final int SLOT_RUNNER_LABEL = 2;
    private static final int SLOT_HUNTER_LABEL = 6;
    private static final int SLOT_ADD_RUNNER   = 36;
    private static final int SLOT_ADD_HUNTER   = 44;
    private static final int SLOT_TIMER        = 45;
    private static final int SLOT_RANKED       = 50;
    private static final int SLOT_ENDER_PEARL  = 52;
    private static final int SLOT_START        = 53;

    public static int[] getRunnerSlots()    { return RUNNER_SLOTS; }
    public static int[] getHunterSlots()    { return HUNTER_SLOTS; }
    public static int   getSlotAddRunner()  { return SLOT_ADD_RUNNER; }
    public static int   getSlotAddHunter()  { return SLOT_ADD_HUNTER; }
    public static int   getSlotTimer()      { return SLOT_TIMER; }
    public static int   getSlotRanked()     { return SLOT_RANKED; }
    public static int   getSlotEnderPearl() { return SLOT_ENDER_PEARL; }
    public static int   getSlotStart()      { return SLOT_START; }

    public static void open(Player player, ManhuntManager manager) {
        Inventory inv = Bukkit.createInventory(null, 54, TITLE);

        ItemStack sep = glass(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int row = 0; row < 6; row++) inv.setItem(row * 9 + 4, sep);

        inv.setItem(SLOT_RUNNER_LABEL, item(Material.LIME_DYE,
            s("quietmanhunt.gui.runners_label"),
            s("quietmanhunt.gui.runners_count", of("count", manager.getRunners().size()))));
        inv.setItem(SLOT_HUNTER_LABEL, item(Material.RED_DYE,
            s("quietmanhunt.gui.hunters_label"),
            s("quietmanhunt.gui.hunters_count", of("count", manager.getHunters().size()))));

        for (int col : new int[]{0, 1, 3}) inv.setItem(col, glass(Material.LIME_STAINED_GLASS_PANE, " "));
        for (int col : new int[]{5, 7, 8}) inv.setItem(col, glass(Material.RED_STAINED_GLASS_PANE, " "));

        String skullLore = s("quietmanhunt.gui.skull_lore");
        String emptyRunner = s("quietmanhunt.gui.slot_empty");
        String emptyHunter = s("quietmanhunt.gui.slot_empty");

        List<UUID> runners = new ArrayList<>(manager.getRunners());
        for (int i = 0; i < RUNNER_SLOTS.length; i++) {
            inv.setItem(RUNNER_SLOTS[i], i < runners.size()
                 ? skull(runners.get(i), skullLore)
                : glass(Material.LIME_STAINED_GLASS_PANE, emptyRunner));
        }

        List<UUID> hunters = new ArrayList<>(manager.getHunters());
        for (int i = 0; i < HUNTER_SLOTS.length; i++) {
            inv.setItem(HUNTER_SLOTS[i], i < hunters.size()
                 ? skull(hunters.get(i), skullLore)
                : glass(Material.RED_STAINED_GLASS_PANE, emptyHunter));
        }

        inv.setItem(SLOT_ADD_RUNNER, item(Material.LIME_CONCRETE,
            s("quietmanhunt.gui.add_runner"),
            s("quietmanhunt.gui.add_runner_lore")));
        inv.setItem(SLOT_ADD_HUNTER, item(Material.RED_CONCRETE,
            s("quietmanhunt.gui.add_hunter"),
            s("quietmanhunt.gui.add_hunter_lore")));
        for (int col : new int[]{1, 2, 3}) inv.setItem(36 + col, glass(Material.LIME_STAINED_GLASS_PANE, " "));
        for (int col : new int[]{5, 6, 7}) inv.setItem(36 + col, glass(Material.RED_STAINED_GLASS_PANE, " "));

        String timerDisplay = manager.getTimerSeconds() > 0
            ? s("quietmanhunt.gui.timer_value", of("seconds", manager.getTimerSeconds()))
            : s("quietmanhunt.gui.timer_none");
        inv.setItem(SLOT_TIMER, item(Material.CLOCK,
            s("quietmanhunt.gui.timer"),
            s("quietmanhunt.gui.timer_lore_time", of("time", timerDisplay)),
            "",
            s("quietmanhunt.gui.timer_lore_add"),
            s("quietmanhunt.gui.timer_lore_reset")));

        boolean ranked = manager.isRankedMode();
        inv.setItem(SLOT_RANKED, item(Material.NETHER_STAR,
            ranked ? s("quietmanhunt.gui.ranked_on") : s("quietmanhunt.gui.ranked_off"),
            ranked ? s("quietmanhunt.gui.ranked_on_lore") : s("quietmanhunt.gui.ranked_off_lore"),
            "",
            s("quietmanhunt.gui.ranked_toggle")));

        boolean autoPrepare = manager.isAutoPrepare();
        inv.setItem(SLOT_ENDER_PEARL, item(Material.ENDER_PEARL,
            autoPrepare ? s("quietmanhunt.gui.autoprepare_on") : s("quietmanhunt.gui.autoprepare_off"),
            autoPrepare ? s("quietmanhunt.gui.autoprepare_on_lore") : s("quietmanhunt.gui.autoprepare_off_lore"),
            "",
            s("quietmanhunt.gui.autoprepare_toggle")));

        boolean ready = !manager.getRunners().isEmpty() && !manager.getHunters().isEmpty();
        inv.setItem(SLOT_START, item(
            ready ? Material.LIME_CONCRETE : Material.GRAY_CONCRETE,
            ready ? s("quietmanhunt.gui.start_ready") : s("quietmanhunt.gui.start_not_ready"),
            ready ? s("quietmanhunt.gui.start_lore_ready") : s("quietmanhunt.gui.start_lore_not_ready")));

        ItemStack fill = glass(Material.BLACK_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < 54; i++) {
            if (inv.getItem(i) == null) inv.setItem(i, fill);
        }

        player.openInventory(inv);
    }

    private static ItemStack skull(UUID uuid, String loreLine) {
        ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) skull.getItemMeta();
        OfflinePlayer op = Bukkit.getOfflinePlayer(uuid);
        meta.setOwningPlayer(op);
        String name = op.getName() != null ? op.getName() : uuid.toString().substring(0, 8);
        meta.setDisplayName(ChatColor.WHITE + name);
        meta.setLore(List.of(loreLine));
        skull.setItemMeta(meta);
        return skull;
    }

    private static ItemStack item(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack glass(Material mat, String name) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        item.setItemMeta(meta);
        return item;
    }
}
