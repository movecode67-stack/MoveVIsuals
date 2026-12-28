package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class EmoteMusic {
   private static final Pattern FILE = Pattern.compile("([a-z0-9_]{1,32})-([0-9a-f]{16})\\.wav");
   private static final int REPLY_LIMIT = 32768;
   private static final int MAX_BYTES = 8388608;
   private static final long LIST_AGAIN = 600000L;
   private static final long RETRY = 60000L;
   private static Map<String, EmoteMusic.Track> listed;
   private static Map<String, Path> kept;
   private static final Deque<String> WANTED = new ArrayDeque();
   private static final Map<String, Long> REFUSED = new HashMap();
   private static boolean listing;
   private static boolean loading;
   private static long nextList;

   private EmoteMusic() {
   }

   private static Path folder() {
      return FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("emote-music");
   }

   public static Path file(String id) {
      look();
      long now = Util.getMeasuringTimeMs();
      if (!listing && now >= nextList) {
         list(now);
      }

      Path have = (Path)kept.get(id);
      if (listed == null) {
         return have;
      }

      EmoteMusic.Track track = (EmoteMusic.Track)listed.get(id);
      if (track == null) {
         return null;
      }

      if (have != null && have.getFileName().toString().equals(name(id, track))) {
         return have;
      }

      if (!WANTED.contains(id) && now >= (Long)REFUSED.getOrDefault(id, 0L)) {
         WANTED.add(id);
      }

      next();
      return null;
   }

   public static void prepare(List<String> ids) {
      ids.forEach(EmoteMusic::file);
   }

   private static String name(String id, EmoteMusic.Track track) {
      return id + "-" + track.version + ".wav";
   }

   private static void look() {
      if (kept == null) {
         kept = new HashMap();
         Path dir = folder();
         if (Files.isDirectory(dir, new LinkOption[0])) {
            try {
               Stream<Path> files = Files.list(dir);

               try {
                  files.forEach(p -> {
                     Matcher m = FILE.matcher(p.getFileName().toString());
                     if (m.matches()) {
                        kept.put(m.group(1), p);
                     }
                  });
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
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.debug("Could not read the emote music", e);
            }
         }
      }
   }

   private static void list(long now) {
      listing = true;
      nextList = now + 60000L;
      WebsiteConnection.post("v1/emotes/music", new JsonObject(), true, 32768)
         .exceptionally(error -> WebsiteConnection.Reply.failed())
         .thenAcceptAsync(reply -> {
            listing = false;
            if (reply.status() == 404) {
               nextList = Util.getMeasuringTimeMs() + 600000L;
            }

            if (reply.status() == 200 && reply.body().get("music") instanceof JsonObject all) {
               HashMap var8 = new HashMap();

               for (Entry<String, JsonElement> e : all.entrySet()) {
                  try {
                     JsonObject o = ((JsonElement)e.getValue()).getAsJsonObject();
                     EmoteMusic.Track t = new EmoteMusic.Track(o.get("v").getAsString(), o.get("size").getAsLong());
                     if (FILE.matcher(name((String)e.getKey(), t)).matches() && t.size > 44L && t.size <= 8388608L) {
                        var8.put((String)e.getKey(), t);
                     }
                  } catch (RuntimeException var7) {
                  }
               }

               listed = var8;
               nextList = Util.getMeasuringTimeMs() + 600000L;
            }
         }, MinecraftClient.getInstance());
   }

   private static void next() {
      if (!loading && !WANTED.isEmpty()) {
         String id = (String)WANTED.peek();
         EmoteMusic.Track track = (EmoteMusic.Track)listed.get(id);
         if (track == null) {
            WANTED.remove();
         } else {
            loading = true;
            Path dir = folder();
            Path part = dir.resolve(id + ".part");
            Path file = dir.resolve(name(id, track));

            try {
               Files.createDirectories(dir, new FileAttribute[0]);
            } catch (IOException e) {
               WifiVisualsClient.LOGGER.debug("Could not create {}", dir, e);
            }

            HttpRequest request = HttpRequest.newBuilder(URI.create("http://off.invalid/assets/community/u/emote-" + name(id, track)))
               .timeout(Duration.ofSeconds(60L))
               .header("User-Agent", "WiFiVisuals")
               .GET()
               .build();
            WebsiteConnection.http().sendAsync(request, BodyHandlers.ofFile(part)).thenApplyAsync(reply -> {
               try {
                  if (reply.statusCode() == 200 && Files.size(part) == track.size && hash(part).equals(track.version)) {
                     Files.move(part, file, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
                     return true;
                  } else {
                     return false;
                  }
               } catch (IOException | GeneralSecurityException e) {
                  WifiVisualsClient.LOGGER.debug("Emote music {} was not kept", id, e);
                  return false;
               }
            }, WebsiteConnection.NETWORK).exceptionally(error -> false).thenAcceptAsync(done -> {
               loading = false;
               WANTED.remove(id);
               if (done) {
                  Path old = (Path)kept.put(id, file);
                  if (old != null && !old.equals(file)) {
                     delete(old);
                  }
               } else {
                  delete(part);
                  REFUSED.put(id, Util.getMeasuringTimeMs() + 60000L);
               }

               next();
            }, MinecraftClient.getInstance());
         }
      }
   }

   private static void delete(Path file) {
      try {
         Files.deleteIfExists(file);
      } catch (IOException var2) {
      }
   }

   private static String hash(Path file) throws IOException, GeneralSecurityException {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file))).substring(0, 16);
   }

   @Environment(EnvType.CLIENT)
   private record Track(String version, long size) {
   }
}
