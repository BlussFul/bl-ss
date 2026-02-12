package com.blussful.ss.commands;

import com.blussful.ss.managers.ConfigManager;
import com.blussful.ss.blSS;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

public class SSReloadCommand implements CommandExecutor {

    private final blSS plugin;
    private final ConfigManager config;

    public SSReloadCommand(blSS plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("bl.ss.reload")) {
            sender.sendMessage(config.getNoPermissionMessage());
            return true;
        }

        plugin.reloadConfig();
        config.reloadConfigValues();

        sender.sendMessage(config.getConfigReloadedMessage());

        return true;
    }
}
