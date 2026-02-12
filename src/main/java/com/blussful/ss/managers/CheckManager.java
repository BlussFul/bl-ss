package com.blussful.ss.managers;

import com.blussful.ss.blSS;
import me.clip.placeholderapi.PlaceholderAPI;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.ChatMessageType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class CheckManager {

    private final blSS plugin;
    private final ConfigManager config;

    private final Map<UUID, UUID> checkingMap = new HashMap<>();
    private final Map<UUID, BukkitRunnable> titleTasks = new HashMap<>();
    private final Map<UUID, BukkitRunnable> timerTasks = new HashMap<>();
    private final Map<UUID, Map<UUID, Integer>> checkerTimers = new HashMap<>();
    private final Map<UUID, BukkitRunnable> checkerActionBarTasks = new HashMap<>();
    private final Map<UUID, List<BlockState>> originalBlockStates = new HashMap<>();
    private final Set<UUID> opMessageToggleOff = new HashSet<>();
    private final Set<UUID> pullingDownPlayers = new HashSet<>();
    private final Set<UUID> manuallyBannedPlayers = new HashSet<>();

    // Хранение оригинальных суффиксов игроков
    private final Map<UUID, String> originalSuffixes = new HashMap<>();

    public CheckManager(blSS plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** ------------------- ПРОВЕРКА ------------------- **/
    public boolean isPlayerChecked(UUID playerId) {
        return checkingMap.containsKey(playerId);
    }

    public UUID getChecker(UUID targetId) {
        return checkingMap.get(targetId);
    }

    public void startCheck(Player checker, Player target, boolean teleportToCheckLocation) {
        UUID targetId = target.getUniqueId();
        checkingMap.put(targetId, checker.getUniqueId());

        // Сохраняем оригинальный суффикс и ставим временный
        setTemporarySuffix(target, config.getSuffixDuringCheck());

        // Блокировка игрока
        target.setWalkSpeed(0f);
        target.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, Integer.MAX_VALUE, 1, false, false));

        // Локация для проверки
        Location loc = teleportToCheckLocation && config.getCheckLocation() != null
                ? roundLocationY(config.getCheckLocation())
                : getSafeLocationBelow(target);

        target.teleport(loc);

        if (!teleportToCheckLocation) {
            if (config.isPlatformEnabled()) buildPlatform(target, loc);
            else pullPlayerDown(target, -70);
        } else if (config.getCheckLocation() != null) {
            Location checkerLoc = config.getCheckLocation().clone().add(1, 0, 0);
            checker.teleport(checkerLoc);
        }

        target.sendTitle(config.getTitleMain(), config.getTitleSub(), 10, 70, 20);

        // Задача для повторного показа титула
        BukkitRunnable titleTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!checkingMap.containsKey(target.getUniqueId())) {
                    this.cancel();
                    titleTasks.remove(target.getUniqueId());
                    return;
                }
                target.sendTitle(config.getTitleMain(), config.getTitleSub(), 10, 70, 20);
            }
        };
        titleTask.runTaskTimer(plugin, 0L, 60L);
        titleTasks.put(targetId, titleTask);

        Map<UUID, Integer> map = checkerTimers.computeIfAbsent(checker.getUniqueId(), k -> new HashMap<>());
        map.put(targetId, config.getCheckDurationSeconds());

        startCheckerActionBarTask(checker);
        createAndStartTimerTask(target, checker);
    }

    public void stopCheck(Player checker, Player target) {
        UUID targetId = target.getUniqueId();
        checkingMap.remove(targetId);

        // Восстанавливаем оригинальный суффикс
        restoreOriginalSuffix(target);

        target.setWalkSpeed(0.2f);
        target.removePotionEffect(PotionEffectType.BLINDNESS);

        BukkitRunnable titleTask = titleTasks.remove(targetId);
        if (titleTask != null) titleTask.cancel();

        BukkitRunnable timerTask = timerTasks.remove(targetId);
        if (timerTask != null) timerTask.cancel();

        target.sendTitle("", "", 0, 0, 0);

        restorePlatform(target);
        pullingDownPlayers.remove(targetId);

        UUID checkerId = checker.getUniqueId();
        Map<UUID, Integer> map = checkerTimers.get(checkerId);
        if (map != null) {
            map.remove(targetId);
            if (map.isEmpty()) {
                checkerTimers.remove(checkerId);
                BukkitRunnable task = checkerActionBarTasks.remove(checkerId);
                if (task != null) task.cancel();
            }
        }
    }

    public void pauseCheckTimer(Player target) {
        UUID targetId = target.getUniqueId();
        BukkitRunnable timerTask = timerTasks.remove(targetId);
        if (timerTask != null) {
            timerTask.cancel();
        }
    }

    public void resumeCheckTimer(Player target, Player checker) {
        UUID targetId = target.getUniqueId();
        
        // If timer already running, don't start another
        if (timerTasks.containsKey(targetId)) {
            return;
        }
        
        // Get current time left from checkerTimers
        Map<UUID, Integer> map = checkerTimers.get(checker.getUniqueId());
        if (map == null || !map.containsKey(targetId)) {
            // No timer data, start fresh
            createAndStartTimerTask(target, checker);
            return;
        }
        
        // Resume with remaining time
        createAndStartTimerTask(target, checker);
    }


    /** ------------------- СУФФИКСЫ ------------------- **/

    public void setTemporarySuffix(Player player, String suffix) {
        UUID playerId = player.getUniqueId();
        if (!originalSuffixes.containsKey(playerId)) {
            // Получаем текущий суффикс через PlaceholderAPI
            String original = PlaceholderAPI.setPlaceholders(player, config.getSuffixPlaceholder());
            originalSuffixes.put(playerId, original);
        }

        if (suffix != null && !suffix.isEmpty() && !suffix.startsWith(" ")) {
            suffix = " " + suffix;
        }

        executeSuffixCommand(player.getName(), suffix);
    }

    public void restoreOriginalSuffix(Player player) {
        UUID playerId = player.getUniqueId();
        String original = originalSuffixes.remove(playerId);
        if (original != null) {
            executeSuffixCommand(player.getName(), original);
        }
    }
    
    private void executeSuffixCommand(String playerName, String suffix) {
        String commandSuffix = "\"" + suffix + "\"";
        String command = config.getSuffixSetCommand()
                .replace("%player%", playerName)
                .replace("%suffix%", commandSuffix);
        
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
    }

    /** ------------------- ПЛАТФОРМА ------------------- **/
    private Location roundLocationY(Location loc) {
        return new Location(loc.getWorld(), loc.getX(), Math.floor(loc.getY()), loc.getZ(), loc.getYaw(), loc.getPitch());
    }

    private Location getSafeLocationBelow(Player player) {
        Location loc = player.getLocation().clone();
        if (!config.isPlatformEnabled()) return loc;

        int y = loc.getBlockY();
        while (y > 0) {
            Location checkLoc = new Location(loc.getWorld(), loc.getX(), y, loc.getZ());
            if (!checkLoc.getBlock().getType().isAir())
                return new Location(loc.getWorld(), loc.getX(), y + 1.0, loc.getZ(), loc.getYaw(), loc.getPitch());
            y--;
        }
        return roundLocationY(loc);
    }

    private void buildPlatform(Player player, Location centerLoc) {
        if (!config.isPlatformEnabled()) return;
        UUID playerId = player.getUniqueId();
        List<BlockState> savedStates = new ArrayList<>();
        Location base = centerLoc.clone().subtract(0, 1, 0);

        // Расширенный радиус для сохранения блоков (включая соседние блоки типа табличек, цветов и т.д.)
        int radius = 2;
        int heightRange = 2;

        // Сначала сохраняем все блоки
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 0; dy <= heightRange; dy++) {
                    Location blockLoc = base.clone().add(dx, dy, dz);
                    Block block = blockLoc.getBlock();
                    
                    // BlockState сохраняет ВСЁ: тип, данные, инвентарь контейнеров, текст табличек
                    savedStates.add(block.getState());
                }
            }
        }
        
        originalBlockStates.put(playerId, savedStates);

        // Теперь ставим платформу только в центральной области 3x3
        // Перед заменой очищаем инвентарь контейнеров чтобы не было дропа
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Location blockLoc = base.clone().add(dx, 0, dz);
                Block block = blockLoc.getBlock();
                
                // Если это контейнер — очищаем инвентарь перед заменой
                BlockState state = block.getState();
                if (state instanceof Container) {
                    Inventory inv = ((Container) state).getInventory();
                    inv.clear();
                }
                
                // setType с false не вызывает физику, но всё равно может дропнуть
                // Поэтому сначала ставим воздух, потом блок платформы
                block.setType(Material.AIR, false);
                block.setType(config.getPlatformBlockType(), false);
            }
        }
    }

    public void restorePlatform(Player player) {
        if (!config.isPlatformEnabled()) return;
        UUID playerId = player.getUniqueId();
        List<BlockState> savedStates = originalBlockStates.remove(playerId);
        if (savedStates != null) {
            // Сортируем по высоте (сначала нижние, потом верхние)
            savedStates.sort((a, b) -> Integer.compare(a.getY(), b.getY()));
            
            for (BlockState state : savedStates) {
                // Сначала ставим тип блока
                Block block = state.getBlock();
                block.setType(state.getType(), false);
                
                // Потом восстанавливаем данные (инвентарь, текст табличек и т.д.)
                // update(true, false) - force=true, applyPhysics=false
                state.update(true, false);
            }
        }
    }




    /** ------------------- ACTIONBAR ------------------- **/
    private void startCheckerActionBarTask(Player checker) {
        UUID checkerId = checker.getUniqueId();
        if (checkerActionBarTasks.containsKey(checkerId)) return;

        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                Map<UUID, Integer> map = checkerTimers.get(checkerId);
                if (map == null || map.isEmpty()) {
                    checker.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
                    this.cancel();
                    checkerActionBarTasks.remove(checkerId);
                    return;
                }

                StringBuilder sb = new StringBuilder();
                for (Map.Entry<UUID, Integer> entry : map.entrySet()) {
                    Player target = Bukkit.getPlayer(entry.getKey());
                    if (target != null) {
                        int time = entry.getValue();
                        int minutes = time / 60;
                        int seconds = time % 60;
                        sb.append(target.getName())
                                .append(" - ")
                                .append(String.format("%02d:%02d", minutes, seconds))
                                .append(" | ");
                    }
                }
                if (sb.length() >= 3) sb.setLength(sb.length() - 3);
                checker.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent("§a" + sb.toString()));
            }
        };
        task.runTaskTimer(plugin, 0L, 20L);
        checkerActionBarTasks.put(checkerId, task);
    }

    /** ------------------- ТАЙМЕР ------------------- **/
    private void createAndStartTimerTask(Player target, Player checker) {
        final String actionOnTimeoutFinal = config.getActionOnTimeout();
        final int duration = config.getCheckDurationSeconds();

        BukkitRunnable timerTask = new BukkitRunnable() {
            int timeLeft = duration;

            @Override
            public void run() {
                if (!checkingMap.containsKey(target.getUniqueId())) {
                    target.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(""));
                    this.cancel();
                    timerTasks.remove(target.getUniqueId());
                    return;
                }

                if (timeLeft <= 0) {
                    stopCheck(checker, target);

                    CommandSender executor = Bukkit.getPlayer(checker.getUniqueId());
                    if (executor == null) executor = Bukkit.getConsoleSender();

                    performAction(target, actionOnTimeoutFinal, executor);

                    this.cancel();
                    timerTasks.remove(target.getUniqueId());
                    return;
                }

                int minutes = timeLeft / 60;
                int seconds = timeLeft % 60;
                String timeStr = String.format("%02d:%02d", minutes, seconds);
                String actionbarMsg = config.getTimerActionbar().replace("%time%", timeStr);
                target.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(actionbarMsg));

                Map<UUID, Integer> map = checkerTimers.get(checker.getUniqueId());
                if (map != null) map.put(target.getUniqueId(), timeLeft);

                timeLeft--;
            }
        };
        timerTask.runTaskTimer(plugin, 0L, 20L);
        timerTasks.put(target.getUniqueId(), timerTask);
    }

    /** ------------------- ДЕЙСТВИЯ ------------------- **/
    public void performAction(Player target, String commandLine, CommandSender executor) {
        if (commandLine == null || commandLine.isEmpty()) return;

        String cmd = commandLine.replace("%user%", target.getName());
        if (cmd.startsWith("/")) cmd = cmd.substring(1);

        final String finalCmd = cmd;
        final boolean isBanCommand = finalCmd.toLowerCase().startsWith("ban");

        if (isBanCommand) {
            if (isPlayerBannedManually(target.getUniqueId())) return;
            markPlayerAsBannedManually(target.getUniqueId());
            plugin.getLogger().info("Выполнение команды: " + finalCmd + " от " + executor.getName());
        }

        Bukkit.getScheduler().runTask(plugin, () -> Bukkit.dispatchCommand(executor, finalCmd));
    }

    /** ------------------- ПАДЕНИЕ ------------------- **/
    public void pullPlayerDown(Player player, double targetY) {
        UUID playerId = player.getUniqueId();
        if (pullingDownPlayers.contains(playerId)) return;

        pullingDownPlayers.add(playerId);

        BukkitRunnable task = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    pullingDownPlayers.remove(playerId);
                    this.cancel();
                    return;
                }

                Location loc = player.getLocation();
                if (loc.getY() <= targetY) {
                    pullingDownPlayers.remove(playerId);
                    this.cancel();
                    return;
                }

                Location below = loc.clone().subtract(0, 0.2, 0);
                if (isPassable(below.getBlock().getType())) {
                    loc.setY(loc.getY() - 0.2);
                    player.teleport(loc);
                } else {
                    pullingDownPlayers.remove(playerId);
                    this.cancel();
                }
            }
        };
        task.runTaskTimer(plugin, 0L, 1L);
    }

    private boolean isPassable(Material material) {
        return material == Material.AIR
                || material == Material.WATER
                || material == Material.LAVA
                || material == Material.CAVE_AIR
                || material == Material.VOID_AIR
                || material == Material.FIRE;
    }

    /** ------------------- ГЕТТЕРЫ ------------------- **/
    public Map<UUID, UUID> getCheckingMap() { return checkingMap; }
    public Map<UUID, BukkitRunnable> getTitleTasks() { return titleTasks; }
    public Map<UUID, BukkitRunnable> getTimerTasks() { return timerTasks; }
    public Map<UUID, BukkitRunnable> getCheckerActionBarTasks() { return checkerActionBarTasks; }
    public Map<UUID, Map<UUID, Integer>> getCheckerTimers() { return checkerTimers; }
    public Set<UUID> getPullingDownPlayers() { return pullingDownPlayers; }

    /** ------------------- Ручное бан-лист ------------------- **/
    public boolean isPlayerBannedManually(UUID playerId) {
        if (manuallyBannedPlayers.contains(playerId)) return true;
        Player player = Bukkit.getPlayer(playerId);
        if (player != null) {
            return Bukkit.getBanList(org.bukkit.BanList.Type.NAME).isBanned(player.getName());
        }
        return false;
    }

    public void markPlayerAsBannedManually(UUID playerId) {
        manuallyBannedPlayers.add(playerId);
    }

    public void unmarkPlayerAsBanned(UUID playerId) {
        manuallyBannedPlayers.remove(playerId);
    }

    /** ------------------- Сообщения ------------------- **/
    public void toggleMessageForPlayer(UUID playerId) {
        if (opMessageToggleOff.contains(playerId)) opMessageToggleOff.remove(playerId);
        else opMessageToggleOff.add(playerId);
    }

    public boolean isMessageToggledOff(UUID playerId) {
        return opMessageToggleOff.contains(playerId);
    }
}
