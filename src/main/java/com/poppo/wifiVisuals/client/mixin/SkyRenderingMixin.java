package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.ambience.Ambience;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.client.render.SkyRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(SkyRendering.class)
public abstract class SkyRenderingMixin {
   @Unique
   private boolean wifi$tinting;

   @Inject(method = "renderSky(FFF)V", at = @At("HEAD"), cancellable = true)
   private void wifi$topSky(float red, float green, float blue, CallbackInfo ci) {
      if (CustomSky.renderSky()) {
         ci.cancel();
      } else if (!this.wifi$tinting && Ambience.active()) {
         int t = Ambience.get().tintSky(ColorHelper.fromFloats(1.0F, red, green, blue));
         this.wifi$tinting = true;

         try {
            ((SkyRendering)this).renderSky(ColorHelper.getRedFloat(t), ColorHelper.getGreenFloat(t), ColorHelper.getBlueFloat(t));
         } finally {
            this.wifi$tinting = false;
         }

         ci.cancel();
      }
   }

   @Inject(method = "renderGlowingSky", at = @At("HEAD"), cancellable = true)
   private void wifi$glowingSky(CallbackInfo ci) {
      if (CustomSky.replacesVanilla()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSkyDark", at = @At("HEAD"), cancellable = true)
   private void wifi$skyDark(CallbackInfo ci) {
      if (CustomSky.replacesVanilla()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderStars", at = @At("HEAD"), cancellable = true)
   private void wifi$stars(CallbackInfo ci) {
      if (CustomSky.hidesStars()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSun", at = @At("HEAD"), cancellable = true)
   private void wifi$sun(CallbackInfo ci) {
      if (CustomSky.hidesSun()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderMoon", at = @At("HEAD"), cancellable = true)
   private void wifi$moon(CallbackInfo ci) {
      if (CustomSky.hidesSun()) {
         ci.cancel();
      }
   }
}
