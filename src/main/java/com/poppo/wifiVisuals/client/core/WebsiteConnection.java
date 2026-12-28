package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import java.io.IOException;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpClient.Version;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpRequest.Builder;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;

@Environment(EnvType.CLIENT)
public final class WebsiteConnection {
   static final String ORIGIN = "http://off.invalid";
   private static final URI API = URI.create("http://off.invalid/api/");
   private static final boolean STATISTICS = Boolean.parseBoolean(System.getProperty("wifivisuals.statistics", "true"));
   private static final Pattern NICK = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Pattern DOMAIN = Pattern.compile("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])");
   private static final Set<String> PRIVATE_SUFFIXES = Set.of(
      new String[]{
         "local", "lan", "localhost", "internal", "invalid", "test", "example", "onion", "arpa", "home", "localdomain", "intranet", "private", "corp"
      }
   );
   private static final int MAX_REPLY = 2048;
   private static final String MINECRAFT_VERSION = installedVersion("minecraft");
   private static final String MOD_VERSION = installedVersion("move-visuals");
   private static final long HEARTBEAT = 30000L;
   private static final long FIRST_RETRY = 5000L;
   private static final long MAX_RETRY = 60000L;
   private static final long MAX_RETRY_AFTER = 300000L;
   private static final SecureRandom RANDOM = new SecureRandom();
   static final ExecutorService NETWORK = Executors.newFixedThreadPool(2, task -> {
      Thread thread = new Thread(task, "MoveVisuals website");
      thread.setDaemon(true);
      return thread;
   });
   private static String presenceToken;
   private static long nextCheck;
   private static long nextHeartbeat;
   private static String requestedHost;
   private static String requestedName;
   private static boolean requestedMultiplayer;
   private static String rejectedHost;
   private static CompletableFuture<WebsiteConnection.Reply> heartbeat;
   private static long retryDelay = 5000L;
   private static boolean stopping;
   private static String capePollKey;
   private static long capeDeadline;
   private static long nextCapePoll;
   private static String capeWorn;
   private static CompletableFuture<WebsiteConnection.Reply> capeRequest;
   private static volatile boolean linked;
   private static volatile long linkUntil;

   private WebsiteConnection() {
   }

   static HttpClient http() {
      return WebsiteConnection.Http.CLIENT;
   }

   static void tick(MinecraftClient client) {
      long now = Util.getMeasuringTimeMs();
      if (!stopping) {
         Updater.tick(client, now);
         tickGallery(now);
         PinnedServers.tick(now);
         CapeSync.tick(client, now);
         EmoteSync.tick(client, now);
         FlyPlayers.tick(client, now);
         Capes capes = Wifi.modules() == null ? null : Wifi.modules().get(Capes.class);
         if (capes != null) {
            capes.tickWebsiteCape();
         }

         if (STATISTICS && now >= nextCheck) {
            nextCheck = now + 500L;
            ServerInfo entry = client.getCurrentServerEntry();
            if (entry == null && client.getNetworkHandler() != null) {
               entry = client.getNetworkHandler().getServerInfo();
            }

            boolean onServer = client.player != null && client.world != null && !client.isInSingleplayer() && client.getNetworkHandler() != null;
            String host = onServer && entry != null && !entry.isLocal() && !entry.isRealm() ? serverDomain(entry.address) : null;
            updatePresence(client, host, nick(client), onServer, now);
         }
      }
   }

   private static String nick(MinecraftClient client) {
      String name = client.getSession() == null ? null : client.getSession().getUsername();
      return name != null && NICK.matcher(name).matches() ? name : null;
   }

   private static void updatePresence(MinecraftClient client, String host, String name, boolean multiplayer, long now) {
      if (heartbeat != null) {
         if (!heartbeat.isDone()) {
            return;
         }

         WebsiteConnection.Reply reply = (WebsiteConnection.Reply)heartbeat.join();
         heartbeat = null;
         if (reply.status() == 200) {
            nextHeartbeat = now + 30000L - ThreadLocalRandom.current().nextLong(3000L);
            retryDelay = 5000L;
            if (reply.body().get("kick") instanceof JsonObject) {
               AdminKick.apply(client);
            }

            if (reply.body().get("update") instanceof JsonPrimitive update && update.isNumber()) {
               Updater.require(update.getAsLong(), now);
            }
         } else if (reply.status() == 400 && requestedHost != null) {
            rejectedHost = requestedHost;
            nextHeartbeat = now;
         } else {
            nextHeartbeat = now + Math.max(retryDelay, reply.retryAfter());
            retryDelay = Math.min(60000L, retryDelay * 2L);
         }
      }

      if (host != null && host.equals(rejectedHost)) {
         host = null;
      }

      boolean changed = !Objects.equals(requestedHost, host) || !Objects.equals(requestedName, name) || requestedMultiplayer != multiplayer;
      if (presenceToken == null || now >= nextHeartbeat || changed && retryDelay <= 5000L) {
         if (presenceToken == null) {
            presenceToken = token();
         }

         requestedHost = host;
         requestedName = name;
         requestedMultiplayer = multiplayer;
         heartbeat = sendPresence(host, name, multiplayer, true);
      }
   }

