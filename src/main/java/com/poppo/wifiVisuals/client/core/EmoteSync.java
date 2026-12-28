package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class EmoteSync {
   private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Pattern EMOTE = Pattern.compile("[a-z0-9_]{1,32}");
   private static final Pattern SERVER_ID = Pattern.compile("[0-9a-f]{40}");
   private static final int NEAR = 48;
   private static final int BATCH = 40;
   private static final int REPLY_LIMIT = 8192;
   private static final long BUSY = 1500L;
   private static final long QUIET = 2500L;
   private static final long AGAIN = 60000L;
   private static long told;
   private static long tellAgain;
   private static long nextTell;
   private static long nextAsk;
   private static long blockedUntil;
   private static boolean telling;
   private static boolean asking;
   private static boolean proved;

   private EmoteSync() {
   }

   static void tick(MinecraftClient client, long now) {
      EmotesModule module = Wifi.modules() == null ? null : Wifi.modules().get(EmotesModule.class);
      if (module != null && client.world != null && client.player != null && now >= blockedUntil) {
         boolean ask = module.others.on() && !asking && now >= nextAsk;
         boolean tell = !telling && now >= nextTell && (Emotes.selfStart() != told || told != 0L && now >= tellAgain);
         if (ask || tell) {
            Map<String, PlayerEntity> near = new HashMap();
            boolean flyNear = false;

            for (PlayerEntity p : client.world.getPlayers()) {
               if (p != client.player && near.size() != 40 && !(p.squaredDistanceTo(client.player) > 2304.0)) {
                  if (!WifiBadge.has(p.getUuid())) {
                     flyNear |= FlyPlayers.is(p);
                  } else {
                     String name = p.getName().getString();
                     if (NAME.matcher(name).matches()) {
                        near.put(name, p);
                     }
                  }
               }
            }

            if (tell && (!near.isEmpty() || flyNear || told != 0L && Emotes.selfStart() == 0L)) {
               tell(client, now, false);
            }

            if (ask) {
               if (near.isEmpty()) {
                  nextAsk = now + 500L;
               } else {
                  ask(client, near, now);
               }
            }
         }
      }
   }

   public static void forget() {
      nextTell = 0L;
      nextAsk = 0L;
   }

   private static void tell(MinecraftClient client, long now, boolean prove) {
      String name = client.getSession().getUsername();
      String secret = name != null && NAME.matcher(name).matches() ? CapeSync.key() : null;
      if (secret == null) {
         nextTell = now + 300000L;
      } else {
         long start = Emotes.selfStart();
         JsonObject body = new JsonObject();
         body.addProperty("name", name);
         body.addProperty("key", secret);
         body.addProperty("emote", start == 0L ? "" : Emotes.selfId());
         body.addProperty("ms", Emotes.selfMs());
         body.addProperty("yaw", Math.floorMod(Math.round(Emotes.selfYaw()), 360));
         telling = true;
         Predicate<String> join = prove ? Mc.sessionJoin() : null;
         CompletableFuture<WebsiteConnection.Reply> request = join == null
            ? WebsiteConnection.post("v1/emotes/set", body, true)
            : WebsiteConnection.post("v1/capes/challenge", new JsonObject(), true).thenComposeAsync(reply -> {
               String server = reply.body().has("server") ? reply.body().get("server").getAsString() : "";
               if (SERVER_ID.matcher(server).matches() && join.test(server)) {
                  body.addProperty("server", server);
               }

               return WebsiteConnection.post("v1/emotes/set", body, false);
            }, WebsiteConnection.NETWORK);
         request.exceptionally(error -> WebsiteConnection.Reply.failed()).thenAcceptAsync(reply -> {
            telling = false;
            long then = Util.getMeasuringTimeMs();
            int status = reply.status();
            if (status == 200 || status == 201) {
               told = start;
               tellAgain = then + 60000L;
            } else if (status == 403 && !proved) {
               proved = true;
               tell(client, then, true);
            } else if (status == 403) {
               told = start;
               nextTell = then + 300000L;
            } else {
               refused(reply, then, true);
            }
         }, client);
      }
   }

   private static void ask(MinecraftClient client, Map<String, PlayerEntity> near, long now) {
      JsonArray names = new JsonArray();
      near.keySet().forEach(names::add);
      JsonObject body = new JsonObject();
      body.add("names", names);
      asking = true;
      WebsiteConnection.post("v1/emotes/near", body, true, 8192).exceptionally(error -> WebsiteConnection.Reply.failed()).thenAcceptAsync(reply -> {
         asking = false;
         long then = Util.getMeasuringTimeMs();
         if (reply.status() == 200 && reply.body().get("emotes") instanceof JsonObject found) {
            near.forEach((name, player) -> {
               if (!player.isRemoved()) {
                  String id = null;
                  long ms = 0L;
                  float yaw = 0.0F;
                  if (found.get(name) instanceof JsonObject emote) {
                     try {
                        id = emote.get("id").getAsString();
                        ms = Math.clamp(emote.get("ms").getAsLong(), 0L, 86400000L);
                        yaw = emote.get("yaw").getAsFloat();
                     } catch (RuntimeException e) {
                        id = null;
                     }
                  }

                  Emotes.remote(player, id != null && EMOTE.matcher(id).matches() ? id : null, ms, yaw);
               }
            });
            nextAsk = then + (!Emotes.othersDancing() && !Emotes.selfDancing() ? 2500L : 1500L);
         } else {
            refused(reply, then, false);
         }
      }, client);
   }

   private static void refused(WebsiteConnection.Reply reply, long now, boolean telling) {
      if (reply.status() == 404) {
         blockedUntil = now + 600000L;
      }

      long next = now + Math.max(15000L, reply.retryAfter());
      if (telling) {
         nextTell = next;
      } else {
         nextAsk = next;
      }
   }
}
