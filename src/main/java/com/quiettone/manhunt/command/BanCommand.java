package com.quiettone.manhunt.command;

import com.quiettone.manhunt.ManhuntManager;
import com.quiettone.manhunt.ban.BanCategory;
import com.quiettone.manhunt.ban.BanManager;
import com.quiettone.manhunt.ban.BanPhaseGUI;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

import static com.quiettone.manhunt.QuietManhuntMessages.*;

public class BanCommand implements CommandExecutor {

    private final BanManager     banManager;
    private final ManhuntManager manhuntManager;

    public BanCommand(BanManager banManager, ManhuntManager manhuntManager) {
        this.banManager     = banManager;
        this.manhuntManager = manhuntManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(text(null, "quietmanhunt.error.players_only", no()));
            return true;
        }

        if (!banManager.isBanPhaseActive()) {
            player.sendMessage(text(player, "quietmanhunt.ban.not_active", no()));
            return true;
        }

        UUID    uuid     = player.getUniqueId();
        boolean isHunter = manhuntManager.isHunter(uuid);
        boolean isRunner = manhuntManager.isRunner(uuid);

        if (!isHunter && !isRunner) {
            player.sendMessage(text(player, "quietmanhunt.ban.not_in_game", no()));
            return true;
        }

        BanCategory[] cats = BanCategory.values();

        if (args.length == 0) {
            BanPhaseGUI.open(player, banManager, manhuntManager);
            return true;
        }

        int index;
        try {
            index = Integer.parseInt(args[0]) - 1;
        } catch (NumberFormatException e) {
            player.sendMessage(text(player, "quietmanhunt.ban.invalid_number", no()));
            return true;
        }

        if (index < 0 || index >= cats.length) {
            player.sendMessage(text(player, "quietmanhunt.ban.invalid_range", of("max", cats.length)));
            return true;
        }

        BanCategory chosen = cats[index];

        if (isHunter) {
            if (banManager.getHunterBan() != null) {
                player.sendMessage(text(player, "quietmanhunt.ban.hunter_already",
                    of("category", banManager.getHunterBan().getDisplayName())));
                return true;
            }
            if (chosen == banManager.getRunnerBan()) {
                player.sendMessage(text(player, "quietmanhunt.ban.already_banned_by_other", no()));
                return true;
            }
            if (!banManager.submitHunterBan(chosen)) {
                player.sendMessage(text(player, "quietmanhunt.ban.failed", no()));
            }
        } else {
            if (banManager.getRunnerBan() != null) {
                player.sendMessage(text(player, "quietmanhunt.ban.runner_already",
                    of("category", banManager.getRunnerBan().getDisplayName())));
                return true;
            }
            if (chosen == banManager.getHunterBan()) {
                player.sendMessage(text(player, "quietmanhunt.ban.already_banned_by_other", no()));
                return true;
            }
            if (!banManager.submitRunnerBan(chosen)) {
                player.sendMessage(text(player, "quietmanhunt.ban.failed", no()));
            }
        }

        return true;
    }
}
