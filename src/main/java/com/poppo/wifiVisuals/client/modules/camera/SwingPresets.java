package com.poppo.wifiVisuals.client.modules.camera;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.core.config.ConfigManager;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public final class SwingPresets {
   public static final String FORMAT = "move-visuals-swing";
   public static final int MAX_NAME = 32;
   private static final int MAX_BYTES = 16384;
   private static final int MAX_FILES = 200;

   private SwingPresets() {
   }

   public static Path folder() {
      return FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("swings");
   }

   public static List<SwingPresets.Preset> list() {
      List<SwingPresets.Preset> all = new ArrayList(builtIn());
      List<SwingPresets.Preset> own = new ArrayList();
      Path folder = folder();
      if (Files.isDirectory(folder, new LinkOption[0])) {
         try {
            DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json");

            try {
               for (Path file : files) {
                  if (own.size() >= 200) {
                     break;
                  }

                  try {
                     JsonObject data = read(file);
                     own.add(new SwingPresets.Preset("file:" + file.getFileName(), name(file), data, file));
                  } catch (IOException | RuntimeException var8) {
                  }
               }
            } catch (Throwable var9) {
               if (files != null) {
                  try {
                     files.close();
                  } catch (Throwable var7) {
                     var9.addSuppressed(var7);
                  }
               }

               throw var9;
            }

            if (files != null) {
               files.close();
            }
         } catch (IOException var10) {
         }
      }

      own.sort((a, b) -> a.name().compareToIgnoreCase(b.name()));
      all.addAll(own);
      return all;
   }

   public static SwingPresets.Preset save(String name, JsonObject data) throws IOException {
      String clean = cleanName(name);
      if (clean.isEmpty()) {
         throw new IOException("No name");
      }

      JsonObject copy = data.deepCopy();
      copy.addProperty("name", clean);
      Path file = folder().resolve(fileName(clean) + ".json");
      ConfigManager.write(file, copy.toString());
      return new SwingPresets.Preset("file:" + file.getFileName(), clean, copy, file);
   }

   public static SwingPresets.Preset importFile(Path source) throws IOException {
      JsonObject data = read(source);
      String name = cleanName(data.get("name") instanceof JsonPrimitive n && n.isString() ? n.getAsString() : "");
      if (name.isEmpty()) {
         name = cleanName(name(source));
      }

      if (name.isEmpty()) {
         name = "Swing";
      }

      String base = fileName(name);
      Path folder = folder();
      Files.createDirectories(folder, new FileAttribute[0]);

      for (int copy = 1; copy < 1000; copy++) {
         Path file = folder.resolve((copy == 1 ? base : base + " (" + copy + ")") + ".json");
         if (!Files.exists(file, new LinkOption[0])) {
            String label = copy == 1 ? name : name + " (" + copy + ")";
            data.addProperty("name", label);
            ConfigManager.write(file, data.toString());
            return new SwingPresets.Preset("file:" + file.getFileName(), label, data, file);
         }
      }

      throw new IOException("Too many copies");
   }

   public static boolean delete(SwingPresets.Preset preset) {
      if (preset.builtIn()) {
         return false;
      }

      try {
         return Files.deleteIfExists(preset.file());
      } catch (IOException e) {
         return false;
      }
   }

   static JsonObject read(Path file) throws IOException {
      if (Files.size(file) > 16384L) {
         throw new IOException("Too large");
      }

      String json = Files.readString(file, StandardCharsets.UTF_8);
      if (json.startsWith("\ufeff")) {
         json = json.substring(1);
      }

      if (JsonParser.parseString(json) instanceof JsonObject data
         && data.get("format") instanceof JsonPrimitive format
         && "move-visuals-swing".equals(format.getAsString())) {
         return data;
      } else {
         throw new IOException("Not a swing preset");
      }
   }

   private static String name(Path file) {
      String name = file.getFileName().toString();
      return name.toLowerCase(Locale.ROOT).endsWith(".json") ? name.substring(0, name.length() - 5) : name;
   }

   public static String cleanName(String text) {
      String plain = text == null ? "" : text.replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "").strip();
      return plain.length() > 32 ? plain.substring(0, 32).strip() : plain;
   }

   private static String fileName(String name) {
      String safe = name.replaceAll("[<>:\"/\\\\|?*]", "_").replaceAll("[. ]+$", "");
      if (safe.isEmpty() || safe.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?")) {
         safe = "_" + safe;
      }

      return safe;
   }

   private static List<SwingPresets.Preset> builtIn() {
      return List.of(
         preset(
            "chop",
            new float[]{0.3F, 0.0F, 0.2F, 1.0F},
            true,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.27F, 0.37F, -0.05F}, {28.0F, 41.0F, -26.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.51F, 0.17F, -0.13F}, {-70.0F, 47.0F, 39.0F}}
         ),
         preset(
            "slash",
            new float[]{0.3F, 0.0F, 0.2F, 1.0F},
            true,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.19F, 0.37F, -0.07F}, {31.0F, 38.0F, -33.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.67F, 0.29F, -0.15F}, {-101.0F, 42.0F, 60.0F}}
         ),
         preset(
            "stab",
            new float[]{0.4F, -0.35F, 0.2F, 1.0F},
            true,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.39F, 0.25F, -0.31F}, {5.0F, 23.0F, -7.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.48F, 0.38F, -0.43F}, {-49.0F, 21.0F, 14.0F}}
         ),
         preset(
            "spin",
            new float[]{0.45F, 0.0F, 0.4F, 1.0F},
            false,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.31F, 0.29F, -0.13F}, {24.0F, 49.0F, -41.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.31F, 0.29F, -0.13F}, {-336.0F, 49.0F, -41.0F}}
         ),
         preset(
            "bonk",
            new float[]{0.35F, 1.5F, 0.55F, 1.0F},
            true,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.31F, 0.2F, -0.07F}, {21.0F, 52.0F, -40.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.39F, 0.25F, -0.13F}, {-55.0F, 54.0F, 27.0F}}
         ),
         preset(
            "backhand",
            new float[]{0.35F, -0.2F, 0.2F, 1.0F},
            true,
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.57F, 0.39F, -0.11F}, {60.0F, -6.0F, 110.0F}},
            new float[][]{{0.07F, -0.09F, -0.03F}, {-0.11F, 0.4F, -0.11F}, {40.0F, 30.0F, 172.0F}}
         )
      );
   }

   private static SwingPresets.Preset preset(String id, float[] curve, boolean back, float[][] from, float[][] to) {
      JsonObject data = new JsonObject();
      data.addProperty("format", "move-visuals-swing");
      data.addProperty("version", 1);
      JsonArray bezier = new JsonArray();

      for (float c : curve) {
         bezier.add(c);
      }

      data.add("curve", bezier);
      data.addProperty("back", back);
      data.add("from", pose(from));
      data.add("to", pose(to));
      String key = "wifi.swing_editor.preset." + id;
      return new SwingPresets.Preset("builtin:" + id, Lang.has(key) ? Lang.get(key) : id, data, null);
   }

   private static JsonObject pose(float[][] values) {
      JsonObject pose = new JsonObject();

      for (int part = 0; part < 3; part++) {
         JsonArray axes = new JsonArray();

         for (float v : values[part]) {
            axes.add(v);
         }

         pose.add(SwingAnimations.PARTS[part], axes);
      }

      return pose;
   }

   @Environment(EnvType.CLIENT)
   public record Preset(String id, String name, JsonObject data, Path file) {
      public boolean builtIn() {
         return this.file == null;
      }
   }
}
