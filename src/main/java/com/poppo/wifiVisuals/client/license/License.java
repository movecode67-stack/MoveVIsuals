package com.poppo.wifiVisuals.client.license;

import com.poppo.wifiVisuals.client.core.Input;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.gui.ClickGuiScreen;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;

public final class License {
   static final String URL = "http://83.168.94.243:40068/api/licencja/sprawdz";
   static final Path FILE = Path.of("config", new String[]{"move-visuals", "licencja.txt"});
   public static volatile boolean ok;
   public static volatile boolean busy;
   public static volatile String status = "";
   private static boolean started;
   private static boolean shown;

   static String saved() {
      try {
         return Files.readString(FILE).trim();
      } catch (Exception var1) {
         return "";
      }
   }

   public static synchronized void start() {
      if (!started) {
         MinecraftClient var0 = MinecraftClient.getInstance();
         if (var0 != null && var0.getSession() != null) {
            started = true;
            String var1 = saved();
            if (!var1.isEmpty()) {
               check(var1);
            }
         }
      }
   }

   public static synchronized void check(String var0) {
      if (!busy) {
         busy = true;
         status = "Sprawdzam klucz...";
         Object var1 = MinecraftClient.getInstance().getSession().getUuidOrNull();
         if (var1 == null) {
            var1 = MinecraftClient.getInstance().getSession().getUsername();
         }

         String var2 = var0.trim().toUpperCase().replaceAll("[^A-Z0-9-]", "");
         String var3 = String.valueOf(var1).replaceAll("[^A-Za-z0-9_-]", "");
         String var4 = "{\"klucz\":\"" + var2 + "\",\"hwid\":\"" + var3 + "\",\"produkt\":\"movevisuals\"}";
         Thread var5 = new Thread(
            () -> {
               try {
                  HttpClient var2x = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8L)).build();
                  HttpResponse var3x = var2x.send(
                     HttpRequest.newBuilder(URI.create("http://83.168.94.243:40068/api/licencja/sprawdz"))
                        .timeout(Duration.ofSeconds(10L))
                        .header("Content-Type", "application/json")
                        .POST(BodyPublishers.ofString(var4))
                        .build(),
                     BodyHandlers.ofString()
                  );
                  if (var3x.statusCode() == 200 && ((String)var3x.body()).matches("(?s).*\"ok\"\\s*:\\s*true.*")) {
                     Files.createDirectories(FILE.getParent(), new FileAttribute[0]);
                     ok = true;
                     status = "Licencja aktywna";
                     Files.writeString(FILE, var2, new OpenOption[0]);
                  } else {
                     status = reason((String)var3x.body());
                  }
               } catch (Exception var7) {
                  status = "Brak połączenia z serwerem licencji";
               } finally {
                  busy = false;
               }
            },
            "move-license"
         );
         var5.setDaemon(true);
         var5.start();
      }
   }

   static String reason(String var0) {
      Matcher var1 = Pattern.compile("\"powod\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(var0);
      if (!var1.find()) {
         return "Klucz odrzucony";
      }

      Matcher var2 = Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(var1.group(1));
      return var2.replaceAll(var0x -> String.valueOf((char)Integer.parseInt(var0x.group(1), 16)));
   }

   public static void init() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)var0 -> {
         if (!shown && var0.currentScreen instanceof TitleScreen) {
            start();
            if (!busy) {
               shown = true;
               if (!ok) {
                  var0.setScreen(new LicenseScreen(var0.currentScreen));
               }
            }
         }
      });
   }

   public static boolean gate(boolean var0, boolean var1) {
      if (!started) {
         start();
      }

      return var0 && (ok || var1);
   }

   public static boolean openMenu(MinecraftClient var0) {
      start();
      Wifi.menuHintDone();
      var0.setScreen(ok ? Input.menuScreen() : new LicenseScreen());
      ClickGuiScreen.whoosh();
      return true;
   }

   public static boolean keyPressed(int var0, int var1) {
      MinecraftClient var2 = MinecraftClient.getInstance();
      return var0 == 96 && var2.player != null && var2.currentScreen == null ? openMenu(var2) : Input.keyPressed0(var0, var1);
   }
}
