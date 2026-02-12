package com.blussful.ss.commands;

import com.blussful.ss.managers.CheckManager;
import com.blussful.ss.managers.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.command.*;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class SSCommand implements CommandExecutor, TabCompleter {

    private final CheckManager checkManager;
    private final ConfigManager config;

    public SSCommand(CheckManager checkManager, ConfigManager config) {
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

        if (!checker.hasPermission("bl.ss")) {
            checker.sendMessage(config.getNoPermissionMessage());
            return true;
        }

        if (args.length == 0) {
            displayHelp(checker);
            return true;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            checker.sendMessage(config.getPlayerNotFoundMessage());
            return true;
        }

        if (checker.getUniqueId().equals(target.getUniqueId())) {
            checker.sendMessage(config.getCannotCheckSelfMessage());
            return true;
        }

        if (target.hasPermission("bl.ss.bypass")) {
            checker.sendMessage(config.getCannotCheckPlayerMessage());
            return true;
        }

        boolean teleport = args.length > 1 && args[1].equalsIgnoreCase("-a");
        UUID targetId = target.getUniqueId();

        if (checkManager.isPlayerChecked(targetId)) {
            checkManager.stopCheck(checker, target);
            checker.sendMessage(config.getCheckStopChecker().replace("%target%", target.getName()));
            target.sendMessage(config.getCheckStopTarget().replace("%checker%", checker.getName()));
        } else {
            checkManager.startCheck(checker, target, teleport);
            checker.sendMessage(config.getCheckStartChecker().replace("%target%", target.getName()));
            target.sendMessage(config.getCheckStartTarget().replace("%checker%", checker.getName()));
        }

        return true;
    }

    private void displayHelp(Player checker) {
        for (String line : config.getHelpMessages()) {
            checker.sendMessage(line);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            String prefix = args[0].toLowerCase();
            List<String> matches = new ArrayList<>();
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(prefix)) {
                    matches.add(p.getName());
                }
            }
            return matches;
        }

        if (args.length == 2) {
            if ("-a".startsWith(args[1].toLowerCase())) return Collections.singletonList("-a");
        }

        return Collections.emptyList();
    }
}
