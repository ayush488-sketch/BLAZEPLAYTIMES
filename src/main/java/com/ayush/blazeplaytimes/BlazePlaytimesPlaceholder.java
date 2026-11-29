package com.ayush.blazeplaytimes;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class BlazePlaytimesPlaceholder extends PlaceholderExpansion {

    private final BlazePlaytimes plugin;
    private final PlaytimeManager playtimeManager;

    public BlazePlaytimesPlaceholder(BlazePlaytimes plugin, PlaytimeManager playtimeManager) {
        this.plugin = plugin;
        this.playtimeManager = playtimeManager;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "blazeplaytimes";
    }

    @Override
    public @NotNull String getAuthor() {
        return "ayush488";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) return "";
        String key = params.toLowerCase();

        if (key.equals("time")) {
            return playtimeManager.formatDuration(playtimeManager.getSeconds(player.getUniqueId()));
        }
        if (key.equals("hours")) {
            return playtimeManager.formatHours(playtimeManager.getHours(player.getUniqueId()));
        }
        if (key.equals("seconds")) {
            return String.valueOf(playtimeManager.getSeconds(player.getUniqueId()));
        }
        if (key.equals("level")) {
            return String.valueOf(playtimeManager.getHighestClaimedLevel(player.getUniqueId()));
        }

        if (key.startsWith("top_")) {
            String[] parts = key.split("_");
            if (parts.length == 3) {
                try {
                    int rank = Integer.parseInt(parts[1]);
                    List<PlaytimeManager.TopEntry> top = playtimeManager.getTopPlayers(10);
                    if (rank >= 1 && rank <= top.size()) {
                        PlaytimeManager.TopEntry entry = top.get(rank - 1);
                        if (parts[2].equals("name")) return entry.name;
                        if (parts[2].equals("time")) return playtimeManager.formatDuration(entry.seconds);
                    }
                    return "None";
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return null;
    }
        }
                            
