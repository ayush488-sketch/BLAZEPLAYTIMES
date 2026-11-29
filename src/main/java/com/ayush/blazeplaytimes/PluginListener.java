package com.ayush.blazeplaytimes;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;

public class PluginListener implements Listener {

    private final BlazePlaytimes plugin;
    private final PlaytimeManager playtimeManager;
    private final SettingsManager settingsManager;
    private final GuiManager guiManager;

    public PluginListener(BlazePlaytimes plugin, PlaytimeManager playtimeManager,
                          SettingsManager settingsManager, GuiManager guiManager) {
        this.plugin = plugin;
        this.playtimeManager = playtimeManager;
        this.settingsManager = settingsManager;
        this.guiManager = guiManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        playtimeManager.ensurePlayer(p);
        settingsManager.applyNightVision(p);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        playtimeManager.saveAll();
        settingsManager.savePlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockDrop(BlockDropItemEvent event) {
        Player p = event.getPlayer();
        if (!settingsManager.get(p.getUniqueId()).autoPickup) return;

        event.getItems().removeIf(itemEntity -> {
            ItemStack stack = itemEntity.getItemStack();
            HashMap<Integer, ItemStack> leftover = p.getInventory().addItem(stack);
            if (leftover.isEmpty()) {
                return true;
            } else {
                itemEntity.setItemStack(leftover.values().iterator().next());
                return false;
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTpaCommand(PlayerCommandPreprocessEvent event) {
        String msg = event.getMessage().trim();
        String[] parts = msg.split("\\s+");
        if (parts.length < 2) return;

        String cmd = parts[0].toLowerCase();
        if (cmd.equals("/tpa") || cmd.equals("/essentials:tpa")
                || cmd.equals("/tpahere") || cmd.equals("/essentials:tpahere")) {
            Player target = Bukkit.getPlayerExact(parts[1]);
            if (target != null && !target.equals(event.getPlayer())) {
                SettingsManager.TpMode mode = settingsManager.get(target.getUniqueId()).tpMode;
                if (mode == SettingsManager.TpMode.TPAUTO) {
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (target.isOnline()) {
                            target.performCommand("tpaccept");
                        }
                    }, 3L);
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!(event.getInventory().getHolder() instanceof GuiManager.BlazeGuiHolder holder)) return;

        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || clicked.getType() == Material.AIR) return;

        if (clicked.getType() == Material.BARRIER) {
            player.closeInventory();
            return;
        }

        if (holder.type == GuiManager.GuiType.SETTINGS) {
            int slot = event.getRawSlot();
            if (slot == 11) {
                settingsManager.cycleTpMode(player);
                guiManager.openSettings(player);
            } else if (slot == 12) {
                settingsManager.toggleNightVision(player);
                guiManager.openSettings(player);
            } else if (slot == 13) {
                settingsManager.toggleScoreboard(player);
                guiManager.openSettings(player);
            } else if (slot == 14) {
                settingsManager.toggleMsg(player);
                guiManager.openSettings(player);
            } else if (slot == 15) {
                settingsManager.toggleAutoPickup(player);
                guiManager.openSettings(player);
            }
        } else if (holder.type == GuiManager.GuiType.REWARDS) {
            int slot = event.getRawSlot();
            if (slot == 36 && holder.page > 1) {
                guiManager.openRewards(player, holder.page - 1);
                return;
            }
            if (slot == 44 && holder.page < 3) {
                guiManager.openRewards(player, holder.page + 1);
                return;
            }

            if ((clicked.getType() == Material.CHEST || clicked.getType() == Material.CHEST_MINECART)
                    && clicked.hasItemMeta() && clicked.getItemMeta().hasDisplayName()) {
                String clean = ChatColor.stripColor(clicked.getItemMeta().getDisplayName());
                String[] parts = clean.split(" ");
                if (parts.length >= 2) {
                    try {
                        int level = Integer.parseInt(parts[1]);
                        playtimeManager.claimReward(player, level);
                        guiManager.openRewards(player, holder.page);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
    }
              }
          
