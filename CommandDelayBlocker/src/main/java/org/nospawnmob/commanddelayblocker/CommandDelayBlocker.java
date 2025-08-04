package org.nospawnmob.commanddelayblocker;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CommandDelayBlocker extends JavaPlugin implements Listener {

    private Map<UUID, Long> playerCooldowns;
    private Map<String, Long> commandDelays;
    private List<String> blockedCommands;
    private String delayMessage;
    private String blockedMessage;
    private String adMessage;
    private String supportMessage;
    private boolean enableAds;
    private int adInterval;

    @Override
    public void onEnable() {
        playerCooldowns = new HashMap<>();
        commandDelays = new HashMap<>();

        // Save default config
        saveDefaultConfig();
        loadConfigValues();

        // Register events
        getServer().getPluginManager().registerEvents(this, this);

        // Start ad scheduler
        if (enableAds) {
            startAdScheduler();
        }

        // Startup message
        String startupMsg = colorize(getConfig().getString("messages.startup",
                "&a✅ &bCommandDelayBlocker &7by &6ItzAbood69 &ahas been enabled! &d⚡"));
        Bukkit.getConsoleSender().sendMessage(startupMsg);

        getLogger().info("═══════════════════════════════════════");
        getLogger().info("  CommandDelayBlocker v1.0 - ENABLED  ");
        getLogger().info("  Created by: ItzAbood69              ");
        getLogger().info("  Support: dsc.gg/zonemine            ");
        getLogger().info("═══════════════════════════════════════");
    }

    @Override
    public void onDisable() {
        // Shutdown message
        String shutdownMsg = colorize(getConfig().getString("messages.shutdown",
                "&c❌ &bCommandDelayBlocker &7by &6ItzAbood69 &chas been disabled! &d💤"));
        Bukkit.getConsoleSender().sendMessage(shutdownMsg);

        getLogger().info("═══════════════════════════════════════");
        getLogger().info("  CommandDelayBlocker v1.0 - DISABLED ");
        getLogger().info("  Thanks for using our plugin!        ");
        getLogger().info("  Support: dsc.gg/zonemine            ");
        getLogger().info("═══════════════════════════════════════");
    }

    @Override
    public void saveDefaultConfig() {
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        if (!new java.io.File(getDataFolder(), "config.yml").exists()) {
            saveResource("config.yml", false);
        }
    }

    private void loadConfigValues() {
        reloadConfig();

        // Load blocked commands
        blockedCommands = getConfig().getStringList("blocked-commands");

        // Load command delays
        commandDelays.clear();
        if (getConfig().getConfigurationSection("command-delays") != null) {
            for (String cmd : getConfig().getConfigurationSection("command-delays").getKeys(false)) {
                long delay = getConfig().getLong("command-delays." + cmd, 0) * 1000; // Convert to milliseconds
                commandDelays.put(cmd.toLowerCase(), delay);
            }
        }

        // Load messages
        delayMessage = getConfig().getString("messages.delay",
                "&c⏰ &fPlease wait &e{time} &fseconds before using this command again! &c❌");
        blockedMessage = getConfig().getString("messages.blocked",
                "&c🚫 &fThis command is blocked! Contact an admin for help. &c⛔");
        adMessage = getConfig().getString("messages.advertisement",
                "&d💎 &6CommandDelayBlocker &7by &bItzAbood69 &7- &aSupport: &edsc.gg/zonemine &d⚡");
        supportMessage = getConfig().getString("messages.support",
                "&b🔧 &fNeed help? Join our support server: &adsc.gg/zonemine &b💬");

        // Load ad settings
        enableAds = getConfig().getBoolean("advertisements.enabled", true);
        adInterval = getConfig().getInt("advertisements.interval", 300); // 5 minutes default
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();

        // Parse command and arguments (handle spaces)
        String[] parts = message.split(" ");
        String command = parts[0].substring(1).toLowerCase(); // Remove '/' and convert to lowercase

        // Check if command is blocked
        if (isCommandBlocked(command, message)) {
            event.setCancelled(true);
            player.sendMessage(colorize(blockedMessage));

            // Log blocked command attempt
            getLogger().info(player.getName() + " tried to use blocked command: " + message);
            return;
        }

        // Check for command delay
        if (hasCommandDelay(command) && !player.hasPermission("commanddelay.bypass")) {
            UUID playerUUID = player.getUniqueId();
            String cooldownKey = playerUUID + ":" + command;

            if (playerCooldowns.containsKey(playerUUID)) {
                long lastUsed = playerCooldowns.get(playerUUID);
                long delay = commandDelays.get(command);
                long timeLeft = (lastUsed + delay) - System.currentTimeMillis();

                if (timeLeft > 0) {
                    event.setCancelled(true);
                    double secondsLeft = timeLeft / 1000.0;
                    String delayMsg = delayMessage.replace("{time}", String.format("%.1f", secondsLeft));
                    player.sendMessage(colorize(delayMsg));
                    return;
                }
            }

            // Set cooldown
            playerCooldowns.put(playerUUID, System.currentTimeMillis());
        }
    }

    private boolean isCommandBlocked(String command, String fullMessage) {
        // Check exact command match
        if (blockedCommands.contains(command)) {
            return true;
        }

        // Check full message match (for commands with spaces/arguments)
        for (String blocked : blockedCommands) {
            if (blocked.contains(" ")) {
                // Handle blocked commands with arguments
                if (fullMessage.toLowerCase().startsWith("/" + blocked.toLowerCase())) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean hasCommandDelay(String command) {
        return commandDelays.containsKey(command);
    }

    private void startAdScheduler() {
        new BukkitRunnable() {
            @Override
            public void run() {
                if (Bukkit.getOnlinePlayers().size() > 0) {
                    Bukkit.broadcastMessage(colorize(adMessage));
                }
            }
        }.runTaskTimer(this, 20L * adInterval, 20L * adInterval);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("commanddelay")) {
            if (args.length == 0) {
                sender.sendMessage(colorize("&d═══════════════════════════════════"));
                sender.sendMessage(colorize("&6⚡ CommandDelayBlocker &7v1.0"));
                sender.sendMessage(colorize("&7Created by: &bItzAbood69"));
                sender.sendMessage(colorize("&7Support: &adsc.gg/zonemine"));
                sender.sendMessage(colorize("&d═══════════════════════════════════"));
                sender.sendMessage(colorize("&e📋 Commands:"));
                sender.sendMessage(colorize("&f• &a/commanddelay reload &7- &fReload config"));
                sender.sendMessage(colorize("&f• &a/commanddelay support &7- &fGet support info"));
                sender.sendMessage(colorize("&f• &a/commanddelay info &7- &fShow plugin info"));
                sender.sendMessage(colorize("&d═══════════════════════════════════"));
                return true;
            }

            switch (args[0].toLowerCase()) {
                case "reload":
                    if (!sender.hasPermission("commanddelay.reload")) {
                        sender.sendMessage(colorize("&c❌ &fYou don't have permission to use this command!"));
                        return true;
                    }
                    loadConfigValues();
                    sender.sendMessage(colorize("&a✅ &fConfiguration reloaded successfully! &d⚡"));
                    break;

                case "support":
                    sender.sendMessage(colorize(supportMessage));
                    break;

                case "info":
                    sender.sendMessage(colorize("&d═══════════════════════════════════"));
                    sender.sendMessage(colorize("&6⚡ CommandDelayBlocker Information"));
                    sender.sendMessage(colorize("&7Version: &bv1.0"));
                    sender.sendMessage(colorize("&7Author: &bItzAbood69"));
                    sender.sendMessage(colorize("&7Support: &adsc.gg/zonemine"));
                    sender.sendMessage(colorize("&7Compatible: &eMinecraft 1.12.2 - Latest"));
                    sender.sendMessage(colorize("&d═══════════════════════════════════"));
                    sender.sendMessage(colorize("&a📊 Statistics:"));
                    sender.sendMessage(colorize("&f• &eBlocked Commands: &b" + blockedCommands.size()));
                    sender.sendMessage(colorize("&f• &eDelayed Commands: &b" + commandDelays.size()));
                    sender.sendMessage(colorize("&f• &eActive Cooldowns: &b" + playerCooldowns.size()));
                    sender.sendMessage(colorize("&d═══════════════════════════════════"));
                    break;

                default:
                    sender.sendMessage(colorize("&c❌ &fUnknown command! Use &e/commanddelay &ffor help."));
                    break;
            }
            return true;
        }
        return false;
    }

    private String colorize(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}