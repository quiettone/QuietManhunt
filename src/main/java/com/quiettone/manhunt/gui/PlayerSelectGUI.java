package com.quiettone.manhunt.gui;

import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.SelectionMode;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.Collection;
import java.util.List;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class PlayerSelectGUI {

    public static String getRunnerTitle() { return ChatColor.GREEN + s("quietmanhunt.gui.select.runner_title"); }
    public static String getHunterTitle() { return ChatColor.RED + s("quietmanhunt.gui.select.hunter_title"); }

    public static void open(Player opener, ManhuntManager manager, SelectionMode mode) {
        Collection<? extends Player> online = Bukkit.getOnlinePlayers();

        int size = (int) Math.ceil(online.size() / 9.0) * 9;
        if (size < 9)  size = 9;
        if (size > 54) size = 54;

        String title = mode == SelectionMode.RUNNER ? getRunnerTitle() : getHunterTitle();
        Inventory inv = Bukkit.createInventory(null, size, title);

        String statusRunner = s("quietmanhunt.gui.select.status_runner");
        String statusHunter = s("quietmanhunt.gui.select.status_hunter");
        String statusNone   = s("quietmanhunt.gui.select.status_none");

        int i = 0;
        for (Player target : online) {
            if (i >= size) break;

            ItemStack skull = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) skull.getItemMeta();
            meta.setOwningPlayer(target);
            meta.setDisplayName(ChatColor.WHITE + target.getName());

            String status = manager.isRunner(target.getUniqueId()) ? statusRunner
                : manager.isHunter(target.getUniqueId()) ? statusHunter
                : statusNone;
            meta.setLore(List.of(status));
            skull.setItemMeta(meta);
            inv.setItem(i++, skull);
        }

        opener.openInventory(inv);
    }
}
