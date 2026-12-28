package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.render.world.HologramText;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(EntityRenderer.class)
public abstract class EntityLabelMixin {
   @Inject(method = "renderLabelIfPresent", at = @At("HEAD"), require = 0)
   private void wifi$labelStart(CallbackInfo ci) {
      HologramText.window(1);
   }

   @Inject(method = "renderLabelIfPresent", at = @At("RETURN"), require = 0)
   private void wifi$labelEnd(CallbackInfo ci) {
      HologramText.window(0);
   }
}
