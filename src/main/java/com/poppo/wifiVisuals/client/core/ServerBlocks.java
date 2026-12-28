package com.poppo.wifiVisuals.client.core;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.network.ServerAddress;

@Environment(EnvType.CLIENT)
public final class ServerBlocks {
   private static final long DELAY = 5000L;

   private ServerBlocks() {
   }

   public static boolean blocked(ServerAddress address) {
      return PinnedServers.isBlocked(address);
   }

   public static void showBlocked(Screen parent, MinecraftClient client, Screen connecting) {
      client.setScreen(connecting);
      Thread thread = new Thread(() -> {
         try {
            Thread.sleep(5000L);
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
         }

         client.execute(() -> {
            if (client.currentScreen == connecting) {
               client.setScreen(new DisconnectedScreen(parent, Text.translatable("wifi.block.title"), Text.translatable("wifi.block.reason")));
            }
         });
      }, "MoveVisuals block");
      thread.setDaemon(true);
      thread.start();
   }
}
