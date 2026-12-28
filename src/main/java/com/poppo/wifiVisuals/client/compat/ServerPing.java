package com.poppo.wifiVisuals.client.compat;

import java.net.UnknownHostException;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.network.MultiplayerServerListPinger;

@Environment(EnvType.CLIENT)
public final class ServerPing {
   private ServerPing() {
   }

   public static void start(MultiplayerServerListPinger pinger, ServerInfo info, Runnable completed, boolean nativeTransport) throws UnknownHostException {
      pinger.add(info, () -> {}, completed);
   }
}
