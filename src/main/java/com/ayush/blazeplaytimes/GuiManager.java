package com.ayush.blazeplaytimes;

import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;

public class GuiManager {

    public enum GuiType {
        BALTOP, STATS, SETTINGS, REWARDS
    }

    public static class BlazeGuiHolder implements InventoryHolder {
        public final GuiType type;
        public final int page;

        public BlazeGuiHolder(GuiType type, int page) {
            this.type = type;
            this.page = page;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private final BlazePlaytimes plugin;
    private final PlaytimeManager playtimeManager;
    private final SettingsManager settingsManager;

    public GuiManager(BlazePlaytimes plugin, PlaytimeManager playtimeManager, SettingsManager settingsManager) {
        this.plugin = plugin;
        this.playtimeManager = playtimeManager;
        this.settingsManager = settingsManager;
    }

    public void openBaltop(Player viewer) {
        String title = plugin.color(plugin.getConfig().getString("gui.baltop-title", "&8&lTOP 10 RICHEST PLAYERS"));
        Inventory inv = Bukkit.createInventory(new BlazeGuiHolder(GuiType.BALTOP, 1), 36, title);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE);

                                Map<String, Double> balMap = new HashMap<>();
        Map<String, OfflinePlayer> playerMap = new HashMap<>();
        for (OfflinePlayer off : Bukkit.getOfflinePlayers()) {
            if (off.getName() != null && plugin.getEconomy() != null && plugin.getEconomy().hasAccount(off)) {
                balMap.put(off.getName(), plugin.getEconomy().getBalance(off));
                playerMap.put(off.getName(), off);
            }
        }
        String[] topNames = balMap.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(10)
                .map(Map.Entry::getKey)
                .toArray(String[]::new);

        int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};
        for (int i = 0; i < topNames.length; i++) {
            OfflinePlayer target = playerMap.get(topNames[i]);
            double bal = balMap.get(topNames[i]);
            
            

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            if (meta != null) {
                meta.setOwningPlayer(target);
                meta.setDisplayName(plugin.color("&6&l#" + (i + 1) + " &e" + target.getName()));
                meta.setLore(Arrays.asList(
                        plugin.color("&8&m------------------"),
                        plugin.color("&7Rank: &b" + getLuckPermsRank(target.getUniqueId())),
                        plugin.color("&7Balance: &a$" + playtimeManager.formatMoney(bal)),
                        plugin.color("&8&m------------------")
                ));
                head.setItemMeta(meta);
            }
            inv.setItem(slots[i], head);
        }

        inv.setItem(31, makeItem(Material.BARRIER, "&c&lClose", List.of("&7Click to close")));
        viewer.openInventory(inv);
    }

    public void openStats(Player viewer, OfflinePlayer target) {
        String title = plugin.color(plugin.getConfig().getString("gui.stats-title", "&8&lSTATS: &6%player%")
                .replace("%player%", target.getName() != null ? target.getName() : "Player"));
        Inventory inv = Bukkit.createInventory(new BlazeGuiHolder(GuiType.STATS, 1), 36, title);
        fillBorder(inv, Material.GRAY_STAINED_GLASS_PANE);

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta sm = (SkullMeta) head.getItemMeta();
        if (sm != null) {
            sm.setOwningPlayer(target);
            sm.setDisplayName(plugin.color("&6&l" + target.getName()));
            sm.setLore(List.of(plugin.color("&7Player Profile Overview")));
            head.setItemMeta(sm);
        }
        inv.setItem(13, head);

        double money = (plugin.getEconomy() != null && plugin.getEconomy().hasAccount(target))
                ? plugin.getEconomy().getBalance(target)
                : 0.0;
        int kills = target.getStatistic(Statistic.PLAYER_KILLS);
        int deaths = target.getStatistic(Statistic.DEATHS);
        String pt = playtimeManager.formatDuration(playtimeManager.getSeconds(target.getUniqueId()));
        String rank = getLuckPermsRank(target.getUniqueId());

        inv.setItem(19, makeItem(Material.GOLD_INGOT, "&e&lMoney",
                List.of("&7Balance: &a$" + playtimeManager.formatMoney(money))));
        inv.setItem(20, makeItem(Material.DIAMOND_SWORD, "&c&lKills",
                List.of("&7Player Kills: &f" + kills)));
        inv.setItem(21, makeItem(Material.SKELETON_SKULL, "&4&lDeaths",
                List.of("&7Total Deaths: &f" + deaths)));
        inv.setItem(23, makeItem(Material.CLOCK, "&b&lPlaytime",
                List.of("&7Total Time: &f" + pt)));
        inv.setItem(24, makeItem(Material.NAME_TAG, "&d&lRank",
                List.of("&7Current Rank: &f" + rank)));

        inv.setItem(31, makeItem(Material.BARRIER, "&c&lClose", List.of("&7Click to close")));
        viewer.openInventory(inv);
    }

