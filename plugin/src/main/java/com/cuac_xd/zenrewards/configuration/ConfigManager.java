package com.cuac_xd.zenrewards.configuration;

import com.cryptomorin.xseries.XSound;
import com.cuac_xd.zenrewards.ZenRewards;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Optional;

public class ConfigManager {

    private final ZenRewards plugin;
    private FileConfiguration mainConfig;
    private FileConfiguration menuConfig;
    private FileConfiguration rewardsConfig;
    private FileConfiguration messagesConfig;
    private FileConfiguration webhooksConfig;

    private File configFile;
    private File menuFile;
    private File rewardsFile;
    private File messagesFile;
    private File webhooksFile;

    public ConfigManager(ZenRewards plugin) { this.plugin = plugin; }

    public void loadFiles() {
        // Guardar los archivos por defecto si no existen
        plugin.saveDefaultConfig();

        configFile = new File(plugin.getDataFolder(), "config.yml");
        
        File menusFolder = new File(plugin.getDataFolder(), "menus");
        if (!menusFolder.exists()) {
            menusFolder.mkdirs();
        }

        menuFile = new File(plugin.getDataFolder(), "menus/menu.yml");
        rewardsFile = new File(plugin.getDataFolder(), "rewards.yml");
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");
        webhooksFile = new File(plugin.getDataFolder(), "webhooks.yml");

        if (!menuFile.exists()) plugin.saveResource("menus/menu.yml", false);
        if (!rewardsFile.exists()) plugin.saveResource("rewards.yml", false);
        if (!messagesFile.exists()) plugin.saveResource("messages.yml", false);
        if (!webhooksFile.exists()) plugin.saveResource("webhooks.yml", false);

        // Cargar todos los archivos usando UTF-8 y sanitizacion para SnakeYAML 1.15
        mainConfig = loadYamlWithUTF8(configFile);
        menuConfig = loadYamlWithUTF8(menuFile);
        rewardsConfig = loadYamlWithUTF8(rewardsFile);
        messagesConfig = loadYamlWithUTF8(messagesFile);
        webhooksConfig = loadYamlWithUTF8(webhooksFile);
    }

    public void reloadFiles() {
        // Recargar todos los archivos principales usando UTF-8
        mainConfig = loadYamlWithUTF8(configFile);
        menuConfig = loadYamlWithUTF8(menuFile);
        rewardsConfig = loadYamlWithUTF8(rewardsFile);
        messagesConfig = loadYamlWithUTF8(messagesFile);
        webhooksConfig = loadYamlWithUTF8(webhooksFile);
        plugin.getRewardManager().loadRewards();

        // Recargar configs de managers individuales
        plugin.getStreakManager().loadStreaks();
        plugin.getStreakMenuManager().loadMenuConfig();
        plugin.getPlaytimeManager().loadPlaytimeRewards();
        plugin.getPlaytimeMenuManager().loadMenuConfig();
        plugin.getReferralManager().loadReferralsConfig();
        plugin.getReferralMenuManager().loadMenuConfig();
        plugin.getCalendarManager().loadCalendars();
        plugin.getDailyGiftsManager().loadConfigs();
    }

    public void saveMainConfig() {
        try {
            mainConfig.save(configFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Error saving config.yml");
            e.printStackTrace();
        }
    }

    public void setMainConfigValue(String path, Object value) {
        mainConfig.set(path, value);
        saveMainConfig();
    }

    // METODO AUXILIAR PARA CARGAR YAMLS CON ENCODING UTF-8 Y COMPATIBILIDAD CON SNAKEYAML 1.15
    public YamlConfiguration loadYamlWithUTF8(File file) {
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            String rawContent = new String(bytes, StandardCharsets.UTF_8);
            
            // Sanitizar caracteres surrogate (emojis > 0xFFFF) que rompen SnakeYAML 1.15 en 1.8.8
            StringBuilder cleanContent = new StringBuilder(rawContent.length());
            for (int i = 0; i < rawContent.length(); i++) {
                char ch = rawContent.charAt(i);
                if (Character.isSurrogate(ch)) {
                    continue;
                }
                cleanContent.append(ch);
            }
            
            YamlConfiguration config = new YamlConfiguration();
            config.loadFromString(cleanContent.toString());
            return config;
        } catch (Exception e) {
            plugin.getLogger().severe("Error loading file with UTF-8: " + file.getName());
            e.printStackTrace();
            return new YamlConfiguration();
        }
    }

    public void sendMessage(CommandSender sender, String key, String... replacements) {
        String message;
        if (key.equalsIgnoreCase("custom")) {
            message = replacements.length > 1 ? replacements[1] : "";
        } else {
            message = getMessagesConfig().getString(key, "&cMessage not found: " + key);
        }

        message = message.replace("%prefix%", getPrefix());

        for (int i = 0; i < replacements.length; i += 2) {
            message = message.replace(replacements[i], replacements[i + 1]);
        }

        if (plugin.isPapiEnabled() && sender instanceof Player) {
            message = PlaceholderAPI.setPlaceholders((Player) sender, message);
        }

        sender.sendMessage(com.cuac_xd.zenrewards.utils.ChatUtils.colorize(message));
    }

    public void playSound(Player player, String soundKey) {
        String soundConfig = mainConfig.getString("sounds." + soundKey);
        if (soundConfig == null || soundConfig.isEmpty()) return;

        String[] parts = soundConfig.split(":");
        Optional<XSound> xSound = XSound.matchXSound(parts[0]);

        if (xSound.isPresent()) {
            Sound sound = xSound.get().parseSound();
            if (sound != null) {
                float volume = 1.0F;
                float pitch = 1.0F;
                try {
                    if (parts.length > 1) volume = Float.parseFloat(parts[1]);
                    if (parts.length > 2) pitch = Float.parseFloat(parts[2]);
                } catch (NumberFormatException ignored) {}

                player.playSound(player.getLocation(), sound, volume, pitch);
            }
        }
    }

    // Getters
    public FileConfiguration getMenuConfig() { return menuConfig; }
    public FileConfiguration getRewardsConfig() { return rewardsConfig; }
    public FileConfiguration getMainConfig() { return mainConfig; }
    public FileConfiguration getMessagesConfig() { return messagesConfig; }
    public FileConfiguration getWebhooksConfig() { return webhooksConfig; }

    public String getPrefix() {
        if (messagesConfig != null) {
            return messagesConfig.getString("prefix", "&e&lZenRewards &8» &r");
        }
        return mainConfig.getString("prefix", "&e&lZenRewards &8» &r");
    }
}
