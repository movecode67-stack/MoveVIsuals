package com.poppo.wifiVisuals.client.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.module.ModuleManager;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.cosmetics.OldWardrobe;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.camera.Zoom;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class ConfigManager {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   static final int CONFIG_VERSION = 14;
   static final String START_FOLDER = "move-visuals-start/";
   private static final List<String> STARTS = List.of("pan_poppo", "snupxb", "wifi");
   private static final Set<String> DEFAULT_ON = Set.of(
      new String[]{
         "watermark",
         "module_list",
         "notifications",
         "target_hud",
         "block_outline",
         "better_rain",
         "wet_floor",
         "hit_effects",
         "jump_circles",
         "smooth_hotbar",
         "crosshair",
         "server_ip",
         "capes"
      }
   );
   private static final Set<String> ACTIONS = Set.of(
      "open_folder", "preview", "edit_keys", "save_preset", "delete_preset", "website_link", "preview_capes", "cape_creator", "connect_code", "edit_swing"
   );
   private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("move-visuals");
   private final Path file = this.dir.resolve("config.json");
   private final JsonObject defaults;
   private final List<StartConfig> starts;
   private final JsonObject starter;
   private final JsonObject blank;
   private final ConfigProfiles profiles;
   private Integer legacyMenuKey;
   private boolean migrateOnStart;
   private boolean menuHint;
   private boolean startPick;

   public ConfigManager(ModuleManager modules) {
      this.defaults = snapshot(modules);
      DEFAULT_ON.forEach(id -> {
         if (this.defaults.get(id) instanceof JsonObject modulex) {
            modulex.addProperty("enabled", true);
         }
      });
      this.starts = shippedStarts();
      this.starter = this.starts.isEmpty() ? new JsonObject() : ((StartConfig)this.starts.getFirst()).modules();
      this.blank = new JsonObject();

      for (Module module : modules.all()) {
         if (!module.isAlwaysOn()
            && this.defaults.get(module.id) instanceof JsonObject entry
            && entry.get("enabled") instanceof JsonPrimitive on
            && on.getAsBoolean()) {
            JsonObject off = new JsonObject();
            off.addProperty("enabled", false);
            this.blank.add(module.id, off);
         }
      }

      this.profiles = new ConfigProfiles(this.dir.resolve("profiles"), this, modules);
   }

   public ConfigProfiles profiles() {
      return this.profiles;
   }

   public void load(ModuleManager modules) {
      if (!Files.exists(this.file, new LinkOption[0])) {
         applyModules(modules, this.withProfile(this.starter), false);
         this.menuHint = true;
         this.startPick = true;
         this.save(modules);
      } else {
         try {
            Reader reader = Files.newBufferedReader(this.file, StandardCharsets.UTF_8);

            try {
               JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
               Lang.load(root.get("language") instanceof JsonPrimitive lang && lang.isString() ? lang.getAsString() : "auto");
               this.menuHint = root.get("menu_hint") instanceof JsonPrimitive hint && hint.isBoolean() && hint.getAsBoolean();
               this.startPick = root.get("start_pick") instanceof JsonPrimitive pick && pick.isBoolean() ? pick.getAsBoolean() : this.menuHint;
               int version = version(root);
               JsonObject mods = root.has("modules") ? root.getAsJsonObject("modules") : new JsonObject();
               migrate(mods, version);
               Map<String, String> clothes = OldWardrobe.takeFrom(mods);
               applyModules(modules, this.withProfile(mods), false);
               clothes.forEach((slot, id) -> {
                  if (!Wardrobe.wears(slot)) {
                     Wardrobe.wear(slot, id);
                  }
               });
               if (version < 14) {
                  this.legacyMenuKey = legacyMenuKey(mods);
                  this.migrateOnStart = true;
               }
            } catch (Throwable var8) {
               if (reader != null) {
                  try {
                     reader.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (reader != null) {
               reader.close();
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.error("Could not read {}, using defaults", this.file, e);
            this.backupBroken();
            applyModules(modules, this.defaults, false);
         }
      }
   }

   public void finishMigration(ModuleManager modules) {
      if (this.migrateOnStart) {
         if (this.legacyMenuKey != null && ClickGuiModule.OPEN_MENU.isDefault()) {
            setControls(Type.field_1668.createFromCode(this.legacyMenuKey), null);
         }

         if (this.save(modules)) {
            this.migrateOnStart = false;
         }
      }
   }

   public boolean menuHintPending() {
      return this.menuHint;
   }

   public void menuHintDone() {
      if (this.menuHint) {
         this.menuHint = false;
         Wifi.markDirty();
      }
   }

   public boolean startPickPending() {
      return this.startPick;
   }

   public void startPickDone() {
      if (this.startPick) {
         this.startPick = false;
         Wifi.markDirty();
      }
   }

   List<StartConfig> starts() {
      return this.starts;
   }

   JsonObject startProfile(StartConfig start) {
      return profileRoot(start.modules());
   }

   JsonObject blankProfile() {
      return profileRoot(this.blank.deepCopy());
   }

   private static JsonObject profileRoot(JsonObject mods) {
      JsonObject root = new JsonObject();
      root.addProperty("version", 14);
      root.add("modules", mods);
      return root;
   }

   JsonObject exported(JsonObject mods) {
      JsonObject next = this.withProfile(mods.deepCopy());
      JsonObject out = new JsonObject();

      for (Entry<String, JsonElement> entry : next.entrySet()) {
         JsonObject delta = difference(((JsonElement)entry.getValue()).getAsJsonObject(), this.defaults.getAsJsonObject((String)entry.getKey()));
         if (!delta.isEmpty()) {
            out.add((String)entry.getKey(), delta);
         }
      }

      return out;
   }

   private static List<StartConfig> shippedStarts() {
      List<StartConfig> found = new ArrayList();
      Optional<ModContainer> mod = FabricLoader.getInstance().getModContainer("move-visuals");

      for (String id : STARTS) {
         try {
            Optional<Path> path = mod.flatMap(container -> container.findPath("move-visuals-start/" + id + ".json"));
            if (!path.isEmpty()) {
               JsonObject root = JsonParser.parseString(Files.readString((Path)path.get(), StandardCharsets.UTF_8)).getAsJsonObject();
               if (root.get("modules") instanceof JsonObject mods) {
                  JsonObject copy = mods.deepCopy();
                  migrate(copy, version(root));
                  found.add(new StartConfig(id, copy, root.get("server") instanceof JsonObject server ? server : null));
               }
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.warn("Could not read the ready-made config {}", id, e);
         }
      }

      return List.copyOf(found);
   }

   static int version(JsonObject root) {
      return root.has("version") ? root.get("version").getAsInt() : 1;
   }

   private static void migrate(JsonObject mods, int version) {
      if (version < 2) {
         migrateToV2(mods);
      }

      if (version < 3) {
         migrateToV3(mods);
      }

      if (version < 4) {
         migrateToV4(mods);
      }

      if (version < 5) {
         migrateToV5(mods);
      }

      if (version < 6) {
         removeSettings(mods, "player_esp", "set_side", "set_height");
      }

      if (version < 7) {
         migrateToV7(mods);
      }

      if (version < 8
         && mods.get("trails") instanceof JsonObject trails
         && trails.get("settings") instanceof JsonObject settings
         && settings.remove("color_mode") instanceof JsonPrimitive colorMode
         && "trail_rgb".equals(colorMode.getAsString())) {
         settings.addProperty("rgb", true);
      }

      if (version < 9) {
         mods.remove("afterglow");
         removeSettings(mods, "player_aura", "first_person");
      }

      if (version < 10) {
         removeSettings(mods, "player_aura", "motes", "motes_amount");
         if (mods.get("player_aura") instanceof JsonObject aura
            && aura.get("settings") instanceof JsonObject settings
            && settings.get("color") instanceof JsonObject color
            && new JsonPrimitive(true).equals(color.get("theme"))
            && new JsonPrimitive("#FFFFFFFF").equals(color.get("argb"))) {
            settings.remove("color");
         }
      }

      if (version < 11
         && mods.get("trails") instanceof JsonObject trails
         && trails.get("settings") instanceof JsonObject settings
         && new JsonPrimitive("trail_body").equals(settings.remove("origin"))) {
         settings.addProperty("style", "trail_body_helix");
      }

      if (version < 12 && mods.get("target_hud") instanceof JsonObject hud && hud.get("settings") instanceof JsonObject settings) {
         settings.addProperty("through_walls", true);
      }

      if (version < 14 && mods.get("capes") instanceof JsonObject capes) {
         capes.addProperty("enabled", true);
      }
   }

   private static void applyModules(ModuleManager modules, JsonObject mods, boolean live) {
      for (Module m : modules.all()) {
         if (mods.get(m.id) instanceof JsonObject entry) {
            boolean enabled = entry.get("enabled") instanceof JsonPrimitive on && on.isBoolean() ? on.getAsBoolean() : m.isEnabled();
            if (live && !enabled) {
               m.setEnabled(false, false);
            }

            if (entry.get("favorite") instanceof JsonPrimitive favorite && favorite.isBoolean()) {
               m.loadFavorite(favorite.getAsBoolean());
            }

            if (!(m instanceof ClickGuiModule) && entry.get("key") instanceof JsonPrimitive key && key.isNumber()) {
               m.loadKey(key.getAsInt());
            }

            if (entry.get("settings") instanceof JsonObject values) {
               for (Setting<?> setting : m.settings()) {
                  if (!ACTIONS.contains(setting.id) && values.has(setting.id)) {
                     try {
                        setting.fromJson(values.get(setting.id));
                     } catch (IllegalArgumentException | IllegalStateException | UnsupportedOperationException e) {
                        WifiVisualsClient.LOGGER.warn("Ignoring invalid setting {}/{}", m.id, setting.id);
                     }
                  }
               }
            }

            if (m instanceof HudModule hud && entry.get("hud") instanceof JsonObject layout) {
               hud.readLayout(layout);
            }

            if (live) {
               if (enabled && m.isEnabled()) {
                  m.onProfileChanged();
               }

               m.setEnabled(enabled, false);
            } else {
               m.loadEnabled(enabled);
            }
         }
      }
   }

   private static Integer legacyMenuKey(JsonObject mods) {
      if (mods.get("click_gui") instanceof JsonObject menu && menu.get("key") instanceof JsonPrimitive key && key.isNumber()) {
         int code = key.getAsInt();
         if (code > 0 && code <= 348) {
            return code;
         }
      }

      return null;
   }

   private static boolean migrateToV5(JsonObject mods) {
      boolean changed = removeSettings(mods, "theme", "shine_every");
      return changed | removeSettings(mods, "player_esp", "health", "set_side");
   }

   private static boolean removeSettings(JsonObject mods, String module, String... keys) {
      if (!mods.has(module)) {
         return false;
      }

      JsonObject m = mods.getAsJsonObject(module);
      if (!m.has("settings")) {
         return false;
      }

      JsonObject s = m.getAsJsonObject("settings");
      boolean changed = false;

      for (String key : keys) {
         changed |= s.remove(key) != null;
      }

      return changed;
   }

   private static boolean migrateToV4(JsonObject mods) {
      if (!mods.has("target_esp")) {
         return false;
      }

      JsonObject esp = mods.getAsJsonObject("target_esp");
      if (!esp.has("settings")) {
         return false;
      }

      JsonObject s = esp.getAsJsonObject("settings");
      if (!s.has("mode")) {
         return false;
      }

      String mode = s.get("mode").getAsString();
      if (!mode.equals("soup") && !mode.equals("ghosts")) {
         return false;
      }

      s.remove("mode");
      return true;
   }

   private static boolean migrateToV3(JsonObject mods) {
      if (!mods.has("lyrics_3d")) {
         return false;
      }

      JsonObject lyrics = mods.getAsJsonObject("lyrics_3d");
      if (!lyrics.has("settings")) {
         return false;
      }

      JsonObject s = lyrics.getAsJsonObject("settings");
      boolean changed = false;

      for (String key : new String[]{"size", "distance", "follow", "run_ahead", "through_walls"}) {
         changed |= s.remove(key) != null;
      }

      return changed;
   }

   private static boolean migrateToV2(JsonObject mods) {
      if (!mods.has("click_gui")) {
         return false;
      } else {
         JsonObject gui = mods.getAsJsonObject("click_gui");
         if (gui.has("key") && gui.get("key").getAsInt() == 344) {
            gui.addProperty("key", 79);
            return true;
         } else {
            return false;
         }
      }
   }

   private static void migrateToV7(JsonObject mods) {
      removeSettings(mods, "color_grading", "hud", "vivid_hud");
      removeSettings(mods, "damage_numbers", "shadow");
      if (mods.get("damage_numbers") instanceof JsonObject numbers
         && numbers.get("settings") instanceof JsonObject settings
         && settings.get("high") instanceof JsonObject high
         && high.has("argb")
         && high.has("theme")
         && "#FFFF4D6A".equalsIgnoreCase(high.get("argb").getAsString())
         && high.get("theme").getAsBoolean()) {
         settings.remove("high");
      }

      if (mods.get("trails") instanceof JsonObject trails && trails.get("settings") instanceof JsonObject settings) {
         if (settings.has("style") && "rainbow".equals(settings.get("style").getAsString())) {
            settings.addProperty("color_mode", "trail_rgb");
         } else if (settings.get("color") instanceof JsonObject tint && tint.has("theme") && !tint.get("theme").getAsBoolean()) {
            settings.addProperty("color_mode", "trail_custom");
         } else if (settings.has("natural_colors") && !settings.get("natural_colors").getAsBoolean()) {
            settings.addProperty("color_mode", "trail_theme");
         }

         settings.remove("natural_colors");
      }

      if (!(mods.get("server_ip") instanceof JsonObject)) {
         mods.add("server_ip", new JsonObject());
      }

      mods.getAsJsonObject("server_ip").addProperty("enabled", true);
   }

   private static JsonObject snapshot(ModuleManager modules) {
      JsonObject mods = new JsonObject();

      for (Module module : modules.all()) {
         JsonObject entry = new JsonObject();
         entry.addProperty("enabled", module.isEnabled() && !LivePreview.temporary(module));
         entry.addProperty("favorite", module.isFavorite());
         if (!(module instanceof ClickGuiModule)) {
            entry.addProperty("key", module.key());
         }

         JsonObject values = new JsonObject();

         for (Setting<?> setting : module.settings()) {
            if (!ACTIONS.contains(setting.id)) {
               values.add(setting.id, setting.toJson());
            }
         }

         entry.add("settings", values);
         if (module instanceof HudModule hud) {
            entry.add("hud", hud.writeLayout());
         }

         mods.add(module.id, entry);
      }

      return mods;
   }

   public boolean save(ModuleManager modules) {
      JsonObject root = new JsonObject();
      root.addProperty("version", 14);
      if (this.menuHint) {
         root.addProperty("menu_hint", true);
      }

      root.addProperty("start_pick", this.startPick);
      root.addProperty("language", Lang.preference());
      JsonObject mods = snapshot(modules);

      for (JsonElement element : mods.asMap().values()) {
         JsonObject module = element.getAsJsonObject();
         if (!module.get("favorite").getAsBoolean()) {
            module.remove("favorite");
         }
      }

      root.add("modules", mods);

      try {
         write(this.file, GSON.toJson(root));
         return true;
      } catch (IOException e) {
         WifiVisualsClient.LOGGER.error("Could not save config", e);
         return false;
      }
   }

   JsonObject exportProfile(ModuleManager modules) {
      JsonObject mods = new JsonObject();

      for (Entry<String, JsonElement> entry : snapshot(modules).entrySet()) {
         JsonObject delta = difference(((JsonElement)entry.getValue()).getAsJsonObject(), this.defaults.getAsJsonObject((String)entry.getKey()));
         if (!delta.isEmpty()) {
            mods.add((String)entry.getKey(), delta);
         }
      }

      JsonObject root = new JsonObject();
      root.addProperty("format", "move-visuals-profile");
      root.addProperty("version", 14);
      root.add("modules", mods);
      JsonObject controls = new JsonObject();
      controls.addProperty("menu", ClickGuiModule.OPEN_MENU.getBoundKeyTranslationKey());
      controls.addProperty("zoom", Zoom.ZOOM_KEY.getBoundKeyTranslationKey());
      root.add("controls", controls);
      return root;
   }

   private static JsonObject difference(JsonObject current, JsonObject base) {
      JsonObject delta = new JsonObject();

      for (Entry<String, JsonElement> entry : current.entrySet()) {
         String key = (String)entry.getKey();
         JsonElement value = (JsonElement)entry.getValue();
         if (!value.equals(base.get(key))) {
            if (key.equals("settings")) {
               value = difference(value.getAsJsonObject(), base.getAsJsonObject(key));
            }

            delta.add(key, value);
         }
      }

      return delta;
   }

   void applyProfile(JsonObject root, ModuleManager modules) {
      JsonObject incoming = root.getAsJsonObject("modules").deepCopy();
      migrate(incoming, version(root));
      JsonObject controls = root.getAsJsonObject("controls");
      Key menu = readKey(controls, "menu");
      Key zoom = readKey(controls, "zoom");
      Integer legacyKey = legacyMenuKey(incoming);
      if (menu == null && legacyKey != null) {
         menu = Type.field_1668.createFromCode(legacyKey);
      }

      Map<String, String> clothes = OldWardrobe.takeFrom(incoming);
      applyModules(modules, this.withProfile(incoming), true);
      clothes.forEach(Cosmetics::wear);
      setControls(menu, zoom);
      Wifi.markDirty();
   }

   int enabledModules(JsonObject root, JsonObject mods, ModuleManager modules) {
      JsonObject incoming = mods.deepCopy();
      migrate(incoming, version(root));
      JsonObject next = this.withProfile(incoming);
      int count = 0;

      for (Module module : modules.all()) {
         if (!module.isAlwaysOn()
            && next.get(module.id) instanceof JsonObject entry
            && entry.get("enabled") instanceof JsonPrimitive on
            && on.isBoolean()
            && on.getAsBoolean()) {
            count++;
         }
      }

      return count;
   }

   private JsonObject withProfile(JsonObject incoming) {
      JsonObject next = this.defaults.deepCopy();

      for (Entry<String, JsonElement> known : next.entrySet()) {
         if (incoming.get((String)known.getKey()) instanceof JsonObject entry) {
            JsonObject module = ((JsonElement)known.getValue()).getAsJsonObject();

            for (String key : Set.of("enabled", "favorite")) {
               if (entry.get(key) instanceof JsonPrimitive flag && flag.isBoolean()) {
                  module.add(key, flag);
               }
            }

            if (entry.get("key") instanceof JsonPrimitive key && key.isNumber()) {
               module.add("key", key);
            }

            JsonObject settings = module.getAsJsonObject("settings");
            if (module.get("hud") instanceof JsonObject layout && entry.get("hud") instanceof JsonObject hud) {
               for (String key : List.of("anchor", "x", "y", "docked")) {
                  if (hud.has(key)) {
                     layout.add(key, hud.get(key).deepCopy());
                  }
               }

               if (hud.get("scale") instanceof JsonPrimitive scale && scale.isNumber()) {
                  settings.add("scale", scale);
               }
            }

            if (entry.get("settings") instanceof JsonObject values) {
               for (Entry<String, JsonElement> option : values.entrySet()) {
                  settings.add((String)option.getKey(), ((JsonElement)option.getValue()).deepCopy());
               }
               String selector = switch ((String)known.getKey()) {
                  case "particles" -> "type";
                  case "hit_particles" -> "shape";
                  default -> null;
               };
               if (selector != null) {
                  for (String key : List.of(selector, "mode", "type", "shape")) {
                     if (values.get(key) instanceof JsonPrimitive id && id.isString()) {
                        settings.addProperty(selector, id.getAsString().strip().toLowerCase(Locale.ROOT).replace(' ', '_').replace('-', '_'));
                        break;
                     }
                  }
               }
            }
         }
      }

      return next;
   }

   static void validateValues(JsonObject profile, ModuleManager modules) {
      for (Module module : modules.all()) {
         if (profile.get(module.id) instanceof JsonObject entry && entry.get("settings") instanceof JsonObject values) {
            for (Setting<?> setting : module.settings()) {
               if (setting instanceof NumberSetting && values.has(setting.id)) {
                  JsonElement value = values.get(setting.id);
                  if (!value.isJsonPrimitive() || !Double.isFinite(value.getAsDouble())) {
                     throw new IllegalArgumentException("Invalid numeric setting " + module.id + "/" + setting.id);
                  }
               }
            }
         }
      }
   }

   private static Key readKey(JsonObject controls, String key) {
      if (controls != null && controls.get(key) instanceof JsonPrimitive p && p.isString()) {
         try {
            return InputUtil.fromTranslationKey(p.getAsString());
         } catch (IllegalArgumentException ignored) {
            return null;
         }
      } else {
         return null;
      }
   }

   private static void setControls(Key menu, Key zoom) {
      if (menu != null || zoom != null) {
         if (menu != null) {
            ClickGuiModule.OPEN_MENU.setBoundKey(menu);
         }

         if (zoom != null) {
            Zoom.ZOOM_KEY.setBoundKey(zoom);
         }

         KeyBinding.updateKeysByCode();
         MinecraftClient.getInstance().options.write();
      }
   }

   public static void write(Path path, String json) throws IOException {
      Path directory = path.getParent();
      Files.createDirectories(directory, new FileAttribute[0]);
      Path tmp = Files.createTempFile(directory, "wifi-", ".tmp", new FileAttribute[0]);

      try {
         Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8, new OpenOption[0]);

         try {
            writer.write(json);
         } catch (Throwable var14) {
            if (writer != null) {
               try {
                  writer.close();
               } catch (Throwable var12) {
                  var14.addSuppressed(var12);
               }
            }

            throw var14;
         }

         if (writer != null) {
            writer.close();
         }

         try {
            Files.move(tmp, path, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE});
         } catch (AtomicMoveNotSupportedException ignored) {
            Files.move(tmp, path, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } finally {
         Files.deleteIfExists(tmp);
      }
   }

   private void backupBroken() {
      try {
         Files.copy(this.file, this.dir.resolve("config.broken.json"), new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
      } catch (IOException var2) {
      }
   }
}
