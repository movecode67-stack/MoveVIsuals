package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.BreakTracker;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {
   @Inject(method = "setBlockBreakingInfo", at = @At("HEAD"))
   private void wifi$breaking(int entityId, BlockPos pos, int progress, CallbackInfo ci) {
      BreakTracker.update(entityId, pos, progress);
   }
}
