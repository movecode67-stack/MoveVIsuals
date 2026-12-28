package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.PinnedServers;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.ServerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ServerList.class)
public abstract class ServerListMixin implements PinnedServers.Loaded {
   @Unique
   private int wifi$version = -1;

   @Inject(method = "loadFile", at = @At("RETURN"))
   private void wifi$rememberRevision(CallbackInfo ci) {
      this.wifi$version = PinnedServers.version();
   }

   @Override
   public int wifi$pinnedVersion() {
      return this.wifi$version;
   }
}
