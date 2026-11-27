package com.cuac_xd.zenrewards.managers;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.cuac_xd.zenrewards.ZenRewards;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public class DiscordWebhookManager {

    private final ZenRewards plugin;

    public DiscordWebhookManager(ZenRewards plugin) {
        this.plugin = plugin;
    }

    public void sendEventWebhook(String eventType, Map<String, String> placeholders) {
        FileConfiguration config = plugin.getConfigManager().getWebhooksConfig();
        if (config == null || !config.getBoolean("enabled", false)) {
            return;
        }

        String webhookUrl = config.getString("webhook-url");
        if (webhookUrl == null || webhookUrl.isEmpty() || webhookUrl.contains("your-webhook-url")) {
            return;
        }

        ConfigurationSection embedSec = config.getConfigurationSection("embeds." + eventType);
        if (embedSec == null) {
            return;
        }

        // Construir JSON de Discord de forma asíncrona
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                JsonObject json = new JsonObject();
                JsonArray embeds = new JsonArray();
                JsonObject embed = new JsonObject();

                // Title
                String title = embedSec.getString("title", "");
                title = replacePlaceholders(title, placeholders);
                if (!title.isEmpty()) embed.addProperty("title", title);

                // Description
                String desc = embedSec.getString("description", "");
                desc = replacePlaceholders(desc, placeholders);
                if (!desc.isEmpty()) embed.addProperty("description", desc);

                // Color (Decimal)
                String colorHex = embedSec.getString("color", "#7289DA").replace("#", "");
                try {
                    int colorDec = Integer.parseInt(colorHex, 16);
                    embed.addProperty("color", colorDec);
                } catch (NumberFormatException ignored) {}

                // Thumbnail
                String thumbUrl = embedSec.getString("thumbnail", "");
                thumbUrl = replacePlaceholders(thumbUrl, placeholders);
                if (!thumbUrl.isEmpty()) {
                    JsonObject thumbObj = new JsonObject();
                    thumbObj.addProperty("url", thumbUrl);
                    embed.add("thumbnail", thumbObj);
                }

                // Fields
                List<?> fieldsList = embedSec.getList("fields");
                if (fieldsList != null) {
                    JsonArray fieldsArray = new JsonArray();
                    for (Object fieldObj : fieldsList) {
                        if (fieldObj instanceof Map) {
                            Map<?, ?> fieldMap = (Map<?, ?>) fieldObj;
                            JsonObject field = new JsonObject();
                            String name = replacePlaceholders(String.valueOf(fieldMap.get("name")), placeholders);
                            String value = replacePlaceholders(String.valueOf(fieldMap.get("value")), placeholders);
                            boolean inline = fieldMap.containsKey("inline") && Boolean.parseBoolean(String.valueOf(fieldMap.get("inline")));

                            field.addProperty("name", name);
                            field.addProperty("value", value);
                            field.addProperty("inline", inline);
                            fieldsArray.add(field);
                        }
                    }
                    if (fieldsArray.size() > 0) {
                        embed.add("fields", fieldsArray);
                    }
                }

                // Footer
                ConfigurationSection footerSec = embedSec.getConfigurationSection("footer");
                if (footerSec != null) {
                    JsonObject footerObj = new JsonObject();
                    String text = replacePlaceholders(footerSec.getString("text", ""), placeholders);
                    String icon = replacePlaceholders(footerSec.getString("icon-url", ""), placeholders);
                    if (!text.isEmpty()) {
                        footerObj.addProperty("text", text);
                        if (!icon.isEmpty()) footerObj.addProperty("icon_url", icon);
                        embed.add("footer", footerObj);
                    }
                }

                embeds.add(embed);
                json.add("embeds", embeds);

                // Enviar petición POST
                URL url = new URL(webhookUrl);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);

                try (OutputStream os = conn.getOutputStream()) {
                    byte[] input = json.toString().getBytes(StandardCharsets.UTF_8);
                    os.write(input, 0, input.length);
                }

                int responseCode = conn.getResponseCode();
                if (responseCode < 200 || responseCode >= 300) {
                    plugin.getLogger().warning("Discord webhook returned response code: " + responseCode);
                }
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to send Discord webhook event: " + eventType);
                e.printStackTrace();
            }
        });
    }

    private String replacePlaceholders(String text, Map<String, String> placeholders) {
        if (text == null) return "";
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            text = text.replace(entry.getKey(), entry.getValue());
        }
        return text;
    }
}
