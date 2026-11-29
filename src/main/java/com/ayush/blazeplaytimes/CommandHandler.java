package com.ayush.blazeplaytimes;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;

public class CommandHandler implements CommandExecutor, TabCompleter {

    private final BlazePlaytimes plugin;
    private final PlaytimeManager playtimeManager;
    private final SettingsManager settingsManager;
    private final GuiManager guiManager;

    public CommandHandler(BlazePlaytimes plugin, PlaytimeManager playtimeManager,
                          SettingsManager settingsManager, GuiManager guiManager) {
        this.plugin = plugin;
        this.playtimeManager = playtimeManager;
        this.settingsManager = settingsManager;
        this.guiManager = guiManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmd = command.getName().toLowerCase();

        if (cmd.equals("baltop")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can open GUIs!");
                return true;
            }
            guiManager.openBaltop(player);
            return true;
        }

        if (cmd.equals("settings")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can open GUIs!");
                return true;
            }
            guiManager.openSettings(player);
            return true;
        }

        if (cmd.equals("stats")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Only players can open GUIs!");
                return true;
            }
            if (args.length == 0) {
                guiManager.openStats(player, player);
            } else {
                UUID targetId = playtimeManager.findUuidByName(args[0]);
                if (targetId == null) {
                    player.sendMessage(plugin.prefix() + plugin.color("&cPlayer not found!"));
                    return true;
                }
                guiManager.openStats(player, Bukkit.getOfflinePlayer(targetId));
            }
            return true;
        }

        if (cmd.equals("playtime")) {
            if (args.length == 0) {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Usage: /playtime <player|top|stop>");
                    return true;
                }
                String formatted = playtimeManager.formatDuration(playtimeManager.getSeconds(player.getUniqueId()));
                player.sendMessage(plugin.prefix() + plugin.color("&7Your Playtime: &e&l" + formatted));
                return true;
            }

            String sub = args[0].toLowerCase();

            if (sub.equals("top") || sub.equals("stop")) {
                List<PlaytimeManager.TopEntry> top = playtimeManager.getTopPlayers(10);
                sender.sendMessage(plugin.color("&8&m----------------------------------"));
                sender.sendMessage(plugin.color(" &6&lTOP 10 PLAYTIME LEADERBOARD"));
                sender.sendMessage(plugin.color("&8&m----------------------------------"));
                if (top.isEmpty()) {
                    sender.sendMessage(plugin.color(" &7No playtime data recorded yet."));
                } else {
                    for (int i = 0; i < top.size(); i++) {
                        PlaytimeManager.TopEntry e = top.get(i);
                        sender.sendMessage(plugin.color(" &6#" + (i + 1) + " &e" + e.name + " &8- &b" +
                                playtimeManager.formatDuration(e.seconds)));
                    }
                }
                sender.sendMessage(plugin.color("&8&m----------------------------------"));
                return true;
            }

            if (sub.equals("rewards") || sub.equals("reward")) {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("Only players can open the rewards GUI!");
                    return true;
                }
                guiManager.openRewards(player, 1);
                return true;
            }

            if (sub.equals("reload") && sender.hasPermission("blazeplaytimes.admin")) {
                plugin.reloadConfig();
                playtimeManager.buildRewardLevels();
                sender.sendMessage(plugin.prefix() + plugin.color("&aConfig and reward levels reloaded!"));
                return true;
            }

            UUID targetId = playtimeManager.findUuidByName(args[0]);
            if (targetId == null) {
                sender.sendMessage(plugin.prefix() + plugin.color("&cPlayer not found!"));
                return true;
            }
            OfflinePlayer off = Bukkit.getOfflinePlayer(targetId);
            String name = off.getName() != null ? off.getName() : args[0];
            sender.sendMessage(plugin.prefix() + plugin.color("&e" + name + "'s &7Playtime: &b&l" +
                    playtimeManager.formatDuration(playtimeManager.getSeconds(targetId))));
            return true;
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String cmd = command.getName().toLowerCase();
        if (args.length == 1) {
            List<String> list = new ArrayList<>();
            if (cmd.equals("playtime")) {
                list.addAll(Arrays.asList("top", "stop", "rewards"));
                if (sender.hasPermission("blazeplaytimes.admin")) list.add("reload");
            }
            if (cmd.equals("playtime") || cmd.equals("stats")) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    list.add(p.getName());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
                }
          
