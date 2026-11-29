package com.ayush.blazeplaytimes;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class PlaytimeManager {

    public static class RewardLevel {
        public final int level;
        public final double hoursRequired;
        public final double money;
        public final int xpLevels;
        public final int shards;

        public RewardLevel(int level, double hoursRequired, double money, int xpLevels, int shards) {
            this.level = level;
            this.hoursRequired = hoursRequired;
            this.money = money;
            this.xpLevels = xpLevels;
            this.shards = shards;
        }
    }

    public static class TopEntry {
        public final UUID uuid;
        public final String name;
        public final long seconds;

        public TopEntry(UUID uuid, String name, long seconds) {
            this.uuid = uuid;
            this.name = name;
            this.seconds = seconds;
        }
    }

    private final BlazePlaytimes plugin;
    private File dataFile;
    private FileConfiguration dataConfig;

    private final Map<UUID, Long> playtimeSeconds = new HashMap<>();
    private final Map<UUID, String> knownNames = new HashMap<>();
    private final Map<UUID, Set<Integer>> claimedLevels = new HashMap<>();
    private final Map<Integer, RewardLevel> rewardLevels = new LinkedHashMap<>();
    private BukkitTask trackerTask;

    public PlaytimeManager(BlazePlaytimes plugin) {
        this.plugin = plugin;
        loadData();
        buildRewardLevels();
        startTracker();
    }

    public void loadData() {
        dataFile = new File(plugin.getDataFolder(), "playtime-data.yml");
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Could not create playtime-data.yml: " + e.getMessage());
            }
        }
        dataConfig = YamlConfiguration.loadConfiguration(dataFile);
        playtimeSeconds.clear();
        knownNames.clear();
        claimedLevels.clear();

        ConfigurationSection sec = dataConfig.getConfigurationSection("players");
        if (sec != null) {
            for (String uuidStr : sec.getKeys(false)) {
                try {
                    UUID uuid = UUID.fromString(uuidStr);
                    String base = "players." + uuidStr + ".";
                    long secs = dataConfig.getLong(base + "seconds", 0L);
                    String name = dataConfig.getString(base + "name", "Unknown");
                    List<Integer> claimed = dataConfig.getIntegerList(base + "claimed");

                    playtimeSeconds.put(uuid, secs);
                    knownNames.put(uuid, name);
                    claimedLevels.put(uuid, new HashSet<>(claimed));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public void buildRewardLevels() {
        rewardLevels.clear();
        FileConfiguration cfg = plugin.getConfig();
        ConfigurationSection sec = cfg.getConfigurationSection("levels");
        if (sec == null) return;

        List<Integer> keys = new ArrayList<>();
        for (String k : sec.getKeys(false)) {
            try {
                keys.add(Integer.parseInt(k));
            } catch (NumberFormatException ignored) {
            }
        }
        Collections.sort(keys);

        for (int lvl : keys) {
            String base = "levels." + lvl + ".";
            double hours = cfg.getDouble(base + "hours", lvl);
            double money = cfg.getDouble(base + "money", 1000.0);
            int xp = cfg.getInt(base + "xp-levels", 5);
            int shards = cfg.getInt(base + "shards", 0);
            rewardLevels.put(lvl, new RewardLevel(lvl, hours, money, xp, shards));
        }
    }

    private void startTracker() {
        trackerTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                UUID uuid = p.getUniqueId();
                playtimeSeconds.put(uuid, playtimeSeconds.getOrDefault(uuid, 0L) + 1L);
                knownNames.put(uuid, p.getName());
            }
        }, 20L, 20L);

        Bukkit.getScheduler().runTaskTimer(plugin, this::saveAll, 2400L, 2400L);
    }

    public void cleanup() {
        if (trackerTask != null) {
            trackerTask.cancel();
        }
        saveAll();
    }

    public void saveAll() {
        if (dataConfig == null) return;
        for (Map.Entry<UUID, Long> entry : playtimeSeconds.entrySet()) {
            UUID uuid = entry.getKey();
            String base = "players." + uuid + ".";
            dataConfig.set(base + "seconds", entry.getValue());
            dataConfig.set(base + "name", knownNames.getOrDefault(uuid, "Unknown"));
            Set<Integer> claimed = claimedLevels.getOrDefault(uuid, Collections.emptySet());
            dataConfig.set(base + "claimed", new ArrayList<>(claimed));
        }
        try {
            dataConfig.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Failed to save playtime-data.yml: " + e.getMessage());
        }
    }

    public void ensurePlayer(Player p) {
        playtimeSeconds.putIfAbsent(p.getUniqueId(), 0L);
        knownNames.put(p.getUniqueId(), p.getName());
    }

    public long getSeconds(UUID uuid) {
        return playtimeSeconds.getOrDefault(uuid, 0L);
    }

    public double getHours(UUID uuid) {
        return getSeconds(uuid) / 3600.0;
    }

    public UUID findUuidByName(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online.getUniqueId();
        for (Map.Entry<UUID, String> entry : knownNames.entrySet()) {
            if (entry.getValue().equalsIgnoreCase(name)) {
                return entry.getKey();
            }
        }
        OfflinePlayer off = Bukkit.getOfflinePlayer(name);
        if (off.hasPlayedBefore()) return off.getUniqueId();
        return null;
    }

    public String getName(UUID uuid) {
        if (knownNames.containsKey(uuid)) return knownNames.get(uuid);
        OfflinePlayer off = Bukkit.getOfflinePlayer(uuid);
        return off.getName() != null ? off.getName() : "Unknown";
    }

    public List<TopEntry> getTopPlayers(int limit) {
        List<TopEntry> list = new ArrayList<>();
        for (Map.Entry<UUID, Long> entry : playtimeSeconds.entrySet()) {
            list.add(new TopEntry(entry.getKey(), getName(entry.getKey()), entry.getValue()));
        }
        list.sort((a, b) -> Long.compare(b.seconds, a.seconds));
        if (list.size() > limit) {
            return list.subList(0, limit);
        }
        return list;
    }

    public int getHighestClaimedLevel(UUID uuid) {
        Set<Integer> set = claimedLevels.get(uuid);
        if (set == null || set.isEmpty()) return 0;
        return Collections.max(set);
    }

    public boolean isClaimed(UUID uuid, int level) {
        return claimedLevels.getOrDefault(uuid, Collections.emptySet()).contains(level);
    }

    public void claimReward(Player player, int level) {
        RewardLevel rl = rewardLevels.get(level);
        if (rl == null) return;

        UUID uuid = player.getUniqueId();
        if (isClaimed(uuid, level)) {
            player.sendMessage(plugin.prefix() + plugin.color("&cYou can't claim this again!"));
            return;
        }

        if (getHours(uuid) < rl.hoursRequired) {
            player.sendMessage(plugin.prefix() + plugin.color(
                    "&cYou need &e" + formatHours(rl.hoursRequired) + " &cplaytime to claim Level " + level + "!"));
            return;
        }

        claimedLevels.computeIfAbsent(uuid, k -> new HashSet<>()).add(level);

        if (rl.money > 0 && plugin.getEconomy() != null) {
            plugin.getEconomy().depositPlayer(player, rl.money);
        }
        if (rl.xpLevels > 0) {
            player.giveExpLevels(rl.xpLevels);
        }
        if (rl.shards > 0) {
            String cmd = plugin.getConfig().getString("shards-give-command", "shards give %player% %amount%")
                    .replace("%player%", player.getName())
                    .replace("%amount%", String.valueOf(rl.shards));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        }

        saveAll();
        player.sendMessage(plugin.prefix() + plugin.color(
                "&aClaimed &6Level " + level + " &areward! (&e$" + formatMoney(rl.money) +
                        "&a, &b+" + rl.xpLevels + " XP Levels" +
                        (rl.shards > 0 ? "&a, &d+" + rl.shards + " Shards" : "") + "&a)"));
    }

    public Map<Integer, RewardLevel> getRewardLevels() {
        return rewardLevels;
    }

    public String formatDuration(long totalSeconds) {
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long secs = totalSeconds % 60;
        if (days > 0) return days + "d " + hours + "h " + minutes + "m";
        if (hours > 0) return hours + "h " + minutes + "m " + secs + "s";
        return minutes + "m " + secs + "s";
    }

    public String formatHours(double hours) {
        if (hours == (long) hours) return (long) hours + "h";
        return String.format(Locale.US, "%.1fh", hours);
    }

    public String formatMoney(double amount) {
        if (amount >= 1_000_000_000) return String.format(Locale.US, "%.2fB", amount / 1_000_000_000.0);
        if (amount >= 1_000_000) return String.format(Locale.US, "%.2fM", amount / 1_000_000.0);
        if (amount >= 1_000) return String.format(Locale.US, "%.1fK", amount / 1_000.0);
        return String.format(Locale.US, "%.0f", amount);
    }
      }
                  
