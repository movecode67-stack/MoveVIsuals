package com.poppo.wifiVisuals.client.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.gui.PinnedServerList;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.ServerInfo.ServerType;

@Environment(EnvType.CLIENT)
public final class PinnedServers {
   private static final URI CATALOG = URI.create("http://off.invalid/assets/community/catalog.json");
   private static final Path CACHE = FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("pinned-servers.json");
   private static final Pattern ADDRESS = Pattern.compile("(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z](?:[a-z0-9-]{0,61}[a-z0-9])(?::[0-9]{1,5})?");
   private static final int MAX = 10;
   private static final int LIMIT = 262144;
   private static final long REFRESH = 300000L;
   private static final long SOON = 10000L;
   private static final ExecutorService NETWORK = Executors.newSingleThreadExecutor(task -> {
      Thread thread = new Thread(task, "MoveVisuals pinned servers");
      thread.setDaemon(true);
      return thread;
   });
   private static volatile List<PinnedServers.Entry> entries;
   private static volatile Set<String> blocked;
   private static volatile boolean fetching;
   private static volatile boolean wanted;
   private static volatile int version;
   private static boolean started;
   private static long lastStart;

   private PinnedServers() {
   }

   public static int version() {
      return version;
   }

   static void tick(long now) {
      if (!fetching) {
         boolean due = !started || now - lastStart >= 300000L || wanted && now - lastStart >= 10000L;
         if (due) {
            started = true;
            wanted = false;
            lastStart = now;
            fetching = true;
            CompletableFuture.supplyAsync(PinnedServers::fetch, NETWORK).whenComplete((result, error) -> {
               if (result != null) {
                  boolean changed = !result.pinned().equals(entries);
                  entries = result.pinned();
                  blocked = result.blocked();
                  if (changed) {
                     version++;
                  }

                  store(result);
               }

               fetching = false;
            });
         }
      }
   }

   public static boolean isBlocked(ServerAddress address) {
      Set<String> set = blocked;
      if (set == null) {
         PinnedServers.Catalog cache = cached();
         entries = cache.pinned();
         blocked = set = cache.blocked();
      }

      if (!set.isEmpty() && address != null) {
         int port = address.getPort();
         String host = address.getAddress();
         if (host == null) {
            return false;
         }

         host = host.toLowerCase(Locale.ROOT);
         if (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
         }

         return set.contains(host) || port != 25565 && set.contains(host + ":" + port);
      } else {
         return false;
      }
   }

   public static List<PinnedServers.Pinned> activePins() {
      wanted = true;
      List<PinnedServers.Entry> list = entries;
      if (list == null) {
         PinnedServers.Catalog cache = cached();
         entries = list = cache.pinned();
         blocked = cache.blocked();
      }

      List<PinnedServers.Pinned> pins = new ArrayList();
      Set<String> seen = new HashSet();
      long now = System.currentTimeMillis();

      for (PinnedServers.Entry entry : list) {
         if (!entry.ended(now) && seen.add(normalize(entry.address))) {
            pins.add(new PinnedServers.Pinned(entry.hideName ? "§6★" : "§6★ §r" + entry.name, entry.address));
         }
      }

      return pins;
   }

   public static String normalize(String address) {
      if (address == null) {
         return "";
      }

      String host = address.strip().toLowerCase(Locale.ROOT);
      int colon = host.indexOf(58);
      String suffix = "";
      if (colon >= 0 && colon == host.lastIndexOf(58)) {
         String digits = host.substring(colon + 1);
         if (!digits.matches("[0-9]{1,5}")) {
            return host;
         }

         int port = Integer.parseInt(digits);
         if (port != 25565) {
            suffix = ":" + port;
         }

         host = host.substring(0, colon);
      }

      if (host.endsWith(".")) {
         host = host.substring(0, host.length() - 1);
      }

      return host + suffix;
   }

   private static PinnedServers.Catalog parse(String json) {
      List<PinnedServers.Entry> pinned = new ArrayList();
      Set<String> blockedSet = new LinkedHashSet();
      long now = System.currentTimeMillis();
      JsonElement parsed = JsonParser.parseString(json);
      JsonObject root = parsed.isJsonObject() ? parsed.getAsJsonObject() : null;
      JsonElement servers = root != null ? root.get("servers") : parsed;
      if (servers instanceof JsonArray) {
         for (JsonElement element : (JsonArray)servers) {
            if (element instanceof JsonObject item) {
               boolean hideName = item.get("hide_name") instanceof JsonPrimitive flag && flag.isBoolean() && flag.getAsBoolean();
               String name = hideName ? "" : string(item, "name").replaceAll("§.?", "").replaceAll("\\p{Cntrl}", "").strip();
               String address = cleanAddress(string(item, "address"));
               long until = item.get("until") instanceof JsonPrimitive end && end.isNumber() ? end.getAsLong() : 0L;
               until = until > 0L && until < 9223372036854775L ? until * 1000L : 0L;
               if ((hideName || !name.isEmpty() && name.length() <= 40) && address != null && !normalize(address).equals(PinnedServerList.OFFICIAL_ADDRESS)) {
                  PinnedServers.Entry entry = new PinnedServers.Entry(name, address, hideName, until);
                  if (!entry.ended(now)) {
                     pinned.add(entry);
                     if (pinned.size() == 10) {
                        break;
                     }
                  }
               }
            }
         }
      }

      if (root != null) {
         JsonElement var20 = root.get("blocked");
         if (var20 instanceof JsonArray) {
            for (JsonElement element : (JsonArray)var20) {
               String raw = element.isJsonPrimitive() ? element.getAsString() : (element instanceof JsonObject item ? string(item, "address") : "");
               String address = cleanAddress(raw);
               if (address != null) {
                  blockedSet.add(address);
               }

               if (blockedSet.size() == 200) {
                  break;
               }
            }
         }
      }

      return new PinnedServers.Catalog(pinned, Set.copyOf(blockedSet));
   }

