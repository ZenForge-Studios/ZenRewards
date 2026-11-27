package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.config.ZenConfig
import com.cuac_xd.zencore.integration.IntegrationHub
import com.cuac_xd.zencore.util.AdventureUtil
import org.bukkit.command.CommandSender
import org.bukkit.configuration.file.FileConfiguration
import org.bukkit.configuration.file.YamlConfiguration
import org.bukkit.entity.Player
import org.bukkit.plugin.Plugin
import java.io.File
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

class ConfigurationService(
    private val plugin: Plugin
) {
    lateinit var mainConfig: ZenConfig
        private set
    lateinit var messagesConfig: YamlConfiguration
        private set

    init {
        loadConfigs()
    }

    fun loadConfigs() {
        val configFile = File(plugin.dataFolder, "config.yml")
        mainConfig = ZenConfig(configFile) {
            plugin.getResource("config.yml")
        }

        val msgFile = File(plugin.dataFolder, "messages.yml")
        if (!msgFile.exists()) {
            msgFile.parentFile?.mkdirs()
            plugin.saveResource("messages.yml", false)
        }
        messagesConfig = YamlConfiguration.loadConfiguration(msgFile)

        // Merge defaults
        plugin.getResource("messages.yml")?.use { stream ->
            val def = YamlConfiguration.loadConfiguration(InputStreamReader(stream, StandardCharsets.UTF_8))
            var changed = false
            for (key in def.getKeys(true)) {
                if (!messagesConfig.contains(key)) {
                    messagesConfig.set(key, def.get(key))
                    changed = true
                }
            }
            if (changed) {
                messagesConfig.save(msgFile)
            }
        }
    }

    fun reload() {
        mainConfig.reload()
        loadConfigs()
    }

    fun getPrefix(): String {
        return messagesConfig.getString("prefix", "&e&lZenRewards &8» &r") ?: "&e&lZenRewards &8» &r"
    }

    fun getMessage(key: String, def: String = "&cMessage not found: $key"): String {
        return messagesConfig.getString(key, def) ?: def
    }

    fun sendMessage(sender: CommandSender, key: String, vararg replacements: Pair<String, Any>) {
        val raw = if (key.equals("custom", ignoreCase = true)) {
            replacements.firstOrNull { it.first == "{message}" }?.second?.toString() ?: ""
        } else {
            getMessage(key)
        }

        var text = raw.replace("%prefix%", getPrefix())
        for ((placeholder, value) in replacements) {
            text = text.replace(placeholder, value.toString())
        }

        if (sender is Player) {
            text = IntegrationHub.setPlaceholders(sender, text)
        }

        sender.sendMessage(AdventureUtil.parse(text))
    }
}
