package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.modules.camera.CameraTweaks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Camera.class)
public abstract class CameraMixin {
   @Shadow
   protected abstract void setPos(double var1, double var3, double var5);

   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Inject(method = "update", at = @At("TAIL"))
   private void wifi$livePreview(CallbackInfo ci) {
      double[] c = LivePreview.camera();
      if (c != null) {
         this.setRotation((float)c[3], (float)c[4]);
         if (c[5] > 0.5) {
            this.setPos(c[0], c[1], c[2]);
         }
      }
   }

   @ModifyVariable(method = "clipToSpace", at = @At("HEAD"), argsOnly = true)
   private float wifi$distance(float distance) {
      CameraTweaks c = CameraTweaks.active();
      return c != null ? c.distance(distance) : distance;
   }
}
