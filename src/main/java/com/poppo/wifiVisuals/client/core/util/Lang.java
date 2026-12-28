package com.poppo.wifiVisuals.client.core.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.Wifi;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.text.Text;
import net.minecraft.text.MutableText;

@Environment(EnvType.CLIENT)
public final class Lang {
   private static String preference = "auto";
   private static Map<String, String> translations = Map.of();

   private Lang() {
   }

   public static String preference() {
      return preference;
   }

   public static boolean polish() {
      return "pl".equals(get("wifi.ui.locale"));
   }

   public static void choose(boolean polish) {
      load(polish ? "pl_pl" : "en_us");
      Wifi.markDirty();
      Wifi.saveNow();
   }

   public static void load(String code) {
      if (!preference.equals(code)) {
         translations = Map.of();
         preference = "auto";
         if ("pl_pl".equals(code) || "en_us".equals(code)) {
            String id = "move-visuals";
            String path = "assets/" + id + "/lang/" + code + ".json";

            try {
               Path file = (Path)FabricLoader.getInstance().getModContainer(id).flatMap(mod -> mod.findPath(path)).orElseThrow();
               HashMap<String, String> dict = new HashMap();
               JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                  .getAsJsonObject()
                  .entrySet()
                  .forEach(ex -> dict.put((String)ex.getKey(), ((JsonElement)ex.getValue()).getAsString()));
               translations = Map.copyOf(dict);
               preference = code;
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.warn("Could not load {}, following Minecraft language", path, e);
            }
         }
      }
   }

   public static String get(String key) {
      String value = (String)translations.get(key);
      if (value != null) {
         return value;
      } else {
         return I18n.hasTranslation(key) ? I18n.translate(key, new Object[0]) : fallback(key);
      }
   }

   public static String get(String key, Object... args) {
      if (args.length == 0) {
         return get(key);
      } else {
         String value = (String)translations.get(key);
         if (value != null) {
            return String.format(Locale.ROOT, value, args);
         } else {
            return I18n.hasTranslation(key) ? I18n.translate(key, args) : fallback(key);
         }
      }
   }

   public static MutableText text(String key, Object... args) {
      if (!translations.containsKey(key)) {
         return Text.translatable(key, args);
      }

      for (int i = 0; i < args.length; i++) {
         if (args[i] instanceof Text t) {
            args[i] = t.getString();
         }
      }

      return Text.literal(get(key, args));
   }

   public static String getOr(String key, String fallback) {
      return has(key) ? get(key) : fallback;
   }

   public static boolean has(String key) {
      return translations.containsKey(key) || I18n.hasTranslation(key);
   }

   private static String fallback(String key) {
      String last = key.substring(key.lastIndexOf(46) + 1);
      StringBuilder sb = new StringBuilder();
      boolean up = true;

      for (char c : last.toCharArray()) {
         if (c == '_') {
            sb.append(' ');
            up = true;
         } else {
            sb.append(up ? Character.toUpperCase(c) : c);
            up = false;
         }
      }

      return sb.toString();
   }
}
