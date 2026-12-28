package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public abstract class WorldPhaseMixin {
   @Inject(method = "renderWorld", at = @At("HEAD"))
   private void wifi$worldStart(CallbackInfo ci) {
      Cosmetics.worldPass(true);
   }

   @Inject(method = "renderWorld", at = @At("RETURN"))
   private void wifi$worldEnd(CallbackInfo ci) {
      Cosmetics.worldPass(false);
   }
}
