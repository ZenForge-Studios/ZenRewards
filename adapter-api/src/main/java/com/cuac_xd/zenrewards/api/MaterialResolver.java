package com.cuac_xd.zenrewards.api;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.Locale;

public final class MaterialResolver {

    private static final boolean MODERN_SERVER = Material.matchMaterial("PLAYER_HEAD") != null;

    private MaterialResolver() {
    }

    public static ItemStack createItemStack(String material, byte data) {
        ResolvedMaterial resolved = resolve(material, data);
        ItemStack item = new ItemStack(resolved.material);

        if (resolved.data != 0) {
            try {
                item.setDurability(resolved.data);
            } catch (Throwable ignored) {
            }
        }

        return item;
    }

    private static ResolvedMaterial resolve(String material, byte data) {
        String normalized = material == null ? "STONE" : material.trim().toUpperCase(Locale.ROOT);
        String baseName = normalized;
        byte parsedData = data;

        int separatorIndex = normalized.indexOf(':');
        if (separatorIndex >= 0) {
            baseName = normalized.substring(0, separatorIndex);
            try {
                parsedData = Byte.parseByte(normalized.substring(separatorIndex + 1));
            } catch (NumberFormatException ignored) {
            }
        }

        if (MODERN_SERVER) {
            Material modernMaterial = lookup(toModernName(baseName, parsedData));
            if (modernMaterial != null) {
                return new ResolvedMaterial(modernMaterial, (byte) 0);
            }
        }

        Material directMaterial = lookup(baseName);
        if (directMaterial != null && !isLegacySensitive(baseName)) {
            return new ResolvedMaterial(directMaterial, parsedData);
        }

        String legacyName = toLegacyName(baseName);
        Material legacyMaterial = lookup(legacyName);
        if (legacyMaterial != null) {
            return new ResolvedMaterial(legacyMaterial, toLegacyData(baseName, parsedData));
        }

        if (directMaterial != null) {
            return new ResolvedMaterial(directMaterial, parsedData);
        }

        return new ResolvedMaterial(Material.STONE, (byte) 0);
    }

