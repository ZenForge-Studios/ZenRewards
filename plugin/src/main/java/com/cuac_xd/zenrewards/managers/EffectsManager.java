package com.cuac_xd.zenrewards.managers;

import com.cuac_xd.zenrewards.ZenRewards;
import com.cuac_xd.zenrewards.utils.ChatUtils;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.metadata.FixedMetadataValue;

import java.util.Random;

public class EffectsManager {

    private final ZenRewards plugin;
    private final Random random = new Random();

    public EffectsManager(ZenRewards plugin) {
        this.plugin = plugin;
    }

    public void playClaimEffects(Player player, String rewardTitle) {
        FileConfiguration config = plugin.getConfigManager().getMainConfig();

        // 1. Play styled ActionBar notification
        if (config.getBoolean("effects.actionbar.enabled", true)) {
            String actionbarMsg = config.getString("effects.actionbar.message", "&a&l✔ &7Claimed reward: &e&l%reward%");
            actionbarMsg = actionbarMsg.replace("%reward%", rewardTitle);
            sendActionBar(player, ChatUtils.colorize(actionbarMsg));
        }

        // 2. Play styled Screen Title
        if (config.getBoolean("effects.title.enabled", true)) {
            String title = config.getString("effects.title.title", "&a&lREWARD CLAIMED!");
            String subtitle = config.getString("effects.title.subtitle", "&e%reward%");
            int fadeIn = config.getInt("effects.title.fade-in", 10);
            int stay = config.getInt("effects.title.stay", 40);
            int fadeOut = config.getInt("effects.title.fade-out", 10);

            title = title.replace("%reward%", rewardTitle);
            subtitle = subtitle.replace("%reward%", rewardTitle);

            sendTitle(player, ChatUtils.colorize(title), ChatUtils.colorize(subtitle), fadeIn, stay, fadeOut);
        }

        // 3. Spawn Fireworks
        if (config.getBoolean("effects.firework.enabled", true)) {
            spawnFirework(player.getLocation());
        }

        // 4. Play standard modern particles
        if (config.getBoolean("effects.particles.enabled", true)) {
            spawnHappyParticles(player);
        }

        // 5. Play Sound
        plugin.getConfigManager().playSound(player, "success");
    }

    private void sendActionBar(Player player, String message) {
        try {
            Class<?> chatMessageTypeClass = Class.forName("net.md_5.bungee.api.ChatMessageType");
            Object enumActionBar = chatMessageTypeClass.getField("ACTION_BAR").get(null);
            
            Class<?> textComponentClass = Class.forName("net.md_5.bungee.api.chat.TextComponent");
            Object component = textComponentClass.getMethod("fromLegacyText", String.class).invoke(null, message);
            
            Object spigot = player.getClass().getMethod("spigot").invoke(player);
            spigot.getClass().getMethod("sendMessage", chatMessageTypeClass, Class.forName("[Lnet.md_5.bungee.api.chat.BaseComponent;"))
                  .invoke(spigot, enumActionBar, component);
        } catch (Throwable t) {
            try {
                String nmsVersion = org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
                Class<?> chatSerializer = Class.forName("net.minecraft.server." + nmsVersion + ".IChatBaseComponent$ChatSerializer");
                Class<?> chatComponent = Class.forName("net.minecraft.server." + nmsVersion + ".IChatBaseComponent");
                Class<?> packetPlayOutChat = Class.forName("net.minecraft.server." + nmsVersion + ".PacketPlayOutChat");
                
                String escaped = message.replace("\"", "\\\"");
                String json = "{\"text\": \"" + escaped + "\"}";
                Object serialized = chatSerializer.getMethod("a", String.class).invoke(null, json);
                Object packet = packetPlayOutChat.getConstructor(chatComponent, byte.class).newInstance(serialized, (byte) 2);
                
                Object handle = player.getClass().getMethod("getHandle").invoke(player);
                Object playerConnection = handle.getClass().getField("playerConnection").get(handle);
                Class<?> packetClass = Class.forName("net.minecraft.server." + nmsVersion + ".Packet");
                playerConnection.getClass().getMethod("sendPacket", packetClass).invoke(playerConnection, packet);
            } catch (Throwable ex) {
                player.sendMessage(message);
            }
        }
    }

