package com.blussful.ss.managers;

import net.md_5.bungee.api.ChatColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;

import com.blussful.ss.blSS;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ConfigManager {

    private final blSS plugin;

    // Основные настройки
    private int checkDurationSeconds;
    private List<String> allowedCommands;
    
    // Платформа
    private boolean platformEnabled;
    private Material platformBlockType;
    
    // Локация
    private Location checkLocation;
    
    // Действия
    private String actionOnTimeout;
    private String actionOnQuit;
    
    // Суффиксы
    private String suffixPlaceholder;
    private String suffixDuringCheck;
    private String suffixSetCommand;
    
    // Сообщения
    private String titleMain;
    private String titleSub;
    private String checkStartChecker;
    private String checkStartTarget;
    private String checkStopChecker;
    private String checkStopTarget;
    private String timerPausedChecker;
    private String timerPausedTarget;
    private String timerResumedChecker;
    private String timerResumedTarget;
    private String timerActionbar;
    private String noPermissionMessage;
    private String playerNotFoundMessage;
    private String cannotCheckPlayerMessage;
    private String cannotCheckSelfMessage;
    private String playerNotCheckedMessage;
    private String playerAlreadyBannedMessage;
    private String onlyPlayersMessage;
    private String cannotInteractMessage;
    private String cannotCommandMessage;
    private String cannotBreakMessage;
    private String cannotPlaceMessage;
    private String cannotVehicleMessage;
    private String worldNotFoundMessage;
    private String posInAirMessage;
    private String posSetMessage;
    private String messagesDisabledMessage;
    private String messagesEnabledMessage;
    private String configReloadedMessage;
    private String ssstopUsageMessage;
    private String ssresumeUsageMessage;
    private String chatFormat;
    private String chatCopyHover;
    private List<String> helpMessages;

    public ConfigManager(blSS plugin) {
        this.plugin = plugin;
    }

    public void reloadConfigValues() {
        plugin.reloadConfig();

        // Основные настройки
        checkDurationSeconds = plugin.getConfig().getInt("check_duration_seconds", 180);
        allowedCommands = plugin.getConfig().getStringList("allowed_commands");
        if (allowedCommands.isEmpty()) {
            allowedCommands = plugin.getConfig().getStringList("command"); // fallback для старого конфига
            if (allowedCommands.isEmpty()) allowedCommands = Collections.singletonList("/msg");
        }

        // Платформа
        platformEnabled = plugin.getConfig().getBoolean("platform_enabled", true);
        String blockName = plugin.getConfig().getString("platform_block", "STONE");
        try {
            platformBlockType = Material.valueOf(blockName.toUpperCase());
        } catch (IllegalArgumentException e) {
            plugin.getLogger().warning("Invalid platform block type: " + blockName + ", using STONE");
            platformBlockType = Material.STONE;
        }

        // Действия
        actionOnTimeout = plugin.getConfig().getString("actions.on_timeout", "").trim();
        actionOnQuit = plugin.getConfig().getString("actions.on_quit", "").trim();

        // Суффиксы
        suffixPlaceholder = plugin.getConfig().getString("suffix.placeholder", 
                plugin.getConfig().getString("suffixplugin.plugin", "%luckperms_suffix%")); // fallback
        suffixDuringCheck = translate(plugin.getConfig().getString("suffix.during_check", 
                plugin.getConfig().getString("suffixplugin.suffix", "&cНа Проверке"))); // fallback
        suffixSetCommand = plugin.getConfig().getString("suffix.set_command", 
                "lp user %player% meta setsuffix 1000 %suffix%");

        // Сообщения
        titleMain = translate(plugin.getConfig().getString("messages.title_main", "&cВЫ НА ПРОВЕРКЕ"));
        titleSub = translate(plugin.getConfig().getString("messages.title_sub", "&eБудьте терпеливы и внимательны"));
        
        checkStartChecker = translate(plugin.getConfig().getString("messages.check_start_checker", 
                plugin.getConfig().getString("messages.toggle_on_checker", "&aВы поставили %target% на проверку")));
        checkStartTarget = translate(plugin.getConfig().getString("messages.check_start_target", 
                plugin.getConfig().getString("messages.toggle_on_target", "&cВы поставлены на проверку игроком %checker%")));
        checkStopChecker = translate(plugin.getConfig().getString("messages.check_stop_checker", 
                plugin.getConfig().getString("messages.toggle_off_checker", "&aВы сняли проверку с %target%")));
        checkStopTarget = translate(plugin.getConfig().getString("messages.check_stop_target", 
                plugin.getConfig().getString("messages.toggle_off_target", "&aПроверка с вас снята игроком %checker%")));
        
        timerPausedChecker = translate(plugin.getConfig().getString("messages.timer_paused_checker", "&eТаймер проверки для %target% приостановлен."));
        timerPausedTarget = translate(plugin.getConfig().getString("messages.timer_paused_target", "&eВаш таймер проверки был приостановлен игроком %checker%."));
        timerResumedChecker = translate(plugin.getConfig().getString("messages.timer_resumed_checker", "&aТаймер проверки для %target% возобновлён."));
        timerResumedTarget = translate(plugin.getConfig().getString("messages.timer_resumed_target", "&aВаш таймер проверки был возобновлён игроком %checker%."));
        timerActionbar = translate(plugin.getConfig().getString("messages.timer_actionbar", "&cВремя на проверку: &e%time%"));
        
        noPermissionMessage = translate(plugin.getConfig().getString("messages.no_permission", "&cУ вас нет прав для использования этой команды"));
        playerNotFoundMessage = translate(plugin.getConfig().getString("messages.player_not_found", "&cИгрок не найден"));
        cannotCheckPlayerMessage = translate(plugin.getConfig().getString("messages.cannot_check_player", "&cВы не можете поставить на проверку этого игрока."));
        cannotCheckSelfMessage = translate(plugin.getConfig().getString("messages.cannot_check_self", "&cВы не можете поставить проверку на самого себя."));
        playerNotCheckedMessage = translate(plugin.getConfig().getString("messages.player_not_checked", "&cЭтот игрок не на проверке."));
        playerAlreadyBannedMessage = translate(plugin.getConfig().getString("messages.player_already_banned", "&cЭтот игрок уже забанен."));
        onlyPlayersMessage = translate(plugin.getConfig().getString("messages.only_players", "&c[bl-ss] Только игроки могут использовать эту команду"));
        
        cannotInteractMessage = translate(plugin.getConfig().getString("messages.cannot_interact", "&cВы не можете взаимодействовать с блоками во время проверки."));
        cannotCommandMessage = translate(plugin.getConfig().getString("messages.cannot_command", "&cВы не можете использовать эту команду во время проверки"));
        cannotBreakMessage = translate(plugin.getConfig().getString("messages.cannot_break", "&cВы не можете ломать блоки во время проверки."));
        cannotPlaceMessage = translate(plugin.getConfig().getString("messages.cannot_place", "&cВы не можете ставить блоки во время проверки."));
        cannotVehicleMessage = translate(plugin.getConfig().getString("messages.cannot_vehicle", "&cВы не можете садиться на транспорт во время проверки."));
        
        worldNotFoundMessage = translate(plugin.getConfig().getString("messages.world_not_found", "&cОшибка: мир не найден."));
        posInAirMessage = translate(plugin.getConfig().getString("messages.pos_in_air", "&cНельзя ставить позицию проверки в воздухе!"));
        posSetMessage = translate(plugin.getConfig().getString("messages.pos_set", "&aПозиция для проверки успешно установлена!"));
        
        messagesDisabledMessage = translate(plugin.getConfig().getString("messages.messages_disabled", "&cСообщения о проверках отключены."));
        messagesEnabledMessage = translate(plugin.getConfig().getString("messages.messages_enabled", "&aСообщения о проверках включены."));
        
        configReloadedMessage = translate(plugin.getConfig().getString("messages.config_reloaded", "&aКонфигурация плагина успешно перезагружена."));
        ssstopUsageMessage = translate(plugin.getConfig().getString("messages.ssstop_usage", "&cИспользование: /ssstop <игрок>"));
        ssresumeUsageMessage = translate(plugin.getConfig().getString("messages.ssresume_usage", "&cИспользование: /ssresume <игрок>"));
        
        chatFormat = translate(plugin.getConfig().getString("messages.chat_format", "&7[ss - %player%] : "));
        chatCopyHover = plugin.getConfig().getString("messages.chat_copy_hover", "Нажмите, чтобы скопировать");
        
        // Help messages
        List<String> defaultHelp = new ArrayList<>();
        defaultHelp.add("");
        defaultHelp.add("&2               bl-ss             ");
        defaultHelp.add("");
        defaultHelp.add("&7  /ss &8<player> &8[-a]&f - start/stop check");
        defaultHelp.add("&7  /ssstop &8<player>&f - pause timer");
        defaultHelp.add("&7  /sspos&f - set check location");
        defaultHelp.add("&7  /ssmsg&f - toggle messages");
        defaultHelp.add("&7  /ssreload&f - reload config");
        defaultHelp.add("");
        
        List<String> rawHelp = plugin.getConfig().getStringList("messages.help");
        if (rawHelp.isEmpty()) {
            helpMessages = defaultHelp;
        } else {
            helpMessages = new ArrayList<>();
            for (String line : rawHelp) {
                helpMessages.add(translate(line));
            }
        }
        // Захардкоженная строка авторства - всегда добавляется в конец
        helpMessages.add(translate("&7  ᴘʟᴜɢɪɴ ᴄʀᴇᴀᴛᴇᴅ ʙʏ&c ʙʟᴜssꜰᴜʟ"));
        helpMessages.add("");

        loadCheckLocation();
    }

    private void loadCheckLocation() {
        String worldName = plugin.getConfig().getString("checkLocation.world");
        if (worldName != null && Bukkit.getWorld(worldName) != null) {
            double x = plugin.getConfig().getDouble("checkLocation.x");
            double y = plugin.getConfig().getDouble("checkLocation.y");
            double z = plugin.getConfig().getDouble("checkLocation.z");
            float yaw = (float) plugin.getConfig().getDouble("checkLocation.yaw");
            float pitch = (float) plugin.getConfig().getDouble("checkLocation.pitch");
            checkLocation = new Location(Bukkit.getWorld(worldName), x, y, z, yaw, pitch);
        } else {
            if (worldName != null) {
                plugin.getLogger().warning("World " + worldName + " not found, check location not loaded.");
            }
            checkLocation = null;
        }
    }

    private String translate(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    // === Геттеры основных настроек ===
    public int getCheckDurationSeconds() { return checkDurationSeconds; }
    public List<String> getAllowedCommands() { return allowedCommands; }
    
    // === Геттеры платформы ===
    public boolean isPlatformEnabled() { return platformEnabled; }
    public Material getPlatformBlockType() { return platformBlockType; }
    
    // === Геттеры локации ===
    public Location getCheckLocation() { return checkLocation; }
    
    // === Геттеры действий ===
    public String getActionOnTimeout() { return actionOnTimeout; }
    public String getActionOnQuit() { return actionOnQuit; }
    
    // === Геттеры суффиксов ===
    public String getSuffixPlaceholder() { return suffixPlaceholder; }
    public String getSuffixDuringCheck() { return suffixDuringCheck; }
    public String getSuffixSetCommand() { return suffixSetCommand; }
    
    // === Геттеры сообщений ===
    public String getTitleMain() { return titleMain; }
    public String getTitleSub() { return titleSub; }
    public String getCheckStartChecker() { return checkStartChecker; }
    public String getCheckStartTarget() { return checkStartTarget; }
    public String getCheckStopChecker() { return checkStopChecker; }
    public String getCheckStopTarget() { return checkStopTarget; }
    public String getTimerPausedChecker() { return timerPausedChecker; }
    public String getTimerPausedTarget() { return timerPausedTarget; }
    public String getTimerResumedChecker() { return timerResumedChecker; }
    public String getTimerResumedTarget() { return timerResumedTarget; }
    public String getTimerActionbar() { return timerActionbar; }
    public String getNoPermissionMessage() { return noPermissionMessage; }
    public String getPlayerNotFoundMessage() { return playerNotFoundMessage; }
    public String getCannotCheckPlayerMessage() { return cannotCheckPlayerMessage; }
    public String getCannotCheckSelfMessage() { return cannotCheckSelfMessage; }
    public String getPlayerNotCheckedMessage() { return playerNotCheckedMessage; }
    public String getPlayerAlreadyBannedMessage() { return playerAlreadyBannedMessage; }
    public String getOnlyPlayersMessage() { return onlyPlayersMessage; }
    public String getCannotInteractMessage() { return cannotInteractMessage; }
    public String getCannotCommandMessage() { return cannotCommandMessage; }
    public String getCannotBreakMessage() { return cannotBreakMessage; }
    public String getCannotPlaceMessage() { return cannotPlaceMessage; }
    public String getCannotVehicleMessage() { return cannotVehicleMessage; }
    public String getWorldNotFoundMessage() { return worldNotFoundMessage; }
    public String getPosInAirMessage() { return posInAirMessage; }
    public String getPosSetMessage() { return posSetMessage; }
    public String getMessagesDisabledMessage() { return messagesDisabledMessage; }
    public String getMessagesEnabledMessage() { return messagesEnabledMessage; }
    public String getConfigReloadedMessage() { return configReloadedMessage; }
    public String getSsstopUsageMessage() { return ssstopUsageMessage; }
    public String getSsresumeUsageMessage() { return ssresumeUsageMessage; }
    public String getChatFormat() { return chatFormat; }
    public String getChatCopyHover() { return chatCopyHover; }
    public List<String> getHelpMessages() { return helpMessages; }
    
    // === Старые геттеры для совместимости ===
    @Deprecated
    public String getToggleOnMessageChecker() { return checkStartChecker; }
    @Deprecated
    public String getToggleOnMessageTarget() { return checkStartTarget; }
    @Deprecated
    public String getToggleOffMessageChecker() { return checkStopChecker; }
    @Deprecated
    public String getToggleOffMessageTarget() { return checkStopTarget; }
}
