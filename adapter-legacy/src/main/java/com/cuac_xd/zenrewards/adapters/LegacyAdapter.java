package com.cuac_xd.zenrewards.adapters;

import com.cuac_xd.zenrewards.api.MaterialResolver;
import com.cuac_xd.zenrewards.api.VersionAdapter;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.lang.reflect.Field;
import java.util.UUID;

public class LegacyAdapter implements VersionAdapter {

    @Override
    public ItemStack createItemStack(String material, byte data) {
        return MaterialResolver.createItemStack(material, data);
    }

    @Override
    public void applyTexture(ItemMeta meta, String base64Texture) {
        if (!(meta instanceof SkullMeta) || base64Texture == null || base64Texture.isEmpty()) return;
        SkullMeta skullMeta = (SkullMeta) meta;
        try {
            GameProfile profile = new GameProfile(UUID.randomUUID(), null);
            profile.getProperties().put("textures", new Property("textures", base64Texture));
            Field profileField;
            try {
                profileField = skullMeta.getClass().getDeclaredField("profile");
            } catch (NoSuchFieldException e) {
                profileField = skullMeta.getClass().getSuperclass().getDeclaredField("profile");
            }
            profileField.setAccessible(true);
            profileField.set(skullMeta, profile);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