    private void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        try {
            player.getClass().getMethod("sendTitle", String.class, String.class, int.class, int.class, int.class)
                  .invoke(player, title, subtitle, fadeIn, stay, fadeOut);
        } catch (Throwable t) {
            try {
                String nmsVersion = org.bukkit.Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
                Class<?> chatSerializer = Class.forName("net.minecraft.server." + nmsVersion + ".IChatBaseComponent$ChatSerializer");
                Class<?> chatComponent = Class.forName("net.minecraft.server." + nmsVersion + ".IChatBaseComponent");
                Class<?> packetPlayOutTitle = Class.forName("net.minecraft.server." + nmsVersion + ".PacketPlayOutTitle");
                Class<?> enumTitleAction = Class.forName("net.minecraft.server." + nmsVersion + ".PacketPlayOutTitle$EnumTitleAction");
                
                Object enumTitle = enumTitleAction.getField("TITLE").get(null);
                Object enumSubtitle = enumTitleAction.getField("SUBTITLE").get(null);
                
                String escapedTitle = title.replace("\"", "\\\"");
                String escapedSubtitle = subtitle.replace("\"", "\\\"");
                Object titleComponent = chatSerializer.getMethod("a", String.class).invoke(null, "{\"text\": \"" + escapedTitle + "\"}");
                Object subtitleComponent = chatSerializer.getMethod("a", String.class).invoke(null, "{\"text\": \"" + escapedSubtitle + "\"}");
                
                Object titlePacket = packetPlayOutTitle.getConstructor(enumTitleAction, chatComponent, int.class, int.class, int.class)
                        .newInstance(enumTitle, titleComponent, fadeIn, stay, fadeOut);
                Object subtitlePacket = packetPlayOutTitle.getConstructor(enumTitleAction, chatComponent)
                        .newInstance(enumSubtitle, subtitleComponent);
                
                Object handle = player.getClass().getMethod("getHandle").invoke(player);
                Object playerConnection = handle.getClass().getField("playerConnection").get(handle);
                Class<?> packetClass = Class.forName("net.minecraft.server." + nmsVersion + ".Packet");
                
                playerConnection.getClass().getMethod("sendPacket", packetClass).invoke(playerConnection, titlePacket);
                playerConnection.getClass().getMethod("sendPacket", packetClass).invoke(playerConnection, subtitlePacket);
            } catch (Throwable ex) {
                player.sendMessage(title + " - " + subtitle);
            }
        }
    }

    private void spawnFirework(Location loc) {
        try {
            Firework fw = loc.getWorld().spawn(loc, Firework.class);
            FireworkMeta meta = fw.getFireworkMeta();

            FireworkEffect effect = FireworkEffect.builder()
                    .with(FireworkEffect.Type.BALL_LARGE)
                    .withColor(getRandomColor(), getRandomColor())
                    .withFade(Color.WHITE)
                    .trail(true)
                    .flicker(true)
                    .build();

            meta.addEffect(effect);
            meta.setPower(0); // Instantly explode near player
            fw.setFireworkMeta(meta);

            // Add metadata to identify as plugin firework to prevent damage (if using custom listeners)
            fw.setMetadata("zenrewards_fw", new FixedMetadataValue(plugin, true));
        } catch (Throwable ignored) {}
    }

    private void spawnHappyParticles(Player player) {
        try {
            Location loc = player.getLocation().add(0, 1, 0);
            Class<?> particleClass = Class.forName("org.bukkit.Particle");
            Object enumParticle = particleClass.getField("VILLAGER_HAPPY").get(null);
            
            player.getWorld().getClass().getMethod("spawnParticle", particleClass, Location.class, int.class, double.class, double.class, double.class, double.class)
                  .invoke(player.getWorld(), enumParticle, loc, 25, 0.5, 0.5, 0.5, 0.1);
        } catch (Throwable ignored) {
            try {
                org.bukkit.Effect effect = org.bukkit.Effect.valueOf("HAPPY_VILLAGER");
                player.playEffect(player.getLocation().add(0, 1, 0), effect, 0);
            } catch (Throwable ignored2) {}
        }
    }

    private Color getRandomColor() {
        Color[] colors = {Color.RED, Color.GREEN, Color.BLUE, Color.ORANGE, Color.YELLOW, Color.AQUA, Color.PURPLE};
        return colors[random.nextInt(colors.length)];
    }
}