   private static String cleanAddress(String value) {
      String address = value.strip().toLowerCase(Locale.ROOT);
      if (address.endsWith(".")) {
         address = address.substring(0, address.length() - 1);
      }

      if (!ADDRESS.matcher(address).matches()) {
         return null;
      }

      int colon = address.indexOf(58);
      if (colon >= 0) {
         int port = Integer.parseInt(address.substring(colon + 1));
         if (port < 1 || port > 65535) {
            return null;
         }

         if (port == 25565) {
            address = address.substring(0, colon);
         }
      }

      return address;
   }

   private static String string(JsonObject item, String key) {
      JsonElement value = item.get(key);
      return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
   }

   private static PinnedServers.Catalog fetch() {
      try {
         HttpsURLConnection http = (HttpsURLConnection)CATALOG.toURL().openConnection();

         try {
            http.setInstanceFollowRedirects(false);
            http.setConnectTimeout(5000);
            http.setReadTimeout(5000);
            http.setRequestProperty("User-Agent", "WiFiVisuals");
            if (http.getResponseCode() != 200) {
               return null;
            }

            InputStream input = http.getInputStream();

            PinnedServers.Catalog var13;
            label125: {
               try {
                  byte[] bytes = input.readNBytes(262145);
                  if (bytes.length > 262144) {
                     var13 = null;
                     break label125;
                  }

                  var13 = parse(new String(bytes, StandardCharsets.UTF_8));
               } catch (Throwable var10) {
                  if (input != null) {
                     try {
                        input.close();
                     } catch (Throwable var9) {
                        var10.addSuppressed(var9);
                     }
                  }

                  throw var10;
               }

               if (input != null) {
                  input.close();
               }

               return var13;
            }

            if (input != null) {
               input.close();
            }

            return var13;
         } finally {
            http.disconnect();
         }
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.debug("Site server list unavailable", e);
         return null;
      }
   }

   private static PinnedServers.Catalog cached() {
      try {
         return Files.isRegularFile(CACHE, new LinkOption[0]) && Files.size(CACHE) <= 262144L
            ? parse(Files.readString(CACHE, StandardCharsets.UTF_8))
            : new PinnedServers.Catalog(List.of(), Set.of());
      } catch (IOException | RuntimeException e) {
         return new PinnedServers.Catalog(List.of(), Set.of());
      }
   }

   private static void store(PinnedServers.Catalog catalog) {
      JsonArray servers = new JsonArray();

      for (PinnedServers.Entry entry : catalog.pinned()) {
         JsonObject item = new JsonObject();
         item.addProperty("name", entry.hideName ? entry.address : entry.name);
         item.addProperty("address", entry.address);
         if (entry.hideName) {
            item.addProperty("hide_name", true);
         }

         if (entry.until > 0L) {
            item.addProperty("until", entry.until / 1000L);
         }

         servers.add(item);
      }

      JsonArray blockedArray = new JsonArray();

      for (String address : catalog.blocked()) {
         blockedArray.add(address);
      }

      JsonObject root = new JsonObject();
      root.add("servers", servers);
      root.add("blocked", blockedArray);

      try {
         Files.createDirectories(CACHE.getParent(), new FileAttribute[0]);
         Path temp = Files.createTempFile(CACHE.getParent(), "pinned-", ".tmp", new FileAttribute[0]);

         try {
            Files.writeString(temp, root.toString(), StandardCharsets.UTF_8, new OpenOption[0]);
            Files.move(temp, CACHE, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
         } finally {
            Files.deleteIfExists(temp);
         }
      } catch (IOException e) {
         WifiVisualsClient.LOGGER.debug("Could not cache pinned servers", e);
      }
   }

   @Environment(EnvType.CLIENT)
   private record Catalog(List<PinnedServers.Entry> pinned, Set<String> blocked) {
   }

   @Environment(EnvType.CLIENT)
   private record Entry(String name, String address, boolean hideName, long until) {
      boolean ended(long now) {
         return this.until > 0L && this.until <= now;
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Loaded {
      int wifi$pinnedVersion();
   }

   @Environment(EnvType.CLIENT)
   public static final class Pinned extends ServerInfo {
      Pinned(String name, String address) {
         super(name, address, ServerType.field_45611);
      }
   }
}
