package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

/** LueMC / MoveCode and Sabrina capes, shared between MoveVisuals users through a small server. */
public final class MoveCapes {
   private static final String DEFAULT_SERVER = "http://83.168.94.243:40069/capes";
   private static ModeSetting choice;
   private static String luemcId = "";
   private static String sabrinaId = "";
   private static volatile String myName = "";
   private static volatile String myCape = "cape_off";
   private static volatile long seenAt;
   private static volatile Map<String, String> others = Map.of();
   private static Thread sync;

   /** Puts both capes into the cape gallery as the player's own files. */
   public static void init(Module capes) {
      try {
         choice = (ModeSetting) capes.getClass().getField("texture").get(capes);
         luemcId = install("gallery_luemc.png", "LueMC MoveCode");
         sabrinaId = install("gallery_sabrina.png", "Sabrina");
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private static String install(String resource, String label) throws Exception {
      byte[] png;
      try (InputStream in = MoveCapes.class.getResourceAsStream("/assets/move-visuals/textures/capes_move/" + resource)) {
         png = in.readAllBytes();
      }
      String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png));
      Path dir = FabricLoader.getInstance().getConfigDir().resolve("move-visuals").resolve("capes").resolve("own");
      Files.createDirectories(dir);
      Path file = dir.resolve(hash + "-" + label + ".png");
      if (!Files.exists(file)) {
         Files.write(file, png);
      }
      return "own_" + hash;
   }

   public static Identifier capeFor(AbstractClientPlayerEntity player) {
      if (com.poppo.wifiVisuals.client.license.License.ok && choice != null && !skipped()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         String name = player.getNameForScoreboard();
         String cape;
         if (mc.player != null && player == mc.player) {
            String id = choice.get();
            cape = id.equals(luemcId) ? "luemc" : id.equals(sabrinaId) ? "sabrina" : "cape_off";
            myName = name;
            myCape = cape;
            seenAt = System.currentTimeMillis();
            start();
         } else {
            cape = others.get(name.toLowerCase());
         }
         Identifier texture = texture(cape);
         if (texture != null) {
            return texture;
         }
      }
      return CustomCapes.capeFor(player);
   }

   /** CustomCapes sets this flag while it asks for the untouched vanilla cape. */
   private static boolean skipped() {
      try {
         Field f = CustomCapes.class.getDeclaredField("original");
         f.setAccessible(true);
         return f.getBoolean(null);
      } catch (Exception e) {
         return false;
      }
   }

   private static Identifier texture(String cape) {
      if ("sabrina".equals(cape)) {
         return Identifier.of("move-visuals", "textures/capes_move/sabrina.png");
      }
      if (!"luemc".equals(cape)) {
         return null;
      }
      /* 6 s loop: LueMC spins, flashes into MoveCode and back */
      long frame = System.currentTimeMillis() % 6000L / 80L;
      return Identifier.of("move-visuals", "textures/capes_move/luemc/" + frame + ".png");
   }

   private static synchronized void start() {
      if (sync != null) {
         return;
      }
      sync = new Thread(MoveCapes::loop, "MoveVisuals capes");
      sync.setDaemon(true);
      sync.start();
   }

   private static void loop() {
      HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
      Pattern entry = Pattern.compile("\"([a-z0-9_]{1,16})\"\\s*:\\s*\"(luemc|sabrina)\"");
      while (true) {
         try {
            if (System.currentTimeMillis() - seenAt < 30000L && myName.matches("[A-Za-z0-9_]{1,16}")) {
               Path file = Path.of("config", "move-visuals", "serwer-pelerynek.txt");
               String url = Files.exists(file) ? Files.readString(file).trim() : DEFAULT_SERVER;
               String body = "{\"nick\":\"" + myName + "\",\"cape\":\"" + myCape + "\"}";
               HttpResponse<String> res = http.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(8L))
                  .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                  HttpResponse.BodyHandlers.ofString());
               if (res.statusCode() == 200) {
                  Map<String, String> found = new HashMap<>();
                  Matcher m = entry.matcher(res.body());
                  while (m.find()) {
                     found.put(m.group(1), m.group(2));
                  }
                  others = found;
               }
            }
         } catch (Exception ignored) {
            /* no server: only your own cape is shown */
         }
         try {
            Thread.sleep(15000L);
         } catch (InterruptedException e) {
            return;
         }
      }
   }
}
