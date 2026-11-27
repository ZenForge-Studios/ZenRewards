package com.cuac_xd.zenrewards

import com.cuac_xd.zenrewards.command.*
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import com.cuac_xd.zenrewards.gui.*
import com.cuac_xd.zenrewards.listener.PlayerJoinListener
import com.cuac_xd.zenrewards.placeholders.PAPIExpansion
import com.cuac_xd.zenrewards.service.*
import org.bukkit.plugin.java.JavaPlugin

class ZenRewardsPlugin : JavaPlugin() {

    companion object {
        lateinit var instance: ZenRewardsPlugin
            private set
    }

    lateinit var configService: ConfigurationService
        private set
    lateinit var database: ZenRewardsDatabase
        private set
    lateinit var playerDataManager: PlayerDataManager
        private set
    lateinit var effectsService: EffectsService
        private set
    lateinit var rewardManager: RewardManager
        private set
    lateinit var streakManager: StreakManager
        private set
    lateinit var playtimeManager: PlaytimeManager
        private set
    lateinit var calendarManager: CalendarManager
        private set
    lateinit var dailyGiftsManager: DailyGiftsManager
        private set
    lateinit var referralManager: ReferralManager
        private set
    lateinit var pendingRewardsManager: PendingRewardsManager
        private set

    // Menus
    lateinit var rewardsMenu: RewardsMenu
        private set
    lateinit var streakMenu: StreakMenu
        private set
    lateinit var playtimeMenu: PlaytimeMenu
        private set
    lateinit var calendarMenu: CalendarMenu
        private set
    lateinit var dailyGiftsMenu: DailyGiftsMenu
        private set
    lateinit var referralsMenu: ReferralsMenu
        private set

    override fun onEnable() {
        instance = this

        logger.info("Initializing ZenRewards (Kotlin / ZenCore Edition)...")

        // 1. Configuraciones
        configService = ConfigurationService(this)

        // 2. Base de datos & Migraciones
        database = ZenRewardsDatabase(this, configService.mainConfig.config)
        database.connect()

        // 3. Servicios del plugin
        playerDataManager = PlayerDataManager(this, database)
        effectsService = EffectsService(this, configService)
        rewardManager = RewardManager(this, database, playerDataManager, configService, effectsService)
        streakManager = StreakManager(this, database, playerDataManager, configService, effectsService)
        playtimeManager = PlaytimeManager(this, database, playerDataManager, configService, effectsService)
        calendarManager = CalendarManager(this, database, configService, effectsService)
        dailyGiftsManager = DailyGiftsManager(this, database, configService, effectsService)
        referralManager = ReferralManager(this, database, playerDataManager, configService, effectsService)
        pendingRewardsManager = PendingRewardsManager(this, database, configService, effectsService)

        // 4. Menús interactivos sobre ZenMenu
        rewardsMenu = RewardsMenu(this, rewardManager, playerDataManager, configService, effectsService)
        streakMenu = StreakMenu(this, streakManager, playerDataManager, configService, effectsService)
        playtimeMenu = PlaytimeMenu(this, playtimeManager, playerDataManager, configService, effectsService)
        calendarMenu = CalendarMenu(this, calendarManager, database, configService, effectsService)
        dailyGiftsMenu = DailyGiftsMenu(this, dailyGiftsManager, configService, effectsService)
        referralsMenu = ReferralsMenu(this, referralManager, database, playerDataManager, configService, effectsService)

        // 5. PlaceholderAPI
        if (server.pluginManager.getPlugin("PlaceholderAPI") != null) {
            PAPIExpansion(
                this,
                playerDataManager,
                rewardManager,
                streakManager,
                playtimeManager,
                dailyGiftsManager,
                referralManager,
                database,
                configService
            ).register()
            logger.info("Successfully hooked into PlaceholderAPI!")
        }

        // 6. Registrar comandos
        getCommand("rewards")?.let {
            val cmd = RewardsCommand(rewardsMenu, pendingRewardsManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("streak")?.let {
            val cmd = StreakCommand(streakMenu, streakManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("playtime")?.let {
            val cmd = PlaytimeCommand(playtimeMenu, playtimeManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("calendar")?.let {
            val cmd = CalendarCommand(calendarMenu, calendarManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("referral")?.let {
            val cmd = ReferralCommand(referralsMenu, referralManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("dailygifts")?.let {
            val cmd = DailyGiftsCommand(dailyGiftsMenu, dailyGiftsManager, configService)
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        getCommand("zenrewards")?.let {
            val cmd = ZenRewardsAdminCommand(
                this,
                configService,
                rewardManager,
                streakManager,
                playtimeManager,
                calendarManager,
                referralManager,
                dailyGiftsManager,
                playerDataManager
            )
            it.setExecutor(cmd)
            it.tabCompleter = cmd
        }

        // 7. Registrar listeners
        server.pluginManager.registerEvents(
            PlayerJoinListener(
                playerDataManager,
                streakManager,
                dailyGiftsManager,
                rewardManager,
                database,
                configService,
                effectsService
            ),
            this
        )

        logger.info("ZenRewards v${description.version} has been enabled successfully!")
    }

    fun reloadMenus() {
        rewardsMenu.loadConfig()
        streakMenu.loadConfig()
        playtimeMenu.loadConfig()
        pendingRewardsManager.loadConfig()
        referralsMenu.loadConfig()
    }

    override fun onDisable() {
        if (::playerDataManager.isInitialized) {
            playerDataManager.saveAll(async = false)
        }
        if (::dailyGiftsManager.isInitialized) {
            dailyGiftsManager.saveAll()
        }
        if (::database.isInitialized) {
            database.close()
        }
        logger.info("ZenRewards has been safely disabled.")
    }
}
