package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.UserMark;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.util.Util;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.decoration.DisplayEntity.ItemDisplayEntity;

@Environment(EnvType.CLIENT)
public final class FlyPlayers {
   private static final String API = "https://flyclient.eu/api/stroje?";
   private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Pattern EMOTE = Pattern.compile("[a-z0-9_]{1,32}");
   private static final int BATCH = 50;
   private static final int REPLY_LIMIT = 65536;
   private static final int MAX_KNOWN = 4096;
   private static final long NEAR_TTL = 45000L;
   private static final long TAB_TTL = 150000L;
   private static final long MENU_TTL = 10000L;
   private static final long GAP = 5000L;
   private static final int NEAR = 64;
   private static final int DANCE = 48;
   private static final int MOST_DANCERS = 30;
   private static final List<String> ONLY_HERE = List.of("rekawice", "kapcie", "aura", "slad");
   private static final Map<String, FlyPlayers.Known> KNOWN = new HashMap();
   private static long nextLookup;
   private static long pause = 15000L;
   private static boolean asking;
   private static int version;
   private static CompletableFuture<JsonObject> waiting;
   private static String askedFor = "";
   private static long revision;
   private static long nextAsk;

   private FlyPlayers() {
   }

   public static boolean has(String nick) {
      if (nick != null && !KNOWN.isEmpty()) {
         FlyPlayers.Known k = (FlyPlayers.Known)KNOWN.get(nick.toLowerCase(Locale.ROOT));
         return k != null && k.fly;
      } else {
         return false;
      }
   }

   public static boolean is(PlayerEntity player) {
      return has(player.getName().getString()) && !WifiBadge.has(player.getUuid());
   }

   static Map<String, String> outfitOf(PlayerEntity player) {
      FlyPlayers.Known k = (FlyPlayers.Known)KNOWN.get(player.getName().getString().toLowerCase(Locale.ROOT));
      if (k != null && k.fly && !hiddenByServer(player)) {
         Map<String, String> outfit = dressedByServer(player) ? k.rest : k.outfit;
         return outfit.isEmpty() ? null : outfit;
      } else {
         return null;
      }
   }

   public static List<String> nicks() {
      if (KNOWN.isEmpty()) {
         return List.of();
      }

      List<String> out = new ArrayList();
      KNOWN.forEach((nick, k) -> {
         if (k.fly) {
            out.add(nick);
         }
      });
      return out;
   }

   public static int version() {
      return version;
   }

   private static boolean dressedByServer(PlayerEntity player) {
      for (Entity e : player.getPassengerList()) {
         if (e instanceof ItemDisplayEntity d && d.getStackReference(0).get().isOf(Items.field_18674)) {
            return true;
         }
      }

      return false;
   }

   private static boolean hiddenByServer(PlayerEntity player) {
      return player.getScale() < 0.1F;
   }

   static void tick(MinecraftClient client, long now) {
      if (client.world != null && client.player != null && (!client.isInSingleplayer() || client.world.getPlayers().size() >= 2)) {
         if (!asking && now >= nextLookup) {
            lookup(client, now);
         }

         dances(client, now);
      } else {
         forget();
      }
   }

   private static void forget() {
      if (waiting != null) {
         waiting.cancel(true);
      }

      waiting = null;
      askedFor = "";
      revision = 0L;
   }

   private static void lookup(MinecraftClient client, long now) {
      List<String> names = new ArrayList();

      for (PlayerEntity p : client.world.getPlayers()) {
         if (p != client.player && p.squaredDistanceTo(client.player) <= 4096.0) {
            want(names, p.getName().getString(), now, 45000L);
         }
      }

      if (client.getNetworkHandler() != null) {
         for (PlayerListEntry entry : client.getNetworkHandler().getPlayerList()) {
            want(names, UserMark.profileName(entry), now, 150000L);
         }
      }

      if (names.isEmpty()) {
         nextLookup = now + 1000L;
      } else {
         asking = true;
         get("kto=" + String.join(",", names), 8).whenCompleteAsync((reply, error) -> {
            asking = false;
            long then = Util.getMeasuringTimeMs();
            if (error == null && reply.get("gracze") instanceof JsonObject players) {
               pause = 15000L;
               nextLookup = then + 5000L;
               if (KNOWN.size() > 4096) {
                  KNOWN.clear();
               }

               for (String name : names) {
                  learn(name, players.get(name), then);
               }
            } else {
               nextLookup = then + pause;
               pause = Math.min(300000L, pause * 2L);
            }
         }, client);
      }
   }

   private static void want(List<String> names, String name, long now, long ttl) {
      if (names.size() < 50 && NAME.matcher(name).matches() && !name.equalsIgnoreCase(MinecraftClient.getInstance().getSession().getUsername())) {
         FlyPlayers.Known k = (FlyPlayers.Known)KNOWN.get(name.toLowerCase(Locale.ROOT));
         if ((k == null || now >= Math.min(k.until, k.at + ttl)) && !names.contains(name)) {
            names.add(name);
         }
      }
   }