   private static CompletableFuture<WebsiteConnection.Reply> sendPresence(String host, String name, boolean multiplayer, boolean online) {
      JsonObject payload = new JsonObject();
      payload.addProperty("session", presenceToken);
      payload.addProperty("server", host);
      payload.addProperty("online", online);
      payload.addProperty("mc", MINECRAFT_VERSION);
      payload.addProperty("mod", MOD_VERSION);
      if (Updater.ownBuild() > 0L) {
         payload.addProperty("build", Updater.ownBuild());
      }

      if (online) {
         payload.addProperty("multiplayer", multiplayer);
      }

      if (name != null) {
         payload.addProperty("name", name);
      }

      return post("v1/presence", payload, true);
   }

   private static String installedVersion(String id) {
      return (String)FabricLoader.getInstance().getModContainer(id).map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   static void stop() {
      stopping = true;
      Updater.stop();
      if (presenceToken != null) {
         CompletableFuture<? extends Object> previous = heartbeat == null ? CompletableFuture.completedFuture(null) : heartbeat;
         CompletableFuture<WebsiteConnection.Reply> leave = previous.thenCompose(ignored -> sendPresence(null, null, false, false));
         leave.completeOnTimeout(null, 400L, TimeUnit.MILLISECONDS).join();
      }
   }

   private static void tickGallery(long now) {
      if (capePollKey != null && capeRequest == null && now >= nextCapePoll) {
         if (now >= capeDeadline) {
            dropLink();
         } else {
            JsonObject payload = new JsonObject();
            String key = capePollKey;
            payload.addProperty("poll", key);
            capeRequest = post("v1/capes/poll", payload, true);
            capeRequest.thenAcceptAsync(
               reply -> {
                  capeRequest = null;
                  if (key.equals(capePollKey)) {
                     JsonObject body = reply.body();
                     if (reply.status() == 404) {
                        boolean was = linked;
                        dropLink();
                        if (was) {
                           CapeSync.linkChanged(false);
                        }
                     } else {
                        long at = Util.getMeasuringTimeMs();
                        if (reply.status() == 200) {
                           JsonElement cape = body.get("cape");
                           if (cape != null && cape.isJsonPrimitive()) {
                              String id = cape.getAsString();
                              if (!id.equals(capeWorn)) {
                                 capeWorn = id;
                                 Wifi.modules().<Capes>get(Capes.class).equipWebsiteCape(id);
                              }
                           }

                           JsonElement typed = body.get("linked");
                           JsonElement seconds = body.get("seconds");
                           if (typed != null
                              && typed.isJsonPrimitive()
                              && typed.getAsBoolean()
                              && seconds != null
                              && seconds.isJsonPrimitive()
                              && seconds.getAsJsonPrimitive().isNumber()) {
                              linkUntil = at + Math.clamp(seconds.getAsLong(), 0, 3600) * 1000;
                              capeDeadline = linkUntil;
                              if (!linked) {
                                 linked = true;
                                 CapeSync.linkChanged(true);
                              }
                           }
                        }

                        nextCapePoll = at + (reply.status() == 200 ? (linked ? 4000L : 2000L) : Math.max(5000L, reply.retryAfter()));
                     }
                  }
               },
               MinecraftClient.getInstance()
            );
         }
      }
   }

   static void followLink(String poll, long millis) {
      long now = Util.getMeasuringTimeMs();
      capePollKey = poll;
      capeWorn = null;
      linked = false;
      linkUntil = 0L;
      capeDeadline = now + millis;
      nextCapePoll = now + 2000L;
   }

   static void dropLink() {
      capePollKey = null;
      linked = false;
      linkUntil = 0L;
   }

   static boolean linked() {
      return linked;
   }

   static long linkUntil() {
      return linkUntil;
   }

   static String serverDomain(String address) {
      if (address != null && address.length() <= 265) {
         String host = address.strip().toLowerCase(Locale.ROOT);
         int colon = host.indexOf(58);
         if (colon >= 0) {
            if (!host.substring(colon + 1).matches("[0-9]{1,5}")) {
               return null;
            }

            host = host.substring(0, colon);
         }

         if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
         }

         if (host.length() <= 253 && DOMAIN.matcher(host).matches()) {
            return PRIVATE_SUFFIXES.contains(host.substring(host.lastIndexOf(46) + 1)) ? null : host;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   static String token() {
      byte[] bytes = new byte[32];
      RANDOM.nextBytes(bytes);
      return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
   }

   static CompletableFuture<WebsiteConnection.Reply> post(String endpoint, JsonObject payload, boolean retry) {
      return post(endpoint, payload, retry, 2048);
   }

   static CompletableFuture<WebsiteConnection.Reply> get(String endpoint, int limit) {
      return CompletableFuture.supplyAsync(() -> {
         int attempt = 0;

         while (attempt < 2) {
            try {
               return send(endpoint, null, limit);
            } catch (HttpTimeoutException e) {
               break;
            } catch (IOException var5) {
               attempt++;
            } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
               break;
            } catch (RuntimeException e) {
               break;
            }
         }

         WifiVisualsClient.LOGGER.debug("The MoveVisuals website is unavailable");
         return WebsiteConnection.Reply.failed();
      }, NETWORK);
   }

   static CompletableFuture<WebsiteConnection.Reply> post(String endpoint, JsonObject payload, boolean retry, int limit) {
      byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
      return CompletableFuture.supplyAsync(() -> {
         int attempt = 0;

         while (true) {
            try {
               return send(endpoint, body, limit);
            } catch (HttpTimeoutException e) {
            } catch (IOException e) {
               if (retry && attempt <= 0) {
                  attempt++;
                  continue;
               }
            } catch (InterruptedException e) {
               Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
            }

            WifiVisualsClient.LOGGER.debug("The MoveVisuals website is unavailable");
            return WebsiteConnection.Reply.failed();
         }
      }, NETWORK);
   }

   private static WebsiteConnection.Reply send(String endpoint, byte[] body, int limit) throws IOException, InterruptedException {
      Builder builder = HttpRequest.newBuilder(API.resolve(endpoint))
         .timeout(Duration.ofSeconds(8L))
         .header("Accept", "application/json")
         .header("User-Agent", "WiFiVisuals");
      HttpRequest request = body == null
         ? builder.GET().build()
         : builder.header("Content-Type", "application/json").POST(BodyPublishers.ofByteArray(body)).build();
      HttpResponse<InputStream> response = WebsiteConnection.Http.CLIENT.send(request, BodyHandlers.ofInputStream());
      InputStream input = (InputStream)response.body();

      byte[] bytes;
      try {
         bytes = input.readNBytes(limit + 1);
      } catch (Throwable var13) {
         if (input != null) {
            try {
               input.close();
            } catch (Throwable var12) {
               var13.addSuppressed(var12);
            }
         }

         throw var13;
      }

      if (input != null) {
         input.close();
      }

      int status = response.statusCode();
      long retryAfter = (Long)response.headers()
         .firstValue("Retry-After")
         .filter(value -> value.matches("[0-9]{1,6}"))
         .map(value -> Math.min(300000L, Long.parseLong(value) * 1000L))
         .orElse(0L);
      boolean ok = status >= 200 && status < 300;
      JsonObject json = bytes.length > limit ? null : object(bytes);
      if (!ok) {
         return new WebsiteConnection.Reply(status, json == null ? new JsonObject() : json, retryAfter);
      } else {
         return json == null ? WebsiteConnection.Reply.failed() : new WebsiteConnection.Reply(status, json, retryAfter);
      }
   }

   private static JsonObject object(byte[] bytes) {
      try {
         JsonElement json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
         return json.isJsonObject() ? json.getAsJsonObject() : null;
      } catch (RuntimeException e) {
         return null;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Http {
      static final HttpClient CLIENT = create();

      private static HttpClient create() {
         java.net.http.HttpClient.Builder builder = HttpClient.newBuilder()
            .version(Version.HTTP_1_1)
            .followRedirects(Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(5L));
         ProxySelector proxies = ProxySelector.getDefault();
         if (proxies != null) {
            builder.proxy(proxies);
         }

         return builder.build();
      }
   }

   @Environment(EnvType.CLIENT)
   record Reply(int status, JsonObject body, long retryAfter) {
      static WebsiteConnection.Reply failed() {
         return new WebsiteConnection.Reply(0, new JsonObject(), 0L);
      }
   }
}