    public void openSettings(Player player) {
        String title = plugin.color(plugin.getConfig().getString("gui.settings-title", "&8&lPLAYER SETTINGS"));
        Inventory inv = Bukkit.createInventory(new BlazeGuiHolder(GuiType.SETTINGS, 1), 27, title);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE);

        SettingsManager.PlayerSettings ps = settingsManager.get(player.getUniqueId());

        String tpStatus = switch (ps.tpMode) {
            case ON -> "&a&lON &7(Manual Accept)";
            case TPAUTO -> "&b&lTPAUTO &7(Auto Accept)";
            case OFF -> "&c&lOFF &7(Blocked)";
        };
        inv.setItem(11, makeItem(Material.ENDER_PEARL, "&d&lTeleport Requests", Arrays.asList(
                "&7Current Mode: " + tpStatus,
                "",
                "&aON &8- &7Accept/Deny requests manually",
                "&bTPAUTO &8- &7Auto-teleports incoming requests",
                "&cOFF &8- &7Blocks incoming requests",
                "",
                "&eClick to cycle mode!"
        )));

        inv.setItem(12, makeItem(Material.GOLDEN_CARROT, "&6&lNight Vision", Arrays.asList(
                "&7Status: " + (ps.nightVision ? "&a&lON" : "&c&lOFF"),
                "&7Gives permanent Night Vision",
                "",
                "&eClick to toggle!"
        )));

        inv.setItem(13, makeItem(Material.PAINTING, "&b&lTAB Scoreboard", Arrays.asList(
                "&7Status: " + (ps.scoreboard ? "&a&lON" : "&c&lOFF"),
                "&7Shows or hides the sidebar scoreboard",
                "",
                "&eClick to toggle!"
        )));

        inv.setItem(14, makeItem(Material.WRITABLE_BOOK, "&a&lPrivate Messages (/msg)", Arrays.asList(
                "&7Status: " + (ps.msgEnabled ? "&a&lON" : "&c&lOFF"),
                "&7Toggle incoming private messages",
                "",
                "&eClick to toggle!"
        )));

        inv.setItem(15, makeItem(Material.HOPPER, "&e&lAuto-Pickup Drops", Arrays.asList(
                "&7Status: " + (ps.autoPickup ? "&a&lON" : "&c&lOFF"),
                "&7Mined blocks go straight to inventory",
                "",
                "&eClick to toggle!"
        )));

