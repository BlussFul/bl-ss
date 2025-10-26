package com.blussful.ss.listeners;

import com.blussful.ss.managers.CheckManager;
import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.server.ServerCommandEvent;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.UUID;  // <-- Добавьте этот импорт

public class BanCommandListener implements Listener {

    private final CheckManager checkManager;

    public BanCommandListener(CheckManager checkManager) {
        this.checkManager = checkManager;
    }

    // Перехват команд бана от игроков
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
                        event.getPlayer().sendMessage(ChatColor.RED + "Этот игрок уже забанен.");
                    } else {
                        checkManager.markPlayerAsBannedManually(target.getUniqueId());
                    }
                }
            }
        }
    }

    // Перехват команд бана из консоли или других источников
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
                        Bukkit.getConsoleSender().sendMessage(ChatColor.RED + "Попытка повторного бана игрока " + targetName + " отменена.");
                    } else {
                        checkManager.markPlayerAsBannedManually(target.getUniqueId());
                    }
                }
            }
        }
    }

    // При кике игрока (например, при бане) помечаем его как забаненного вручную и останавливаем проверку
    @EventHandler
    public void onPlayerKick(PlayerKickEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        if (checkManager.isPlayerChecked(playerId)) {
            // Помечаем игрока как забаненного вручную (например, античит кикнул)
            checkManager.markPlayerAsBannedManually(playerId);

            // Получаем UUID проверяющего
            UUID checkerId = checkManager.getChecker(playerId);
            Player checker = (checkerId != null) ? Bukkit.getPlayer(checkerId) : null;

            if (checker != null) {
                // Останавливаем проверку и таймеры через stopCheck
                checkManager.stopCheck(checker, player);
            } else {
                // Если проверяющий не найден, вручную очищаем таймеры и состояния
                checkManager.getCheckingMap().remove(playerId);

                BukkitRunnable titleTask = checkManager.getTitleTasks().remove(playerId);
                if (titleTask != null) titleTask.cancel();

                BukkitRunnable timerTask = checkManager.getTimerTasks().remove(playerId);
                if (timerTask != null) timerTask.cancel();

                checkManager.restorePlatform(player);

                checkManager.getPullingDownPlayers().remove(playerId);
            }
        }
    }
}
