package com.poppo.wifiVisuals.client.core;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;

@Environment(EnvType.CLIENT)
final class AdminKick {
   private AdminKick() {
   }

   static void apply(MinecraftClient client) {
      ClientPlayNetworkHandler handler = client.getNetworkHandler();
      if (handler != null && client.player != null && !client.isInSingleplayer()) {
         handler.getConnection().disconnect(Text.translatable("wifi.kick.message"));
      }
   }
}
