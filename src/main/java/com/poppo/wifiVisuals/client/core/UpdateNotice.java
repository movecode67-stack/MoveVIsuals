package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.core.util.Lang;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.client.network.ClientPlayNetworkHandler;

@Environment(EnvType.CLIENT)
public final class UpdateNotice {
   private static final String DOWNLOAD = "http://off.invalid/#pobierz";
   private static final long DELAY = 3000L;
   private static final long PATIENCE = 20000L;
   private static ClientPlayNetworkHandler connection;
   private static long joinedAt;
   private static boolean pending;
   private static boolean announced;

   private UpdateNotice() {
   }

   static void tick(MinecraftClient client) {
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      if (client.player != null && client.world != null && handler != null) {
         long now = Util.getMeasuringTimeMs();
         if (handler != connection) {
            connection = handler;
            joinedAt = now;
            pending = !client.isInSingleplayer();
            if (pending) {
               Updater.refresh(now);
            }
         }

         if (now - joinedAt >= 3000L) {
            if (Updater.installing() && !announced) {
               announced = true;
               pending = false;
               String version = Updater.installingVersion();
               ChatLine.say(
                  client,
                  version == null ? ChatLine.text(Lang.get("wifi.update.ready")) : ChatLine.format("wifi.update.ready_version", ChatLine.strong(version))
               );
            } else if (pending) {
               if (Updater.answeredAt() >= joinedAt || now - joinedAt >= 20000L) {
                  pending = false;
                  if (Updater.outdated() && !Updater.installing()) {
                     ChatLine.say(client, available(Updater.latestVersion(), Updater.ownVersion()));
                  }
               }
            }
         }
      } else {
         connection = null;
         pending = false;
      }
   }

   static MutableText available(String latest, String own) {
      MutableText line = latest == null
         ? ChatLine.text(Lang.get("wifi.update.available_any"))
         : ChatLine.format("wifi.update.available", ChatLine.strong(latest));
      if (latest != null && !own.isEmpty()) {
         line.append(ChatLine.format("wifi.update.yours", Text.literal(own).styled(style -> style.withColor(16777215))));
      } else if (latest != null) {
         line.append(ChatLine.text("."));
      }

      return line.append(ChatLine.text(" "))
         .append(ChatLine.link(Lang.get("wifi.update.download"), "http://off.invalid/#pobierz", Lang.get("wifi.update.download.tip")));
   }
}
