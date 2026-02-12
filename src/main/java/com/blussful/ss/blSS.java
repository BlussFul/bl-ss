package com.blussful.ss;

import com.blussful.ss.commands.*;
import com.blussful.ss.listeners.BanCommandListener;
import com.blussful.ss.listeners.ChatIsolationListener;
import com.blussful.ss.listeners.PlayerCheckListener;
import com.blussful.ss.managers.CheckManager;
import com.blussful.ss.managers.ConfigManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Objects;

public class blSS extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig(); // Сохраняем конфигурацию по умолчанию, если она отсутствует

        // Создаем экземпляр ConfigManager и загружаем значения конфигурации
        ConfigManager configManager = new ConfigManager(this);
        configManager.reloadConfigValues(); // Обновляем значения конфигурации

        // Создаем экземпляр CheckManager
        CheckManager checkManager = new CheckManager(this, configManager);

        // Регистрируем команды и их обработчики
        Objects.requireNonNull(getCommand("ss")).setExecutor(new SSCommand(checkManager, configManager));
        Objects.requireNonNull(getCommand("ss")).setTabCompleter(new SSCommand(checkManager, configManager));

        Objects.requireNonNull(getCommand("ssstop")).setExecutor(new SSStopCommand(checkManager, configManager));
        Objects.requireNonNull(getCommand("ssstop")).setTabCompleter(new SSStopCommand(checkManager, configManager));

        Objects.requireNonNull(getCommand("ssresume")).setExecutor(new SSResumeCommand(checkManager, configManager));
        Objects.requireNonNull(getCommand("ssresume")).setTabCompleter(new SSResumeCommand(checkManager, configManager));

        Objects.requireNonNull(getCommand("sspos")).setExecutor(new SSPosCommand(this, configManager));

        Objects.requireNonNull(getCommand("ssmsg")).setExecutor(new SSMsgToggleCommand(checkManager, configManager));

        Objects.requireNonNull(getCommand("ssreload")).setExecutor(new SSReloadCommand(this, configManager));

        // Регистрируем слушатели событий
        getServer().getPluginManager().registerEvents(new PlayerCheckListener(checkManager, configManager), this);
        getServer().getPluginManager().registerEvents(new BanCommandListener(checkManager, configManager), this);
        getServer().getPluginManager().registerEvents(new ChatIsolationListener(checkManager), this);

    }



}
