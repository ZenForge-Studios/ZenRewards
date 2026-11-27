package com.cuac_xd.zenrewards.service

import com.cuac_xd.zencore.notify.ZenNotification
import com.cuac_xd.zencore.util.AdventureUtil
import org.bukkit.Color
import org.bukkit.FireworkEffect
import org.bukkit.Location
import org.bukkit.Particle
import org.bukkit.entity.Firework
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.metadata.FixedMetadataValue
import org.bukkit.plugin.Plugin
import java.util.Random

class EffectsService(
    private val plugin: Plugin,
    private val configService: ConfigurationService
) : Listener {

    private val random = Random()

    init {
        plugin.server.pluginManager.registerEvents(this, plugin)
    }

    /**
     * Anula por completo cualquier daño provocado por los fuegos artificiales generados por ZenRewards.
     * Esto soluciona la vulnerabilidad donde los fuegos artificiales herían o mataban jugadores en supervivencia.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    fun onFireworkDamage(event: EntityDamageByEntityEvent) {
        val damager = event.damager
        if (damager is Firework && damager.hasMetadata("zenrewards_fw")) {
            event.isCancelled = true
        }
    }

    fun playClaimEffects(player: Player, rewardTitle: String) {
        val config = configService.mainConfig.config

        // 1. ActionBar
        if (config.getBoolean("effects.actionbar.enabled", true)) {
            val raw = config.getString("effects.actionbar.message", "&a&l✔ &7Claimed reward: &e&l%reward%") ?: ""
            val formatted = raw.replace("%reward%", rewardTitle)
            AdventureUtil.sendActionbar(player, formatted)
        }

        // 2. Title / Subtitle
        if (config.getBoolean("effects.title.enabled", true)) {
            val titleRaw = config.getString("effects.title.title", "&a&lREWARD CLAIMED!") ?: ""
            val subRaw = config.getString("effects.title.subtitle", "&e%reward%") ?: ""
            val fadeIn = config.getInt("effects.title.fade-in", 10)
            val stay = config.getInt("effects.title.stay", 40)
            val fadeOut = config.getInt("effects.title.fade-out", 10)

            val title = titleRaw.replace("%reward%", rewardTitle)
            val subtitle = subRaw.replace("%reward%", rewardTitle)

            AdventureUtil.sendTitle(player, title, subtitle, fadeIn, stay, fadeOut)
        }

        // 3. Fireworks
        if (config.getBoolean("effects.firework.enabled", true)) {
            spawnFirework(player.location)
        }

        // 4. Particles
        if (config.getBoolean("effects.particles.enabled", true)) {
            spawnParticles(player)
        }

        // 5. Sound
        playSound(player, "success")
    }

    private fun spawnFirework(loc: Location) {
        runCatching {
            val world = loc.world ?: return
            val fw = world.spawn(loc, Firework::class.java)
            val meta = fw.fireworkMeta

            val effect = FireworkEffect.builder()
                .with(FireworkEffect.Type.BALL_LARGE)
                .withColor(getRandomColor(), getRandomColor())
                .withFade(Color.WHITE)
                .trail(true)
                .flicker(true)
                .build()

            meta.addEffect(effect)
            meta.power = 0
            fw.fireworkMeta = meta

            // Metadata rastreada para cancelar daño en el listener
            fw.setMetadata("zenrewards_fw", FixedMetadataValue(plugin, true))
        }
    }

    private fun spawnParticles(player: Player) {
        runCatching {
            val loc = player.location.add(0.0, 1.0, 0.0)
            val particle = runCatching { Particle.valueOf("HAPPY_VILLAGER") }
                .getOrElse { Particle.valueOf("VILLAGER_HAPPY") }
            player.world.spawnParticle(particle, loc, 25, 0.5, 0.5, 0.5, 0.1)
        }
    }

    fun playSound(player: Player, soundKey: String) {
        val soundConf = configService.mainConfig.config.getString("sounds.$soundKey") ?: return
        val parts = soundConf.split(":")
        val name = parts.getOrNull(0) ?: return
        val volume = parts.getOrNull(1)?.toFloatOrNull() ?: 1.0f
        val pitch = parts.getOrNull(2)?.toFloatOrNull() ?: 1.0f

        ZenNotification.send(
            player = player,
            soundName = name,
            volume = volume,
            pitch = pitch
        )
    }

    private fun getRandomColor(): Color {
        val colors = arrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.ORANGE, Color.YELLOW, Color.AQUA, Color.PURPLE)
        return colors[random.nextInt(colors.size)]
    }
}
