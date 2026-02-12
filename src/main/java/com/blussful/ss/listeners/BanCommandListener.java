package com.blussful.ss.listeners;

import com.blussful.ss.managers.CheckManager;
import com.blussful.ss.managers.ConfigManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.server.ServerCommandEvent;

public class BanCommandListener implements Listener {

    private final CheckManager checkManager;
    private final ConfigManager config;

    public BanCommandListener(CheckManager checkManager, ConfigManager config) {
        this.checkManager = checkManager;
        this.config = config;
    }

    @EventHandler
    public void onPlayerCommandPreprocess(PlayerCommandPreprocessEvent event) {
        String message = event.getMessage().toLowerCase();
        if (message.startsWith("/ban ") || message.startsWith("/tempban ")) {
            String[] parts = message.split(" ");
            if (parts.length >= 2) {
                String targetName = parts[1];
                Player target = event.getPlayer().getServer().getPlayerExact(targetName);
                if (target != null) {
                    if (checkManager.isPlayerBannedManually(target.getUniqueId())) {
                        event.setCancelled(true);
                        event.getPlayer().sendMessage(config.getPlayerAlreadyBannedMessage());
                    } else {
                        checkManager.markPlayerAsBannedManually(target.getUniqueId());
                    }
                }
            }
        }
    }



    @EventHandler
    public void onServerCommand(ServerCommandEvent event) {
        String command = event.getCommand().toLowerCase();
        if (command.startsWith("ban ") || command.startsWith("tempban ")) {
            String[] parts = command.split(" ");
            if (parts.length >= 2) {
                String targetName = parts[1];
                Player target = Bukkit.getPlayerExact(targetName);
                if (target != null) {
                    if (checkManager.isPlayerBannedManually(target.getUniqueId())) {
                        event.setCancelled(true);
                        Bukkit.getConsoleSender().sendMessage(config.getPlayerAlreadyBannedMessage());
                    } else {
                        checkManager.markPlayerAsBannedManually(target.getUniqueId());
                    }
                }
            }
        }
    }
}
