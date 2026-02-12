package com.blussful.ss.commands;

import com.blussful.ss.managers.CheckManager;
import com.blussful.ss.managers.ConfigManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class SSMsgToggleCommand implements CommandExecutor {

    private final CheckManager checkManager;
    private final ConfigManager config;

    public SSMsgToggleCommand(CheckManager checkManager, ConfigManager config) {
        this.checkManager = checkManager;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage(config.getOnlyPlayersMessage());
            return true;
        }
        Player player = (Player) sender;

        if (!player.hasPermission("bl.ssmsg")) {
            player.sendMessage(config.getNoPermissionMessage());
            return true;
        }

        checkManager.toggleMessageForPlayer(player.getUniqueId());

        if (checkManager.isMessageToggledOff(player.getUniqueId())) {
            player.sendMessage(config.getMessagesDisabledMessage());
        } else {
            player.sendMessage(config.getMessagesEnabledMessage());
        }

        return true;
    }
}
