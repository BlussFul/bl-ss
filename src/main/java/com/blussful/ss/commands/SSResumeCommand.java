package com.blussful.ss.commands;

import com.blussful.ss.managers.CheckManager;
import com.blussful.ss.managers.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SSResumeCommand implements CommandExecutor, TabCompleter {

    private final CheckManager checkManager;
    private final ConfigManager config;

    public SSResumeCommand(CheckManager checkManager, ConfigManager config) {
        this.checkManager = checkManager;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(config.getOnlyPlayersMessage());
            return true;
        }
        Player checker = (Player) sender;

        if (!checker.hasPermission("bl.ssresume")) {
            checker.sendMessage(config.getNoPermissionMessage());
            return true;
        }

        if (args.length == 0) {
            checker.sendMessage(config.getSsresumeUsageMessage());
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            checker.sendMessage(config.getPlayerNotFoundMessage());
            return true;
        }

        if (!checkManager.isPlayerChecked(target.getUniqueId())) {
            checker.sendMessage(config.getPlayerNotCheckedMessage());
            return true;
        }

        checkManager.resumeCheckTimer(target, checker);

        checker.sendMessage(config.getTimerResumedChecker().replace("%target%", target.getName()));
        target.sendMessage(config.getTimerResumedTarget().replace("%checker%", checker.getName()));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> matches = new ArrayList<>();

            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(prefix) && checkManager.isPlayerChecked(p.getUniqueId())) {
                    matches.add(p.getName());
                }
            }
            return matches;
        }
        return Collections.emptyList();
    }
}
