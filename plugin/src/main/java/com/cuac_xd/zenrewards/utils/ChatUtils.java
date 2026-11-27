package com.cuac_xd.zenrewards.utils;

import org.bukkit.ChatColor;

import java.awt.Color;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatUtils {

    // Matches &#RRGGBB format
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final boolean SUPPORTS_HEX = checkHexSupport();

    private static boolean checkHexSupport() {
        try {
            Class<?> bungeeChatColor = Class.forName("net.md_5.bungee.api.ChatColor");
            bungeeChatColor.getMethod("of", String.class);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static String colorize(String message) {
        if (message == null) return "";

        Matcher matcher = HEX_PATTERN.matcher(message);
        StringBuffer buffer = new StringBuffer();
        while (matcher.find()) {
            String hex = matcher.group(1);
            if (SUPPORTS_HEX) {
                StringBuilder replacement = new StringBuilder("§x");
                for (char c : hex.toCharArray()) {
                    replacement.append('§').append(c);
                }
                matcher.appendReplacement(buffer, replacement.toString());
            } else {
                ChatColor closest = getClosestLegacyColor(hex);
                matcher.appendReplacement(buffer, closest.toString());
            }
        }
        matcher.appendTail(buffer);

        // Then, translate standard & color codes
        return ChatColor.translateAlternateColorCodes('&', buffer.toString());
    }

    private static final ChatColor[] LEGACY_COLORS = {
            ChatColor.BLACK, ChatColor.DARK_BLUE, ChatColor.DARK_GREEN, ChatColor.DARK_AQUA,
            ChatColor.DARK_RED, ChatColor.DARK_PURPLE, ChatColor.GOLD, ChatColor.GRAY,
            ChatColor.DARK_GRAY, ChatColor.BLUE, ChatColor.GREEN, ChatColor.AQUA,
            ChatColor.RED, ChatColor.LIGHT_PURPLE, ChatColor.YELLOW, ChatColor.WHITE
    };

    private static final Color[] LEGACY_RGB = {
            new Color(0, 0, 0),       // 0: BLACK
            new Color(0, 0, 170),     // 1: DARK_BLUE
            new Color(0, 170, 0),     // 2: DARK_GREEN
            new Color(0, 170, 170),   // 3: DARK_AQUA
            new Color(170, 0, 0),     // 4: DARK_RED
            new Color(170, 0, 170),   // 5: DARK_PURPLE
            new Color(255, 170, 0),   // 6: GOLD
            new Color(170, 170, 170), // 7: GRAY
            new Color(85, 85, 85),    // 8: DARK_GRAY
            new Color(85, 85, 255),   // 9: BLUE
            new Color(85, 255, 85),   // a: GREEN
            new Color(85, 255, 255),  // b: AQUA
            new Color(255, 85, 85),   // c: RED
            new Color(255, 85, 255),  // d: LIGHT_PURPLE
            new Color(255, 255, 85),  // e: YELLOW
            new Color(255, 255, 255)  // f: WHITE
    };

    private static ChatColor getClosestLegacyColor(String hex) {
        try {
            int r = Integer.parseInt(hex.substring(0, 2), 16);
            int g = Integer.parseInt(hex.substring(2, 4), 16);
            int b = Integer.parseInt(hex.substring(4, 6), 16);

            int closestIndex = 0;
            double minDistance = Double.MAX_VALUE;

            for (int i = 0; i < LEGACY_RGB.length; i++) {
                Color c = LEGACY_RGB[i];
                double distance = Math.pow(r - c.getRed(), 2) +
                                  Math.pow(g - c.getGreen(), 2) +
                                  Math.pow(b - c.getBlue(), 2);
                if (distance < minDistance) {
                    minDistance = distance;
                    closestIndex = i;
                }
            }
            return LEGACY_COLORS[closestIndex];
        } catch (Exception e) {
            return ChatColor.WHITE;
        }
    }
}