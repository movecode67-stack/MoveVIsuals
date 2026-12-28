package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.PinnedServers;
import com.poppo.wifiVisuals.client.gui.PinnedServerList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.network.ServerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ServerList.class)
public abstract class PinnedServerPersistenceMixin {
   @Inject(method = "updateServerListEntry", at = @At("HEAD"), cancellable = true)
   private static void wifi$keepBuiltInServerTransient(ServerInfo info, CallbackInfo ci) {
      if (PinnedServerList.isBuiltIn(info) || info instanceof PinnedServers.Pinned) {
         ci.cancel();
      }
   }
}