   private static void learn(String name, JsonElement answer, long now) {
      String key = name.toLowerCase(Locale.ROOT);
      FlyPlayers.Known before = (FlyPlayers.Known)KNOWN.get(key);
      boolean fly = false;
      boolean menu = false;
      Map<String, String> outfit = Map.of();
      Map<String, String> rest = Map.of();
      if (answer instanceof JsonObject o) {
         menu = o.get("s") instanceof JsonPrimitive s && s.getAsString().equals("menu");
         fly = !menu;
         if (fly) {
            outfit = Wardrobe.known(o.get("o"));
            if (before != null && before.outfit.equals(outfit)) {
               outfit = before.outfit;
               rest = before.rest;
            } else {
               rest = new HashMap(outfit);
               rest.keySet().retainAll(ONLY_HERE);
            }
         }
      }

      if (fly != (before != null && before.fly)) {
         version++;
      }

      KNOWN.put(key, new FlyPlayers.Known(fly, outfit, rest, now, now + (menu ? 10000L : 150000L)));
   }

   private static void dances(MinecraftClient client, long now) {
      EmotesModule module = Wifi.modules() == null ? null : Wifi.modules().get(EmotesModule.class);
      Map<String, PlayerEntity> near = new HashMap();
      if (module != null && module.isEnabled() && module.others.on() && !KNOWN.isEmpty()) {
         List<PlayerEntity> players = new ArrayList();

         for (PlayerEntity p : client.world.getPlayers()) {
            if (p != client.player && p.squaredDistanceTo(client.player) <= 2304.0 && NAME.matcher(p.getName().getString()).matches() && is(p)) {
               players.add(p);
            }
         }

         if (players.size() > 30) {
            players.sort(Comparator.comparingDouble(px -> px.squaredDistanceTo(client.player)));
         }

         for (PlayerEntity p : players.subList(0, Math.min(30, players.size()))) {
            near.put(p.getName().getString(), p);
            if (hiddenByServer(p)) {
               Emotes.remote(p, null, 0L, 0.0F);
            }
         }
      }

      String names = String.join(",", sorted(near.keySet()));
      if (!names.equals(askedFor) && now >= nextAsk) {
         forget();
         askedFor = names;
      }

      if (!askedFor.isEmpty() && waiting == null && now >= nextAsk) {
         nextAsk = now + 1000L;
         CompletableFuture<JsonObject> request = get("emotki=" + askedFor + "&od=" + revision, 30);
         waiting = request;
         request.whenCompleteAsync((reply, error) -> {
            if (waiting == request) {
               waiting = null;
               if (error == null && reply.get("e") instanceof JsonObject found && reply.get("r") instanceof JsonPrimitive r && r.isNumber()) {
                  revision = r.getAsLong();
                  if (client.world != null) {
                     for (PlayerEntity px : client.world.getPlayers()) {
                        String name = px.getName().getString();
                        if (px != client.player && ("," + askedFor + ",").contains("," + name + ",")) {
                           dance(px, found.get(name));
                        }
                     }
                  }
               } else {
                  nextAsk = Util.getMeasuringTimeMs() + 15000L;
               }
            }
         }, client);
      }
   }

   private static void dance(PlayerEntity p, JsonElement emote) {
      String id = null;
      long ms = 0L;
      if (emote instanceof JsonObject o
         && o.get("id") instanceof JsonPrimitive i
         && o.get("ms") instanceof JsonPrimitive m
         && m.isNumber()
         && !hiddenByServer(p)) {
         id = i.getAsString();
         ms = Math.clamp(m.getAsLong(), 0L, 86400000L);
      }

      Emotes.remote(p, id != null && EMOTE.matcher(id).matches() ? id : null, ms, p.bodyYaw);
   }

   private static List<String> sorted(Collection<String> names) {
      List<String> out = new ArrayList(names);
      out.sort(null);
      return out;
   }

   private static CompletableFuture<JsonObject> get(String query, int seconds) {
      try {
         HttpRequest request = HttpRequest.newBuilder(URI.create("https://flyclient.eu/api/stroje?" + query))
            .timeout(Duration.ofSeconds(seconds))
            .header("Accept", "application/json")
            .GET()
            .build();
         CompletableFuture<HttpResponse<InputStream>> sent = WebsiteConnection.http().sendAsync(request, BodyHandlers.ofInputStream());
         CompletableFuture<JsonObject> read = sent.thenApply(FlyPlayers::read);
         read.whenComplete((ok, error) -> {
            if (read.isCancelled()) {
               sent.cancel(true);
            } else if (error != null) {
               WifiVisualsClient.LOGGER.debug("Fly Client's website is unavailable", error);
            }
         });
         return read;
      } catch (RuntimeException e) {
         return CompletableFuture.failedFuture(e);
      }
   }

   private static JsonObject read(HttpResponse<InputStream> response) {
      try {
         InputStream in = (InputStream)response.body();

         JsonObject var3;
         try {
            byte[] bytes = in.readNBytes(65537);
            if (response.statusCode() != 200 || bytes.length > 65536) {
               throw new IOException("Status " + response.statusCode());
            }

            var3 = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (Throwable var5) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (in != null) {
            in.close();
         }

         return var3;
      } catch (IOException e) {
         throw new UncheckedIOException(e);
      }
   }

   @Environment(EnvType.CLIENT)
   private record Known(boolean fly, Map<String, String> outfit, Map<String, String> rest, long at, long until) {
   }
}
