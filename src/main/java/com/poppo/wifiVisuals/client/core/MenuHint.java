package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.client.network.ClientPlayNetworkHandler;

@Environment(EnvType.CLIENT)
public final class MenuHint {
   private static final long DELAY = 4000L;
   private static ClientPlayNetworkHandler connection;
   private static long joinedAt;

   private MenuHint() {
   }

   static void tick(MinecraftClient client) {
      if (Wifi.menuHintPending()) {
         ClientPlayNetworkHandler handler = client.getNetworkHandler();
         if (client.player != null && client.world != null && handler != null) {
            long now = Util.getMeasuringTimeMs();
            if (handler != connection) {
               connection = handler;
               joinedAt = now;
            }

            if (now - joinedAt >= 4000L && client.currentScreen == null) {
               Wifi.menuHintDone();
               ChatLine.say(client, line());
            }
         } else {
            connection = null;
         }
      }
   }

   static MutableText line() {
      if (ClickGuiModule.OPEN_MENU.isUnbound()) {
         return ChatLine.text(Lang.get("wifi.hint.menu_unbound"));
      }

      String key = ClickGuiModule.OPEN_MENU.getBoundKeyLocalizedText().getString();
      return ChatLine.format("wifi.hint.menu_key", ChatLine.strong(key)).append(ChatLine.text(" " + Lang.get("wifi.hint.menu_key.change")));
   }
}
