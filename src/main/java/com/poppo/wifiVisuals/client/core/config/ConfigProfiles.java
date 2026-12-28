package com.poppo.wifiVisuals.client.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.ModuleManager;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

@Environment(EnvType.CLIENT)
public final class ConfigProfiles {
   static final String FORMAT = "move-visuals-profile";
   private static final int MAX_BYTES = 1048576;
   private static final int MAX_ICON = 65536;
   private static final int MAX_SERVER_NAME = 64;
   private static final int MAX_ADDRESS = 128;
   public static final int MAX_NAME = 48;
   public static final String DEFAULT_NAME = "Default";
   static final String AUTO_NAME = "_auto";
   private final Path folder;
   private final ConfigManager config;
   private final ModuleManager modules;

   ConfigProfiles(Path folder, ConfigManager config, ModuleManager modules) {
      this.folder = folder;
      this.config = config;
      this.modules = modules;
   }

   public Path folder() throws IOException {
      return Files.createDirectories(this.folder, new FileAttribute[0]);
   }

   public List<Path> list() throws IOException {
      Stream<Path> files = Files.list(this.folder());

      List var2;
      try {
         var2 = files.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0]))
            .filter(ConfigProfiles::isJson)
            .sorted(Comparator.comparing(ConfigProfiles::name, String.CASE_INSENSITIVE_ORDER))
            .toList();
      } catch (Throwable var5) {
         if (files != null) {
            try {
               files.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (files != null) {
         files.close();
      }

      return var2;
   }

   public Path save(String label) throws IOException {
      String base = label.strip();
      if (!validName(base)) {
         throw new IllegalArgumentException("Invalid profile name");
      }

      JsonObject profile = this.config.exportProfile(this.modules);
      profile.addProperty("created", System.currentTimeMillis());
      JsonObject server = currentServer();
      if (server != null) {
         profile.add("server", server);
      }

      return this.add(base, profile);
   }

   public static JsonObject currentServer() {
      MinecraftClient client = MinecraftClient.getInstance();
      ServerInfo info = client.getNetworkHandler() == null ? null : client.getCurrentServerEntry();
      if (info != null && !client.isInSingleplayer()) {
         JsonObject server = new JsonObject();
         server.addProperty("name", clean(info.name, 64));
         server.addProperty("address", clean(info.address, 128));
         byte[] icon = info.getFavicon();
         if (icon != null && icon.length <= 65536 && ServerInfo.validateFavicon(icon) != null) {
            server.addProperty("icon", Base64.getEncoder().encodeToString(icon));
         }

         return server;
      } else {
         return null;
      }
   }

   public ConfigProfiles.Origin origin(Path path) {
      try {
         JsonObject root = parse(path);
         long created = root.get("created") instanceof JsonPrimitive time && time.isNumber()
            ? time.getAsLong()
            : Files.getLastModifiedTime(path, new LinkOption[0]).toMillis();
         int enabled = root.get("modules") instanceof JsonObject mods ? this.config.enabledModules(root, mods, this.modules) : 0;
         return origin(root.get("server") instanceof JsonObject server ? server : null, created, enabled);
      } catch (IOException | RuntimeException e) {
         return new ConfigProfiles.Origin("", "", null, "", 0L, 0);
      }
   }

   public static ConfigProfiles.Origin origin(JsonObject server, long created, int enabled) {
      if (server == null) {
         return new ConfigProfiles.Origin("", "", null, "", created, enabled);
      }

      byte[] icon = null;
      String encoded = string(server, "icon");
      if (!encoded.isEmpty() && encoded.length() <= 87385) {
         try {
            byte[] png = Base64.getDecoder().decode(encoded);
            if (ServerInfo.validateFavicon(png) != null) {
               icon = png;
            }
         } catch (IllegalArgumentException var7) {
         }
      }

      return new ConfigProfiles.Origin(
         clean(string(server, "name"), 64), clean(string(server, "address"), 128), icon, icon == null ? "" : key(icon), created, enabled
      );
   }

   public List<StartConfig> starts() {
      return this.config.starts();
   }

   public int enabled(StartConfig start) {
      JsonObject root = this.config.startProfile(start);
      return this.config.enabledModules(root, root.getAsJsonObject("modules"), this.modules);
   }

   public ConfigProfiles.Origin origin(StartConfig start) {
      return origin(start.server, 0L, this.enabled(start));
   }

   public Path importFile(Path path) throws IOException {
      JsonObject profile = this.read(path);
      if (path.toAbsolutePath().normalize().getParent().equals(this.folder.toAbsolutePath().normalize())) {
         return this.folder.resolve(path.getFileName());
      }

      String base = name(path).replaceAll("[\\p{Cntrl}<>:\"/\\\\|?*]", "_").strip();
      base = base.substring(0, Math.min(48, base.length())).replaceAll("[. ]+$", "");
      return this.add(validName(base) ? base : "MoveVisuals", profile);
   }

   public void apply(Path path) throws IOException {
      if (!this.folder.toAbsolutePath().normalize().equals(path.toAbsolutePath().normalize().getParent())) {
         throw new IllegalArgumentException("Profile is outside the profile list");
      }

      JsonObject profile = this.read(path);
      this.keepCurrent(profile);
      this.config.applyProfile(profile, this.modules);
      Wifi.saveNow();
   }

   public static boolean isAuto(Path path) {
      return path != null && name(path).equalsIgnoreCase("_auto");
   }

   private void keepCurrent(JsonObject next) {
      JsonObject current = this.config.exportProfile(this.modules);
      JsonObject mods = JsonParser.parseString(current.get("modules").toString()).getAsJsonObject();
      if (mods.size() != 0
         && !mods.equals(next.get("modules"))
         && !mods.equals(this.config.exported(next.getAsJsonObject("modules")))
         && !mods.equals(this.config.exported(this.config.blankProfile().getAsJsonObject("modules")))) {
         for (StartConfig start : this.config.starts()) {
            if (mods.equals(this.config.exported(this.config.startProfile(start).getAsJsonObject("modules")))) {
               return;
            }
         }

         try {
            for (Path file : this.list()) {
               if (!isAuto(file)) {
                  try {
                     if (mods.equals(parse(file).get("modules"))) {
                        return;
                     }
                  } catch (IOException | RuntimeException var7) {
                  }
               }
            }

            current.addProperty("created", System.currentTimeMillis());
            ConfigManager.write(this.folder().resolve("_auto.json"), current.toString());
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.warn("Could not keep a copy of the settings before loading a profile", e);
         }
      }
   }

   public void apply(StartConfig start, boolean keepCopy) {
      this.applyShipped(this.config.startProfile(start), keepCopy);
   }

   public void applyBlank(boolean keepCopy) {
      this.applyShipped(this.config.blankProfile(), keepCopy);
   }

   private void applyShipped(JsonObject root, boolean keepCopy) {
      ClickGuiModule menu = this.modules.get(ClickGuiModule.class);
      JsonObject overrides = root.getAsJsonObject("modules");
      JsonObject entry = overrides.get(menu.id) instanceof JsonObject known ? known : new JsonObject();
      JsonObject settings = entry.get("settings") instanceof JsonObject known ? known : new JsonObject();
      settings.addProperty(menu.style.id, menu.style.get());
      entry.add("settings", settings);
      overrides.add(menu.id, entry);
      if (keepCopy) {
         this.keepCurrent(root);
      }

      this.config.applyProfile(root, this.modules);
      Wifi.saveNow();
   }

   public static String name(Path path) {
      String file = path.getFileName().toString();
      return isJson(path) ? file.substring(0, file.length() - 5) : file;
   }

   public static boolean validName(String name) {
      return !name.isBlank()
         && name.length() <= 48
         && !name.endsWith(".")
         && !name.matches(".*[\\p{Cntrl}<>:\"/\\\\|?*].*")
         && !name.matches("(?i)(CON|PRN|AUX|NUL|COM[1-9]|LPT[1-9])(\\..*)?");
   }

   private static boolean isJson(Path path) {
      return path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".json");
   }

   private Path add(String base, JsonObject profile) throws IOException {
      String json = profile.toString();
      if (json.getBytes(StandardCharsets.UTF_8).length > 1048576) {
         throw new IOException("Profile is too large");
      }

      Path directory = this.folder();
      boolean reserved = base.equalsIgnoreCase("Default") || base.equalsIgnoreCase("_auto");
      int copy = reserved ? 2 : 1;

      Path file;
      while (true) {
         String label = copy == 1 ? base : base + " (" + copy + ")";
         file = directory.resolve(label + ".json");

         try {
            Files.createFile(file, new FileAttribute[0]);
            break;
         } catch (FileAlreadyExistsException ignored) {
            copy++;
         }
      }

      try {
         ConfigManager.write(file, json);
         return file;
      } catch (IOException | RuntimeException e) {
         Files.deleteIfExists(file);
         throw e;
      }
   }

   private static JsonObject parse(Path path) throws IOException {
      InputStream input = Files.newInputStream(path, new OpenOption[0]);

      JsonObject var8;
      try {
         byte[] data = input.readNBytes(1048577);
         if (data.length > 1048576) {
            throw new IOException("Profile is too large");
         }

         String json = new String(data, StandardCharsets.UTF_8);
         if (json.startsWith("\ufeff")) {
            json = json.substring(1);
         }

         if (!(JsonParser.parseString(json) instanceof JsonObject profile)) {
            throw new IOException("Not a JSON object");
         }

         var8 = profile;
      } catch (Throwable var7) {
         if (input != null) {
            try {
               input.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (input != null) {
         input.close();
      }

      return var8;
   }

   private static String string(JsonObject object, String name) {
      return object.get(name) instanceof JsonPrimitive value && value.isString() ? value.getAsString() : "";
   }

   private static String clean(String text, int max) {
      if (text == null) {
         return "";
      }

      String plain = text.replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "").strip();
      return plain.length() > max ? plain.substring(0, max) : plain;
   }

   private static String key(byte[] png) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png), 0, 10);
      } catch (NoSuchAlgorithmException e) {
         return Integer.toHexString(Arrays.hashCode(png));
      }
   }

   private JsonObject read(Path path) throws IOException {
      if (isJson(path) && Files.isRegularFile(path, new LinkOption[0])) {
         try {
            JsonObject profile = parse(path);
            if (!(
               profile.get("modules") instanceof JsonObject mods
                  && (!profile.has("format") || new JsonPrimitive("move-visuals-profile").equals(profile.get("format")))
                  && (!profile.has("controls") || profile.get("controls").isJsonObject())
            )) {
               throw new IOException("Unknown MoveVisuals profile format");
            } else {
               if (ConfigManager.version(profile) < 1) {
                  throw new IOException("Invalid config version");
               }

               for (JsonElement value : mods.asMap().values()) {
                  validateModule(value);
               }

               ConfigManager.validateValues(mods, this.modules);
               return profile;
            }
         } catch (RuntimeException e) {
            throw new IOException("Invalid MoveVisuals profile", e);
         }
      } else {
         throw new IOException("Expected a MoveVisuals JSON file");
      }
   }

   private static void validateModule(JsonElement value) throws IOException {
      if (value instanceof JsonObject entry
         && (!entry.has("settings") || entry.get("settings").isJsonObject())
         && (!entry.has("hud") || entry.get("hud").isJsonObject())) {
         for (String key : List.of("enabled", "favorite")) {
            if (entry.has(key) && (!(entry.get(key) instanceof JsonPrimitive p) || !p.isBoolean())) {
               throw new IOException("Invalid module flag");
            }
         }

         if (!entry.has("key") || entry.get("key") instanceof JsonPrimitive p && p.isNumber()) {
            if (entry.get("hud") instanceof JsonObject hud) {
               for (String key : List.of("x", "y")) {
                  if (hud.has(key) && (!(hud.get(key) instanceof JsonPrimitive p) || !Float.isFinite(p.getAsFloat()))) {
                     throw new IOException("Invalid HUD coordinates");
                  }
               }
            }
         } else {
            throw new IOException("Invalid module key");
         }
      } else {
         throw new IOException("Invalid module settings");
      }
   }

   @Environment(EnvType.CLIENT)
   public record Origin(String server, String address, byte[] icon, String iconKey, long created, int enabled) {
      public boolean onServer() {
         return !this.server.isEmpty() || !this.address.isEmpty();
      }
   }
}