    private static Material lookup(String material) {
        if (material == null || material.isEmpty()) {
            return null;
        }

        Material match = Material.matchMaterial(material);
        if (match != null) {
            return match;
        }

        try {
            return Material.valueOf(material);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static boolean isLegacySensitive(String material) {
        return "STAINED_GLASS_PANE".equals(material)
                || "SKULL_ITEM".equals(material)
                || "WATCH".equals(material)
                || "BOOK_AND_QUILL".equals(material)
                || "WOOL".equals(material);
    }

    private static String toModernName(String material, byte data) {
        switch (material) {
            case "WATCH":
                return "CLOCK";
            case "BOOK_AND_QUILL":
                return "WRITABLE_BOOK";
            case "SKULL_ITEM":
                return "PLAYER_HEAD";
            case "STAINED_GLASS_PANE":
                return stainedGlassModernName(data);
            case "WOOL":
                return woolModernName(data);
            default:
                return material;
        }
    }

    private static String toLegacyName(String material) {
        switch (material) {
            case "CLOCK":
                return "WATCH";
            case "WRITABLE_BOOK":
                return "BOOK_AND_QUILL";
            case "PLAYER_HEAD":
                return "SKULL_ITEM";
            case "EXPERIENCE_BOTTLE":
                return "EXP_BOTTLE";
            case "GUNPOWDER":
                return "SULPHUR";
            case "LEAD":
                return "LEASH";
            case "GOLDEN_SWORD":
                return "GOLD_SWORD";
            case "GOLDEN_PICKAXE":
                return "GOLD_PICKAXE";
            case "GOLDEN_AXE":
                return "GOLD_AXE";
            case "GOLDEN_SHOVEL":
                return "GOLD_SPADE";
            case "GOLDEN_HOE":
                return "GOLD_HOE";
            case "GOLDEN_HELMET":
                return "GOLD_HELMET";
            case "GOLDEN_CHESTPLATE":
                return "GOLD_CHESTPLATE";
            case "GOLDEN_LEGGINGS":
                return "GOLD_LEGGINGS";
            case "GOLDEN_BOOTS":
                return "GOLD_BOOTS";
            case "WOODEN_SWORD":
                return "WOOD_SWORD";
            case "WOODEN_PICKAXE":
                return "WOOD_PICKAXE";
            case "WOODEN_AXE":
                return "WOOD_AXE";
            case "WOODEN_SHOVEL":
                return "WOOD_SPADE";
            case "WOODEN_HOE":
                return "WOOD_HOE";
            case "STONE_SHOVEL":
                return "STONE_SPADE";
            case "IRON_SHOVEL":
                return "IRON_SPADE";
            case "DIAMOND_SHOVEL":
                return "DIAMOND_SPADE";
            case "BLACK_STAINED_GLASS_PANE":
            case "GRAY_STAINED_GLASS_PANE":
            case "LIGHT_GRAY_STAINED_GLASS_PANE":
            case "WHITE_STAINED_GLASS_PANE":
            case "RED_STAINED_GLASS_PANE":
            case "LIME_STAINED_GLASS_PANE":
            case "YELLOW_STAINED_GLASS_PANE":
            case "GREEN_STAINED_GLASS_PANE":
            case "ORANGE_STAINED_GLASS_PANE":
            case "BLUE_STAINED_GLASS_PANE":
            case "PURPLE_STAINED_GLASS_PANE":
            case "PINK_STAINED_GLASS_PANE":
                return "STAINED_GLASS_PANE";
            case "WHITE_WOOL":
            case "ORANGE_WOOL":
            case "MAGENTA_WOOL":
            case "LIGHT_BLUE_WOOL":
            case "YELLOW_WOOL":
            case "LIME_WOOL":
            case "PINK_WOOL":
            case "GRAY_WOOL":
            case "LIGHT_GRAY_WOOL":
            case "CYAN_WOOL":
            case "PURPLE_WOOL":
            case "BLUE_WOOL":
            case "BROWN_WOOL":
            case "GREEN_WOOL":
            case "RED_WOOL":
            case "BLACK_WOOL":
                return "WOOL";
            default:
                return material;
        }
    }

    private static byte toLegacyData(String material, byte data) {
        switch (material) {
            case "PLAYER_HEAD":
                return 3;
            case "SKULL_ITEM":
                return data == 0 ? 3 : data;
            case "BLACK_STAINED_GLASS_PANE":
                return 15;
            case "GRAY_STAINED_GLASS_PANE":
                return 7;
            case "LIGHT_GRAY_STAINED_GLASS_PANE":
                return 8;
            case "WHITE_STAINED_GLASS_PANE":
                return 0;
            case "RED_STAINED_GLASS_PANE":
                return 14;
            case "LIME_STAINED_GLASS_PANE":
                return 5;
            case "YELLOW_STAINED_GLASS_PANE":
                return 4;
            case "GREEN_STAINED_GLASS_PANE":
                return 13;
            case "ORANGE_STAINED_GLASS_PANE":
                return 1;
            case "BLUE_STAINED_GLASS_PANE":
                return 11;
            case "PURPLE_STAINED_GLASS_PANE":
                return 10;
            case "PINK_STAINED_GLASS_PANE":
                return 6;
            case "WHITE_WOOL":
                return 0;
            case "ORANGE_WOOL":
                return 1;
            case "MAGENTA_WOOL":
                return 2;
            case "LIGHT_BLUE_WOOL":
                return 3;
            case "YELLOW_WOOL":
                return 4;
            case "LIME_WOOL":
                return 5;
            case "PINK_WOOL":
                return 6;
            case "GRAY_WOOL":
                return 7;
            case "LIGHT_GRAY_WOOL":
                return 8;
            case "CYAN_WOOL":
                return 9;
            case "PURPLE_WOOL":
                return 10;
            case "BLUE_WOOL":
                return 11;
            case "BROWN_WOOL":
                return 12;
            case "GREEN_WOOL":
                return 13;
            case "RED_WOOL":
                return 14;
            case "BLACK_WOOL":
                return 15;
            default:
                return data;
        }
    }

    private static String stainedGlassModernName(byte data) {
        switch (data) {
            case 1:
                return "ORANGE_STAINED_GLASS_PANE";
            case 2:
                return "MAGENTA_STAINED_GLASS_PANE";
            case 3:
                return "LIGHT_BLUE_STAINED_GLASS_PANE";
            case 4:
                return "YELLOW_STAINED_GLASS_PANE";
            case 5:
                return "LIME_STAINED_GLASS_PANE";
            case 6:
                return "PINK_STAINED_GLASS_PANE";
            case 7:
                return "GRAY_STAINED_GLASS_PANE";
            case 8:
                return "LIGHT_GRAY_STAINED_GLASS_PANE";
            case 9:
                return "CYAN_STAINED_GLASS_PANE";
            case 10:
                return "PURPLE_STAINED_GLASS_PANE";
            case 11:
                return "BLUE_STAINED_GLASS_PANE";
            case 12:
                return "BROWN_STAINED_GLASS_PANE";
            case 13:
                return "GREEN_STAINED_GLASS_PANE";
            case 14:
                return "RED_STAINED_GLASS_PANE";
            case 15:
                return "BLACK_STAINED_GLASS_PANE";
            default:
                return "WHITE_STAINED_GLASS_PANE";
        }
    }

    private static String woolModernName(byte data) {
        switch (data) {
            case 1:
                return "ORANGE_WOOL";
            case 2:
                return "MAGENTA_WOOL";
            case 3:
                return "LIGHT_BLUE_WOOL";
            case 4:
                return "YELLOW_WOOL";
            case 5:
                return "LIME_WOOL";
            case 6:
                return "PINK_WOOL";
            case 7:
                return "GRAY_WOOL";
            case 8:
                return "LIGHT_GRAY_WOOL";
            case 9:
                return "CYAN_WOOL";
            case 10:
                return "PURPLE_WOOL";
            case 11:
                return "BLUE_WOOL";
            case 12:
                return "BROWN_WOOL";
            case 13:
                return "GREEN_WOOL";
            case 14:
                return "RED_WOOL";
            case 15:
                return "BLACK_WOOL";
            default:
                return "WHITE_WOOL";
        }
    }

    private static final class ResolvedMaterial {
        private final Material material;
        private final byte data;

        private ResolvedMaterial(Material material, byte data) {
            this.material = material;
            this.data = data;
        }
    }
}
