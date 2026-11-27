package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.hooks.ZenHooksHub
import com.cuac_xd.zencore.scheduler.ZenScheduler
import com.cuac_xd.zenrewards.database.ZenRewardsDatabase
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.util.Random
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap

class ReferralManager(
    private val plugin: Plugin,
    private val database: ZenRewardsDatabase,
    private val playerDataManager: PlayerDataManager,
    private val configService: ConfigurationService,
    private val effectsService: EffectsService
) {
    lateinit var referralsConfig: YamlConfiguration
        private set

    // Caché en memoria para evitar consultas SQL síncronas en el hilo principal
    private val codeToUuid = ConcurrentHashMap<String, UUID>()
    private val uuidToCode = ConcurrentHashMap<UUID, String>()
    private val random = Random()

    init {
        loadReferralsConfig()
        loadCodesCache()
    }

    fun loadReferralsConfig() {
        val file = File(plugin.dataFolder, "referrals.yml")
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            plugin.saveResource("referrals.yml", false)
        }
        referralsConfig = YamlConfiguration.loadConfiguration(file)
    }

    private fun loadCodesCache() {
        database.getAllReferralCodes().thenAccept { map ->
            codeToUuid.clear()
            uuidToCode.clear()
            for ((code, uuid) in map) {
                codeToUuid[code.uppercase()] = uuid
                uuidToCode[uuid] = code.uppercase()
            }
            plugin.logger.info("Cached ${codeToUuid.size} referral codes in memory.")
        }
    }

    private fun generateCode(): String {
        val chars = referralsConfig.getString("code.characters", "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789") ?: "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val length = referralsConfig.getInt("code.length", 8).coerceIn(4, 16)
        val sb = StringBuilder()
        for (i in 0 until length) {
            sb.append(chars[random.nextInt(chars.length)])
        }
        return sb.toString().uppercase()
    }

    fun createCode(player: Player): CompletableFuture<String?> {
        if (!configService.mainConfig.getBoolean("modules.referrals", true)) {
            configService.sendMessage(player, "feature-disabled")
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(null)
        }

        if (!player.hasPermission("zenrewards.referral.create")) {
            configService.sendMessage(player, "referral-no-permission-create")
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(null)
        }

        val existing = uuidToCode[player.uniqueId]
        if (existing != null) {
            configService.sendMessage(player, "referral-code-already-exists", "{code}" to existing)
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(existing)
        }

        // Generación única en memoria sin saturar la base de datos
        var code = generateCode()
        var attempts = 0
        while (codeToUuid.containsKey(code) && attempts < 100) {
            code = generateCode()
            attempts++
        }

        if (attempts >= 100) {
            configService.sendMessage(player, "referral-code-generate-error")
            return CompletableFuture.completedFuture(null)
        }

        return database.createReferralCode(player.uniqueId, code).thenApply { success ->
            if (success) {
                codeToUuid[code] = player.uniqueId
                uuidToCode[player.uniqueId] = code
                configService.sendMessage(player, "referral-code-created", "{code}" to code)
                effectsService.playSound(player, "success")
                code
            } else {
                null
            }
        }
    }

    fun deleteCode(player: Player): CompletableFuture<Unit> {
        val existing = uuidToCode[player.uniqueId]
        if (existing == null) {
            configService.sendMessage(player, "referral-code-no-code")
            effectsService.playSound(player, "fail")
            return CompletableFuture.completedFuture(Unit)
        }

        return database.deleteReferralCode(player.uniqueId).thenApply {
            codeToUuid.remove(existing)
            uuidToCode.remove(player.uniqueId)
            configService.sendMessage(player, "referral-code-deleted")
            effectsService.playSound(player, "success")
        }
    }

    fun deleteCodeByUUID(uuid: UUID): CompletableFuture<Unit> {
        val code = uuidToCode.remove(uuid)
        if (code != null) codeToUuid.remove(code)
        return database.deleteReferralCode(uuid)
    }

    fun showInfo(player: Player) {
        val code = uuidToCode[player.uniqueId]
        if (code == null) {
            configService.sendMessage(player, "referral-code-no-code")
            return
        }

        database.getReferralCount(player.uniqueId).thenAccept { count ->
            ZenScheduler.runSync {
                if (player.isOnline) {
                    configService.sendMessage(
                        player,
                        "referral-code-info",
                        "{code}" to code,
                        "{count}" to count.toString()
                    )
                }
            }
        }
    }

    fun claimReferrerByCode(referredPlayer: Player, codeInput: String) {
        if (!configService.mainConfig.getBoolean("modules.referrals", true)) {
            configService.sendMessage(referredPlayer, "feature-disabled")
            effectsService.playSound(referredPlayer, "fail")
            return
        }

        val code = codeInput.trim().uppercase()
        val referrerUUID = codeToUuid[code]

        if (referrerUUID == null) {
            configService.sendMessage(referredPlayer, "referral-code-not-found", "{code}" to code)
            effectsService.playSound(referredPlayer, "fail")
            return
        }

        // 1. Anti-Self Referral
        if (referredPlayer.uniqueId == referrerUUID) {
            configService.sendMessage(referredPlayer, "referral-invalid-self")
            effectsService.playSound(referredPlayer, "fail")
            return
        }

        // 2. Anti-Abuse por IP
        val referrerPlayer = Bukkit.getPlayer(referrerUUID)
        if (referrerPlayer != null) {
            val refIp = referrerPlayer.address?.address?.hostAddress
            val targetIp = referredPlayer.address?.address?.hostAddress
            if (refIp != null && targetIp != null && refIp == targetIp) {
                configService.sendMessage(referredPlayer, "custom", "{message}" to "%prefix%&cNo puedes utilizar el código de una cuenta en la misma red/IP.")
                effectsService.playSound(referredPlayer, "fail")
                return
            }
        }

        // 3. Comprobar si ya ingresó un referente
        database.hasBeenReferred(referredPlayer.uniqueId).thenAccept { alreadyReferred ->
            if (alreadyReferred) {
                ZenScheduler.runSync {
                    if (referredPlayer.isOnline) {
                        configService.sendMessage(referredPlayer, "referral-already-claimed")
                        effectsService.playSound(referredPlayer, "fail")
                    }
                }
                return@thenAccept
            }

            database.setReferrer(referredPlayer.uniqueId, referrerUUID).thenAccept { success ->
                ZenScheduler.runSync {
                    if (!referredPlayer.isOnline) return@runSync

                    if (!success) {
                        configService.sendMessage(referredPlayer, "referral-already-claimed")
                        return@runSync
                    }

                    val referrerOffline = Bukkit.getOfflinePlayer(referrerUUID)
                    val referrerName = referrerOffline.name ?: "Unknown"

                    // Recompensas para el referido
                    val referredCmds = referralsConfig.getStringList("referred-rewards.commands")
                    for (cmd in referredCmds) {
                        val processed = cmd.replace("%player%", referredPlayer.name)
                        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
                    }

                    // Recompensas para el referente
                    val isReferrerOnline = referrerPlayer != null && referrerPlayer.isOnline
                    if (isReferrerOnline) {
                        val referrerCmds = referralsConfig.getStringList("referrer-rewards.commands")
                        for (cmd in referrerCmds) {
                            val processed = cmd.replace("%player%", referrerName).replace("%referred%", referredPlayer.name)
                            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
                        }
                        effectsService.playSound(referrerPlayer, "success")
                    } else {
                        val referrerCmds = referralsConfig.getStringList("referrer-rewards.commands")
                        for (cmd in referrerCmds) {
                            val rawCmd = cmd.replace("%referred%", referredPlayer.name)
                            database.addPendingReward(referrerUUID, "Referral from ${referredPlayer.name}", rawCmd)
                        }
                    }

                    configService.sendMessage(referredPlayer, "referral-claimed", "{player}" to referrerName)
                    effectsService.playClaimEffects(referredPlayer, "Referral claim")
                }
            }
        }
    }

    fun claimMilestone(player: Player, milestoneCount: Int) {
        val data = playerDataManager.getPlayerData(player.uniqueId)
        val cooldownKey = "referral_milestone_$milestoneCount"

        if (data.getCooldown(cooldownKey) == -1L) {
            configService.sendMessage(player, "referral-milestone-already")
            effectsService.playSound(player, "fail")
            return
        }

        database.getReferralCount(player.uniqueId).thenAccept { count ->
            ZenScheduler.runSync {
                if (!player.isOnline) return@runSync

                if (count < milestoneCount) {
                    configService.sendMessage(
                        player,
                        "referral-milestone-not-enough",
                        "{needed}" to milestoneCount.toString(),
                        "{current}" to count.toString()
                    )
                    effectsService.playSound(player, "fail")
                    return@runSync
                }

                val milestoneSec = referralsConfig.getConfigurationSection("milestones.$milestoneCount") ?: return@runSync
                val commands = milestoneSec.getStringList("commands")

                for (cmd in commands) {
                    val processed = cmd.replace("%player%", player.name)
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed)
                }

                data.setCooldown(cooldownKey, -1L)
                database.saveCooldown(player.uniqueId, cooldownKey, -1L)

                configService.sendMessage(player, "referral-milestone-claimed", "{count}" to milestoneCount.toString())
                effectsService.playClaimEffects(player, "$milestoneCount Invites Milestone")
            }
        }
    }

    fun getReferralCode(uuid: UUID): String? = uuidToCode[uuid]
}