        inv.setItem(22, makeItem(Material.BARRIER, "&c&lClose", List.of("&7Click to close")));
        player.openInventory(inv);
    }

    public void openRewards(Player player, int page) {
        int clampedPage = Math.max(1, Math.min(3, page));
        String title = plugin.color(plugin.getConfig().getString("gui.rewards-title", "&8&lPLAYTIME REWARDS &7(Page %page%/3)")
                .replace("%page%", String.valueOf(clampedPage)));
        Inventory inv = Bukkit.createInventory(new BlazeGuiHolder(GuiType.REWARDS, clampedPage), 45, title);
        fillBorder(inv, Material.BLACK_STAINED_GLASS_PANE);

        UUID uuid = player.getUniqueId();
        double playerHours = playtimeManager.getHours(uuid);

        int[] gridSlots = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                29, 30, 31, 32, 33
        };

        List<PlaytimeManager.RewardLevel> allLevels = new ArrayList<>(playtimeManager.getRewardLevels().values());
        int startIndex = (clampedPage - 1) * 20;

        for (int i = 0; i < 20; i++) {
            int idx = startIndex + i;
            if (idx >= allLevels.size()) break;

            PlaytimeManager.RewardLevel rl = allLevels.get(idx);
            boolean claimed = playtimeManager.isClaimed(uuid, rl.level);
            boolean unlocked = playerHours >= rl.hoursRequired;

            Material mat = claimed ? Material.CHEST_MINECART : Material.CHEST;
            String statusLine = claimed
                    ? "&c&lCLAIMED &7(You can't claim this again!)"
                    : (unlocked ? "&a&lREADY TO CLAIM! &e(Click)" : "&c&lLOCKED &7(Keep playing!)");

            List<String> lore = new ArrayList<>();
            lore.add("&8&m----------------------");
            lore.add("&7Required Playtime: &e" + playtimeManager.formatHours(rl.hoursRequired));
            lore.add("&7Your Playtime: &b" + playtimeManager.formatHours(playerHours));
            lore.add("");
            lore.add("&6&lRewards:");
            lore.add(" &8• &a$" + playtimeManager.formatMoney(rl.money));
            lore.add(" &8• &b" + rl.xpLevels + " XP Levels");
            if (rl.shards > 0) {
                lore.add(" &8• &d" + rl.shards + " Shards");
            }
            lore.add("");
            lore.add(statusLine);
            lore.add("&8&m----------------------");

            inv.setItem(gridSlots[i], makeItem(mat, "&6&lLevel " + rl.level + " Reward", lore));
        }

        if (clampedPage > 1) {
            inv.setItem(36, makeItem(Material.ARROW, "&e&l« Previous Page", List.of("&7Go to Page " + (clampedPage - 1))));
        }
        inv.setItem(40, makeItem(Material.CLOCK, "&b&lYour Playtime",
                List.of("&7Total: &f" + playtimeManager.formatDuration(playtimeManager.getSeconds(uuid)))));
        if (clampedPage < 3) {
            inv.setItem(44, makeItem(Material.ARROW, "&e&lNext Page »", List.of("&7Go to Page " + (clampedPage + 1))));
        }

        player.openInventory(inv);
    }

    private String getLuckPermsRank(UUID uuid) {
        if (plugin.getLuckPerms() == null) return "Member";
        User user = plugin.getLuckPerms().getUserManager().getUser(uuid);
        if (user == null) {
            try {
                user = plugin.getLuckPerms().getUserManager().loadUser(uuid).join();
            } catch (Exception ignored) {
            }
        }
        if (user == null) return "Member";
        String prefix = user.getCachedData().getMetaData().getPrefix();
        if (prefix != null && !prefix.isEmpty()) {
            return plugin.color(prefix.trim());
        }
        String group = user.getPrimaryGroup();
        return group.substring(0, 1).toUpperCase() + group.substring(1);
    }

    private void fillBorder(Inventory inv, Material pane) {
        ItemStack glass = makeItem(pane, " ", Collections.emptyList());
        int size = inv.getSize();
        for (int i = 0; i < size; i++) {
            int row = i / 9;
            int col = i % 9;
            if (row == 0 || row == (size / 9) - 1 || col == 0 || col == 8) {
                inv.setItem(i, glass);
            }
        }
    }

    private ItemStack makeItem(Material mat, String name, List<String> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(plugin.color(name));
            List<String> coloredLore = new ArrayList<>();
            for (String line : lore) {
                coloredLore.add(plugin.color(line));
            }
            meta.setLore(coloredLore);
            item.setItemMeta(meta);
        }
        return item;
    }
            }
                                                 
