package com.ayush.blazeplaytimes;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SettingsManager {

    public enum TpMode {
        ON, TPAUTO, OFF
    }

    public static class PlayerSettings {
        public TpMode tpMode = TpMode.ON;
        public boolean nightVision = false;
        public boolean scoreboard = true;
        public boolean msgEnabled = true;
        public boolean autoPickup = false;
    }

    private final BlazePlaytimes plugin;
    private File file;
    private FileConfiguration config;
    private final Map<UUID, PlayerSettings> cache = new HashMap<>();

    public SettingsManager(BlazePlaytimes plugin) {
        this.plugin = plugin;
        loadAll();
    }

    public void loadAll() {
        file = new File(plugin.getDataFolder(), "settings.yml");
        if (!file.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create settings.yml: " + e.getMessage());
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
    }

    public PlayerSettings get(UUID uuid) {
        return cache.computeIfAbsent(uuid, id -> {
            PlayerSettings ps = new PlayerSettings();
            String base = "players." + id + ".";
            if (config.contains("players." + id)) {
                try {
                    ps.tpMode = TpMode.valueOf(config.getString(base + "tp-mode", "ON"));
                } catch (IllegalArgumentException e) {
                    ps.tpMode = TpMode.ON;
                }
                ps.nightVision = config.getBoolean(base + "night-vision", false);
                ps.scoreboard = config.getBoolean(base + "scoreboard", true);
                ps.msgEnabled = config.getBoolean(base + "msg", true);
                ps.autoPickup = config.getBoolean(base + "auto-pickup", false);
            }
            return ps;
        });
    }

    public void savePlayer(UUID uuid) {
        PlayerSettings ps = get(uuid);
        String base = "players." + uuid + ".";
        config.set(base + "tp-mode", ps.tpMode.name());
        config.set(base + "night-vision", ps.nightVision);
        config.set(base + "scoreboard", ps.scoreboard);
        config.set(base + "msg", ps.msgEnabled);
        config.set(base + "auto-pickup", ps.autoPickup);
        saveAll();
    }

    public void saveAll() {
        if (config == null) return;
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save settings.yml: " + e.getMessage());
        }
    }

    public void cycleTpMode(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        if (ps.tpMode == TpMode.ON) {
            ps.tpMode = TpMode.TPAUTO;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tptoggle " + player.getName() + " on");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tpauto " + player.getName() + " on");
            player.sendMessage(plugin.prefix() + plugin.color("&aTeleport Requests set to &b&lTPAUTO &7(Auto-accepts incoming TPAs!)"));
        } else if (ps.tpMode == TpMode.TPAUTO) {
            ps.tpMode = TpMode.OFF;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tpauto " + player.getName() + " off");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tptoggle " + player.getName() + " off");
            player.sendMessage(plugin.prefix() + plugin.color("&aTeleport Requests set to &c&lOFF &7(Nobody can send you TPAs!)"));
        } else {
            ps.tpMode = TpMode.ON;
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tpauto " + player.getName() + " off");
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "tptoggle " + player.getName() + " on");
            player.sendMessage(plugin.prefix() + plugin.color("&aTeleport Requests set to &a&lON &7(Manual accept mode!)"));
        }
        savePlayer(player.getUniqueId());
    }

    public void toggleNightVision(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        ps.nightVision = !ps.nightVision;
        applyNightVision(player);
        player.sendMessage(plugin.prefix() + plugin.color(
                "&eNight Vision: " + (ps.nightVision ? "&a&lON" : "&c&lOFF")));
        savePlayer(player.getUniqueId());
    }

    public void applyNightVision(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        if (ps.nightVision) {
            player.addPotionEffect(new PotionEffect(
                    PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0, false, false, false));
        } else {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    public void toggleScoreboard(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        ps.scoreboard = !ps.scoreboard;
        String cmdTemplate = ps.scoreboard
                ? plugin.getConfig().getString("settings.tab-enable-command", "tab scoreboard show %player%")
                : plugin.getConfig().getString("settings.tab-disable-command", "tab scoreboard hide %player%");
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmdTemplate.replace("%player%", player.getName()));
        player.sendMessage(plugin.prefix() + plugin.color(
                "&eScoreboard: " + (ps.scoreboard ? "&a&lON" : "&c&lOFF")));
        savePlayer(player.getUniqueId());
    }

    public void toggleMsg(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        ps.msgEnabled = !ps.msgEnabled;
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                "msgtoggle " + player.getName() + (ps.msgEnabled ? " on" : " off"));
        player.sendMessage(plugin.prefix() + plugin.color(
                "&ePrivate Messages (/msg): " + (ps.msgEnabled ? "&a&lON" : "&c&lOFF")));
        savePlayer(player.getUniqueId());
    }

    public void toggleAutoPickup(Player player) {
        PlayerSettings ps = get(player.getUniqueId());
        ps.autoPickup = !ps.autoPickup;
        player.sendMessage(plugin.prefix() + plugin.color(
                "&eAuto-Pickup Drops: " + (ps.autoPickup ? "&a&lON" : "&c&lOFF")));
        savePlayer(player.getUniqueId());
    }
          }
              
