package com.cuac_xd.zenrewards;

import com.cuac_xd.zenrewards.api.VersionAdapter;
import com.cuac_xd.zenrewards.commands.*;
import com.cuac_xd.zenrewards.configuration.ConfigManager;
import com.cuac_xd.zenrewards.database.DatabaseManager;
import com.cuac_xd.zenrewards.listeners.InventoryClickListener;
import com.cuac_xd.zenrewards.listeners.InventoryCloseListener;
import com.cuac_xd.zenrewards.listeners.PlayerJoinListener;
import com.cuac_xd.zenrewards.managers.*;
import com.cuac_xd.zenrewards.placeholders.PAPIExpansion;
import org.bukkit.plugin.java.JavaPlugin;

public class ZenRewards extends JavaPlugin {

    private static ZenRewards instance;
    private StreakMenuManager streakMenuManager;
    private StreakManager streakManager;
    private ConfigManager configManager;
    private PlayerDataManager playerDataManager;
    private RewardManager rewardManager;
    private MenuManager menuManager;
    private VersionAdapter versionAdapter;
    private DatabaseManager databaseManager;
    private PlaytimeManager playtimeManager;
    private PlaytimeMenuManager playtimeMenuManager;
    private CalendarManager calendarManager;
    private CalendarMenuManager calendarMenuManager;
    private ReferralManager referralManager;
    private ReferralMenuManager referralMenuManager;
    private DiscordWebhookManager discordWebhookManager;
    private EffectsManager effectsManager;
    private PendingMenuManager pendingMenuManager;
    private DailyGiftsManager dailyGiftsManager;
    private boolean papiEnabled = false;

    @Override
    public void onEnable() {
        instance = this;

        setupVersionAdapter();

        // 1. Cargar configuraciones
        this.configManager = new ConfigManager(this);
        configManager.loadFiles();

        // 1.5 Conectar base de datos
        this.databaseManager = new DatabaseManager(this);
        this.databaseManager.connect();

        // 2. Inicializar gestores
        this.streakMenuManager = new StreakMenuManager(this);
        this.streakManager = new StreakManager(this);
        this.playerDataManager = new PlayerDataManager(this);
        this.rewardManager = new RewardManager(this);
        this.menuManager = new MenuManager(this);
        this.playtimeManager = new PlaytimeManager(this);
        this.playtimeMenuManager = new PlaytimeMenuManager(this);
        this.calendarManager = new CalendarManager(this);
        this.calendarMenuManager = new CalendarMenuManager(this);
        this.referralManager = new ReferralManager(this);
        this.referralMenuManager = new ReferralMenuManager(this);
        this.discordWebhookManager = new DiscordWebhookManager(this);
        this.effectsManager = new EffectsManager(this);
        this.pendingMenuManager = new PendingMenuManager(this);
        this.dailyGiftsManager = new DailyGiftsManager(this);

        // 3. Carga el Hook con PlaceholderAPI
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PAPIExpansion(this).register();
            getLogger().info("Successfully hooked into PlaceholderAPI!");
            papiEnabled = true;
        }

        // 4. Registrar comandos
        StreakCommand streakCommand = new StreakCommand(this);
        getCommand("streak").setExecutor(streakCommand);
        getCommand("streak").setTabCompleter(streakCommand);

        RewardsCommand rewardsCommand = new RewardsCommand(this);
        getCommand("rewards").setExecutor(rewardsCommand);
        getCommand("rewards").setTabCompleter(rewardsCommand);

        ZenRewardsAdminCommand adminCommand = new ZenRewardsAdminCommand(this);
        getCommand("zenrewards").setExecutor(adminCommand);
        getCommand("zenrewards").setTabCompleter(adminCommand);

        PlaytimeCommand playtimeCommand = new PlaytimeCommand(this);
        getCommand("playtime").setExecutor(playtimeCommand);
        getCommand("playtime").setTabCompleter(playtimeCommand);

        CalendarCommand calendarCommand = new CalendarCommand(this);
        getCommand("calendar").setExecutor(calendarCommand);
        getCommand("calendar").setTabCompleter(calendarCommand);

        ReferralCommand referralCommand = new ReferralCommand(this);
        getCommand("referral").setExecutor(referralCommand);
        getCommand("referral").setTabCompleter(referralCommand);

        DailyGiftsCommand dailyGiftsCommand = new DailyGiftsCommand(this);
        getCommand("dailygifts").setExecutor(dailyGiftsCommand);
        getCommand("dailygifts").setTabCompleter(dailyGiftsCommand);

        // 5. Registrar listeners
        getServer().getPluginManager().registerEvents(new InventoryClickListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerJoinListener(this), this);
        getServer().getPluginManager().registerEvents(new InventoryCloseListener(this), this);

        getLogger().info("ZenRewards has been enabled successfully!");
    }

    private void setupVersionAdapter() {
        try {
            Class<?> playerProfileClass = Class.forName("org.bukkit.profile.PlayerProfile");
            Class<?> skullMetaClass = Class.forName("org.bukkit.inventory.meta.SkullMeta");
            skullMetaClass.getMethod("setOwnerProfile", playerProfileClass);
            Class<?> modernAdapterClass = Class.forName("com.cuac_xd.zenrewards.adapters.ModernAdapter");
            this.versionAdapter = (VersionAdapter) modernAdapterClass.getDeclaredConstructor().newInstance();
            getLogger().info("Using ModernAdapter.");
        } catch (Throwable ignored) {
            try {
                Class<?> legacyAdapterClass = Class.forName("com.cuac_xd.zenrewards.adapters.LegacyAdapter");
                this.versionAdapter = (VersionAdapter) legacyAdapterClass.getDeclaredConstructor().newInstance();
                getLogger().info("Using LegacyAdapter.");
            } catch (Throwable t) {
                getLogger().severe("Failed to initialize VersionAdapter: " + t.getMessage());
                t.printStackTrace();
            }
        }
    }

    @Override
    public void onDisable() {
        if (menuManager != null) {
            menuManager.cancelAllTasks();
        }
        if (playerDataManager != null) {
            playerDataManager.saveAllPlayerData();
        }
        if (dailyGiftsManager != null) {
            dailyGiftsManager.saveAll();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
        getLogger().info("ZenRewards has been disabled.");
    }

    // Getters para acceder a los managers desde otras clases
    public static ZenRewards getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public StreakManager getStreakManager() { return streakManager; }
    public RewardManager getRewardManager() { return rewardManager; }
    public MenuManager getMenuManager() { return menuManager; }
    public StreakMenuManager getStreakMenuManager() { return streakMenuManager; }
    public VersionAdapter getVersionAdapter() { return versionAdapter; }
    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public PlaytimeManager getPlaytimeManager() { return playtimeManager; }
    public PlaytimeMenuManager getPlaytimeMenuManager() { return playtimeMenuManager; }
    public CalendarManager getCalendarManager() { return calendarManager; }
    public CalendarMenuManager getCalendarMenuManager() { return calendarMenuManager; }
    public ReferralManager getReferralManager() { return referralManager; }
    public ReferralMenuManager getReferralMenuManager() { return referralMenuManager; }
    public DiscordWebhookManager getDiscordWebhookManager() { return discordWebhookManager; }
    public EffectsManager getEffectsManager() { return effectsManager; }
    public PendingMenuManager getPendingMenuManager() { return pendingMenuManager; }
    public DailyGiftsManager getDailyGiftsManager() { return dailyGiftsManager; }
    public boolean isPapiEnabled() {
        return papiEnabled;
    }
}
