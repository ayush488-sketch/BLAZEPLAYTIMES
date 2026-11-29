package com.ayush.blazeplaytimes;

import net.luckperms.api.LuckPerms;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

public class BlazePlaytimes extends JavaPlugin {

    private Economy economy;
    private LuckPerms luckPerms;
    private PlaytimeManager playtimeManager;
    private SettingsManager settingsManager;
    private GuiManager guiManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!setupEconomy()) {
            getLogger().severe("Vault Economy not found! Disabling BLAZEPLAYTIMES.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        setupLuckPerms();

        this.playtimeManager = new PlaytimeManager(this);
        this.settingsManager = new SettingsManager(this);
        this.guiManager = new GuiManager(this, playtimeManager, settingsManager);

        CommandHandler cmdHandler = new CommandHandler(this, playtimeManager, settingsManager, guiManager);
        registerCmd("playtime", cmdHandler);
        registerCmd("baltop", cmdHandler);
        registerCmd("stats", cmdHandler);
        registerCmd("settings", cmdHandler);

        getServer().getPluginManager().registerEvents(
                new PluginListener(this, playtimeManager, settingsManager, guiManager), this);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new BlazePlaytimesPlaceholder(this, playtimeManager).register();
            getLogger().info("Hooked into PlaceholderAPI!");
        }

        getLogger().info("BLAZEPLAYTIMES enabled successfully!");
    }

    @Override
    public void onDisable() {
        if (playtimeManager != null) {
            playtimeManager.cleanup();
        }
        if (settingsManager != null) {
            settingsManager.saveAll();
        }
        getLogger().info("BLAZEPLAYTIMES disabled cleanly.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        economy = rsp.getProvider();
        return economy != null;
    }

    private void setupLuckPerms() {
        RegisteredServiceProvider<LuckPerms> provider = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (provider != null) {
            luckPerms = provider.getProvider();
        }
    }

    private void registerCmd(String name, CommandHandler handler) {
        PluginCommand cmd = getCommand(name);
        if (cmd != null) {
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }
    }

    public String color(String msg) {
        return ChatColor.translateAlternateColorCodes('&', msg);
    }

    public String prefix() {
        return color(getConfig().getString("prefix", "&6&lBLAZE&e&lPLAYTIMES &8» &r"));
    }

    public Economy getEconomy() {
        return economy;
    }

    public LuckPerms getLuckPerms() {
        return luckPerms;
    }
          }
          
