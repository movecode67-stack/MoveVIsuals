package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.cosmetics.Look;
import com.poppo.wifiVisuals.client.cosmetics.OldWardrobe;
import com.poppo.wifiVisuals.client.hud.Notifications;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.modules.entity.CustomCapes;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class CapeSync {
   private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_-]{43}");
   private static final Pattern SERVER_ID = Pattern.compile("[0-9a-f]{40}");
   private static final Pattern CAPE = Pattern.compile("community_[0-9a-f]{64}|minecraft_[a-z0-9_]{1,40}");
   private static final Pattern PUBLISHED = Pattern.compile(
      "[A-Za-z0-9_]{3,16}\\|(?:community_[0-9a-f]{64}|minecraft_[a-z0-9_]{1,40})?(?:\\|(?:[a-z0-9;]{1,48}(?: [0-9]{2})?)?(?:\\|[a-z0-9_,]{1,320})?)?"
   );
   private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("move-visuals");
   private static final Path KEY_FILE = DIR.resolve("cape-key");
   private static final Path PUBLISHED_FILE = DIR.resolve("cape-published");
   private static final int BATCH = 40;
   private static final int REPLY_LIMIT = 49152;
   private static final int MAX_KNOWN = 4096;
   private static final long TTL = 300000L;
   private static final long LOOKUP_GAP = 3000L;
   private static final long IDLE_GAP = 1000L;
   private static final long SETTLE = 1500L;
   private static final double RADIUS_SQ = 4096.0;
   private static final Map<String, CapeSync.Known> KNOWN = new HashMap();
   private static String key;
   private static String wanted;
   private static String published;
   private static String refused;
   private static String refusedCape;
   private static boolean loaded;
   private static boolean publishing;
   private static boolean lookingUp;
   private static boolean refreshed;
   private static long changedAt;
   private static long nextPublish;
   private static long rateLimitedUntil;
   private static long nextLookup;
   private static long publishDelay = 5000L;
   private static final Pattern CODE = Pattern.compile("[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{4}-[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{4}");
   private static boolean requesting;
   private static String code;
   private static String codeNick = "";
   private static String codeError = "";
   private static String linkPoll;
   private static long codeUntil;

   private CapeSync() {
   }

   public static String capeOf(PlayerEntity player) {
      if (KNOWN.isEmpty()) {
         return null;
      }

      CapeSync.Known known = (CapeSync.Known)KNOWN.get(player.getName().getString().toLowerCase(Locale.ROOT));
      return known != null && !known.cape.isEmpty() ? known.cape : null;
   }

   public static Look lookOf(PlayerEntity player) {
      if (!KNOWN.isEmpty() && !FlyPlayers.is(player)) {
         CapeSync.Known known = (CapeSync.Known)KNOWN.get(player.getName().getString().toLowerCase(Locale.ROOT));
         return known == null ? null : known.look;
      } else {
         return null;
      }
   }

   public static Map<String, String> outfitOf(PlayerEntity player) {
      if (FlyPlayers.is(player)) {
         return FlyPlayers.outfitOf(player);
      }

      if (KNOWN.isEmpty()) {
         return null;
      }

      CapeSync.Known known = (CapeSync.Known)KNOWN.get(player.getName().getString().toLowerCase(Locale.ROOT));
      return known != null && !known.outfit.isEmpty() ? known.outfit : null;
   }

   static void tick(MinecraftClient client, long now) {
      Capes capes = Wifi.modules() == null ? null : Wifi.modules().get(Capes.class);
      if (capes != null) {
         CustomCapes custom = Wifi.modules().get(CustomCapes.class);
         boolean customOn = custom != null && custom.isEnabled();
         tickPublish(client, capes, capes.isEnabled() || customOn, now);
         tickLookup(client, capes, capes.isEnabled() && capes.others.on() || customOn && custom.others.on() || Cosmetics.othersOn(), now);
      }
   }

   private static void tickPublish(MinecraftClient client, Capes capes, boolean wearing, long now) {
      String name = client.getSession().getUsername();
      if (name != null && NAME.matcher(name).matches()) {
         String id = capes.texture.get();
         String cape = wearing && id != null && CAPE.matcher(id).matches() && !id.equals(refusedCape) ? id : "";
         Look look = Cosmetics.ownLook();
         String cosmetics = look.code();
         String models = look.models();
         String outfit = Cosmetics.shown() ? Wardrobe.code(Wardrobe.worn()) : "";
         String target = name
            + "|"
            + cape
            + (cosmetics.isEmpty() && outfit.isEmpty() ? "" : "|")
            + (cosmetics.isEmpty() ? "" : cosmetics + " " + models)
            + (outfit.isEmpty() ? "" : "|" + outfit);
         if (!target.equals(wanted)) {
            wanted = target;
            changedAt = now;
            nextPublish = Math.max(now, rateLimitedUntil);
            publishDelay = 5000L;
         }

         if (!publishing && now >= nextPublish && now - changedAt >= 1500L) {
            load();
            boolean nothing = cape.isEmpty() && cosmetics.isEmpty() && outfit.isEmpty();
            if (!nothing || published != null && published.startsWith(name + "|")) {
               if (!target.equals(published) || !refreshed && !nothing) {
                  publish(client, name, cape, cosmetics, models, outfit, target, now);
               }
            } else {
               published = target;
               refreshed = true;
            }
         }
      }
   }

   private static void publish(MinecraftClient client, String name, String cape, String cosmetics, String models, String outfit, String target, long now) {
      String secret = key();
      if (secret == null) {
         nextPublish = now + 300000L;
      } else {
         publishing = true;
         boolean startup = !refreshed;
         Predicate<String> join = Mc.sessionJoin();
         CompletableFuture<WebsiteConnection.Reply> request = join == null
            ? set(name, secret, cape, cosmetics, models, outfit, null)
            : WebsiteConnection.post("v1/capes/challenge", new JsonObject(), true).thenComposeAsync(reply -> {
               String server = reply.status() == 200 ? string(reply.body(), "server") : "";
               boolean joined = SERVER_ID.matcher(server).matches() && join.test(server);
               return set(name, secret, cape, cosmetics, models, outfit, joined ? server : null);
            }, WebsiteConnection.NETWORK);
         request.exceptionally(error -> WebsiteConnection.Reply.failed()).thenAcceptAsync(reply -> stored(reply, cape, target, startup), client);
      }
   }

   private static CompletableFuture<WebsiteConnection.Reply> set(
      String name, String secret, String cape, String cosmetics, String models, String outfit, String server
   ) {
      JsonObject body = new JsonObject();
      body.addProperty("name", name);
      body.addProperty("key", secret);
      body.addProperty("cape", cape);
      body.addProperty("cosmetics", cosmetics);
      body.addProperty("cosmetic_models", models);
      body.addProperty("outfit", outfit);
      if (server != null) {
         body.addProperty("server", server);
      }

      return WebsiteConnection.post("v1/capes/set", body, server == null);
   }

   private static void stored(WebsiteConnection.Reply reply, String cape, String target, boolean startup) {
      publishing = false;
      long now = Util.getMeasuringTimeMs();
      int status = reply.status();
      String error = string(reply.body(), "error");
      if (status == 200 || status == 201) {
         boolean changed = !target.equals(published);
         published = target;
         refreshed = true;
         refused = null;
         publishDelay = 5000L;

         try {
            write(PUBLISHED_FILE, target);
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("Could not save {}", PUBLISHED_FILE, e);
         }

         if (changed && !startup && !cape.isEmpty()) {
            notice("wifi.capes.sync.visible", true);
         }
      } else if (status == 403 || "too_many_claims".equals(error)) {
         nextPublish = now + (status == 403 ? 900000 : 3600000);
         if (!target.equals(refused)) {
            refused = target;
            notice(status != 403 ? "wifi.capes.sync.too_many" : ("premium".equals(error) ? "wifi.capes.sync.premium" : "wifi.capes.sync.name_taken"), false);
         }
      } else if (status == 400 && !cape.isEmpty()) {
         refusedCape = cape;
         nextPublish = now + 1500L;
      } else if (status == 400) {
         nextPublish = now + 900000L;
      } else {
         if (status == 429) {
            rateLimitedUntil = now + Math.max(5000L, reply.retryAfter());
         }

         nextPublish = Math.max(now + publishDelay, rateLimitedUntil);
         publishDelay = Math.min(300000L, publishDelay * 2L);
      }
   }

   public static CapeSync.Connection connection() {
      return new CapeSync.Connection(code, codeUntil, codeNick, WebsiteConnection.linked(), WebsiteConnection.linkUntil(), requesting, codeError);
   }

   public static void ensureCode() {
      long now = Util.getMeasuringTimeMs();
      if (!requesting && !WebsiteConnection.linked() && (code == null || now >= codeUntil)) {
         requestCode();
      }
   }

   public static void requestCode() {
      if (!requesting) {
         MinecraftClient client = MinecraftClient.getInstance();
         String name = client.getSession().getUsername();
         String secret = name != null && NAME.matcher(name).matches() ? key() : null;
         codeError = "";
         if (secret == null) {
            codeError = "wifi.capes.code.no_nick";
         } else {
            requesting = true;
            String poll = WebsiteConnection.token();
            JsonObject body = new JsonObject();
            body.addProperty("poll", poll);
            body.addProperty("name", name);
            body.addProperty("key", secret);
            Predicate<String> join = Mc.sessionJoin();
            CompletableFuture<WebsiteConnection.Reply> request = join == null
               ? WebsiteConnection.post("v1/capes/code", body, false)
               : WebsiteConnection.post("v1/capes/challenge", new JsonObject(), true).thenComposeAsync(reply -> {
                  String server = reply.status() == 200 ? string(reply.body(), "server") : "";
                  if (SERVER_ID.matcher(server).matches() && join.test(server)) {
                     body.addProperty("server", server);
                  }

                  return WebsiteConnection.post("v1/capes/code", body, false);
               }, WebsiteConnection.NETWORK);
            request.exceptionally(error -> WebsiteConnection.Reply.failed())
               .thenAcceptAsync(
                  reply -> {
                     requesting = false;
                     String error = string(reply.body(), "error");
                     String shown = string(reply.body(), "code");
                     JsonElement seconds = reply.body().get("seconds");
                     if (reply.status() == 201
                        && CODE.matcher(shown).matches()
                        && seconds != null
                        && seconds.isJsonPrimitive()
                        && seconds.getAsJsonPrimitive().isNumber()) {
                        code = shown;
                        codeNick = name;
                        codeUntil = Util.getMeasuringTimeMs() + Math.clamp(seconds.getAsLong(), 0, 3600) * 1000;
                        linkPoll = poll;
                        WebsiteConnection.followLink(poll, codeUntil - Util.getMeasuringTimeMs());
                     } else if (reply.status() == 403) {
                        codeError = "premium".equals(error) ? "wifi.capes.sync.premium" : "wifi.capes.sync.name_taken";
                     } else if ("too_many_claims".equals(error)) {
                        codeError = "wifi.capes.sync.too_many";
                     } else if (reply.status() == 429) {
                        codeError = "wifi.capes.code.wait";
                     } else {
                        codeError = "wifi.website.unavailable";
                     }
                  },
                  client
               );
         }
      }
   }

   public static void unlink() {
      String poll = linkPoll;
      code = null;
      linkPoll = null;
      WebsiteConnection.dropLink();
      if (poll != null) {
         JsonObject body = new JsonObject();
         body.addProperty("poll", poll);
         WebsiteConnection.post("v1/capes/unlink", body, true);
      }
   }

   public static void openWebsite() {
      Util.getOperatingSystem().open(URI.create("http://off.invalid/pelerynki.html#polacz"));
   }

   static void linkChanged(boolean linked) {
      code = null;
      notice(linked ? "wifi.capes.code.linked" : "wifi.capes.code.ended", linked);
   }

   public static void submit(String title, byte[] png, int frametime, Consumer<CapeSync.Submitted> done) {
      MinecraftClient client = MinecraftClient.getInstance();
      String name = client.getSession().getUsername();
      String secret = name != null && NAME.matcher(name).matches() ? key() : null;
      if (secret == null) {
         done.accept(new CapeSync.Submitted(null, "invalid_name"));
      } else {
         JsonObject body = new JsonObject();
         body.addProperty("name", name);
         body.addProperty("key", secret);
         body.addProperty("title", title);
         body.addProperty("png", Base64.getEncoder().encodeToString(png));
         body.addProperty("frametime", frametime);
         Predicate<String> join = Mc.sessionJoin();
         CompletableFuture<WebsiteConnection.Reply> request = join == null
            ? WebsiteConnection.post("v1/capes/submit", body, false)
            : WebsiteConnection.post("v1/capes/challenge", new JsonObject(), true).thenComposeAsync(reply -> {
               String server = reply.status() == 200 ? string(reply.body(), "server") : "";
               if (SERVER_ID.matcher(server).matches() && join.test(server)) {
                  body.addProperty("server", server);
               }

               return WebsiteConnection.post("v1/capes/submit", body, false);
            }, WebsiteConnection.NETWORK);
         request.exceptionally(error -> WebsiteConnection.Reply.failed())
            .thenAcceptAsync(
               reply -> {
                  String cape = string(reply.body(), "cape");
                  String error = string(reply.body(), "error");
                  if (reply.status() == 201 && cape.startsWith("community_") && CAPE.matcher(cape).matches()) {
                     done.accept(new CapeSync.Submitted(cape, ""));
                  } else {
                     done.accept(
                        new CapeSync.Submitted(
                           null,
                           error.matches("[a-z_]{1,40}") ? error : (reply.status() == 0 ? "offline" : (reply.status() == 429 ? "rate_limited" : "failed"))
                        )
                     );
                  }
               },
               client
            );
      }
   }

   private static void tickLookup(MinecraftClient client, Capes capes, boolean showOthers, long now) {
      if (!lookingUp && now >= nextLookup) {
         nextLookup = now + 1000L;
         if (showOthers && client.world != null && client.player != null) {
            if (KNOWN.size() > 4096) {
               KNOWN.values().removeIf(knownx -> now >= knownx.until);
            }

            if (KNOWN.size() > 4096) {
               KNOWN.clear();
            }

            Map<String, String> ask = new LinkedHashMap();

            for (PlayerEntity player : client.world.getPlayers()) {
               if (player != client.player && !(player.squaredDistanceTo(client.player) > 4096.0)) {
                  String name = player.getName().getString();
                  if (NAME.matcher(name).matches()) {
                     String lower = name.toLowerCase(Locale.ROOT);
                     CapeSync.Known known = (CapeSync.Known)KNOWN.get(lower);
                     if (known == null || now >= known.until) {
                        ask.putIfAbsent(lower, name);
                        if (ask.size() == 40) {
                           break;
                        }
                     }
                  }
               }
            }

            if (!ask.isEmpty()) {
               lookingUp = true;
               JsonArray names = new JsonArray();
               ask.values().forEach(names::add);
               JsonObject body = new JsonObject();
               body.add("names", names);
               body.addProperty("outfits", true);
               WebsiteConnection.post("v1/capes/players", body, true, 49152)
                  .exceptionally(error -> WebsiteConnection.Reply.failed())
                  .thenAcceptAsync(reply -> answered(reply, ask, capes), client);
            }
         }
      }
   }

   private static void answered(WebsiteConnection.Reply reply, Map<String, String> asked, Capes capes) {
      lookingUp = false;
      long now = Util.getMeasuringTimeMs();
      if (reply.status() == 200 && reply.body().get("capes") instanceof JsonObject found) {
         nextLookup = now + 3000L;
         JsonObject looks = reply.body().get("cosmetics") instanceof JsonObject object ? object : new JsonObject();
         JsonObject models = reply.body().get("cosmetic_models") instanceof JsonObject object ? object : new JsonObject();
         JsonObject outfits = reply.body().get("outfits") instanceof JsonObject object ? object : new JsonObject();
         boolean unknown = false;

         for (Entry<String, String> entry : asked.entrySet()) {
            String cape = string(found, (String)entry.getValue());
            if (!CAPE.matcher(cape).matches()) {
               cape = "";
            }

            String name = (String)entry.getValue();
            Look look = Look.parse(string(looks, name), string(models, name));
            Map<String, String> worn = Wardrobe.parse(string(outfits, name));
            if (worn.isEmpty()) {
               worn = OldWardrobe.outfit(look);
            }

            KNOWN.put((String)entry.getKey(), new CapeSync.Known(cape, OldWardrobe.rest(look), worn, now + 300000L));
            if (!cape.isEmpty() && !capes.library.has(cape)) {
               unknown = true;
            }
         }

         if (unknown) {
            capes.library.requestCatalog();
         }
      } else {
         nextLookup = now + Math.max(30000L, reply.retryAfter());
      }
   }

   static String key() {
      if (key != null) {
         return key;
      }

      try {
         if (Files.isRegularFile(KEY_FILE, new LinkOption[0])) {
            String saved = Files.readString(KEY_FILE, StandardCharsets.ISO_8859_1).strip();
            if (KEY.matcher(saved).matches()) {
               key = saved;
               return saved;
            }
         }

         String fresh = WebsiteConnection.token();
         write(KEY_FILE, fresh);
         key = fresh;
         return fresh;
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.warn("Could not keep the cape key in {}", KEY_FILE, e);
         return null;
      }
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            if (!Files.isRegularFile(PUBLISHED_FILE, new LinkOption[0])) {
               return;
            }

            String saved = Files.readString(PUBLISHED_FILE, StandardCharsets.ISO_8859_1).strip();
            if (PUBLISHED.matcher(saved).matches()) {
               published = saved;
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("Could not read {}", PUBLISHED_FILE, e);
         }
      }
   }

   private static void write(Path file, String text) throws IOException {
      Files.createDirectories(file.getParent(), new FileAttribute[0]);
      Path temp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp", new FileAttribute[0]);

      try {
         Files.writeString(temp, text + "\n", StandardCharsets.ISO_8859_1, new OpenOption[0]);

         try {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING});
         } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   private static String string(JsonObject object, String name) {
      JsonElement value = object.get(name);
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
   }

   private static void notice(String text, boolean positive) {
      Notifications.push(Lang.get("wifi.module.capes"), Lang.get(text), "user", positive);
   }

   @Environment(EnvType.CLIENT)
   public record Connection(String code, long codeUntil, String nick, boolean linked, long linkUntil, boolean busy, String error) {
      public boolean expired(long now) {
         return !this.linked && this.code != null && now >= this.codeUntil;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Known(String cape, Look look, Map<String, String> outfit, long until) {
   }

   @Environment(EnvType.CLIENT)
   public record Submitted(String cape, String error) {
      public boolean ok() {
         return this.cape != null;
      }

      public String message() {
         String key = "wifi.capes.submit." + this.error;
         return Lang.has(key) ? Lang.get(key) : Lang.get("wifi.capes.submit.failed");
      }
   }
}
