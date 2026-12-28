package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.ambience.Atmosphere;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import com.poppo.wifiVisuals.client.modules.ambience.Fog;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.render.BackgroundRenderer;

import net.minecraft.client.render.BackgroundRenderer.FogType;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(BackgroundRenderer.class)
public abstract class FogRendererMixin {
   @Inject(method = "getFogColor", at = @At("RETURN"))
   private static void wifi$fogColor(
      Camera camera, float tickDelta, ClientWorld world, int viewDistance, float skyDarkness, CallbackInfoReturnable<Vector4f> cir
   ) {
      CustomSky.tintVanillaFog((Vector4f)cir.getReturnValue(), camera);
      Fog.onVanillaFogColor((Vector4f)cir.getReturnValue(), camera);
   }

   @Inject(method = "applyFog", at = @At("RETURN"), cancellable = true)
   private static void wifi$hideFog(
      Camera camera, FogType fogType, Vector4f color, float viewDistance, boolean thickFog, float tickDelta, CallbackInfoReturnable<net.minecraft.client.render.Fog> cir
   ) {
      if (fogType == FogType.field_20946 && !thickFog) {
         if (camera.getSubmersionType() == CameraSubmersionType.field_27888) {
            if (!(camera.getFocusedEntity() instanceof LivingEntity le && (le.hasStatusEffect(StatusEffects.field_5919) || le.hasStatusEffect(StatusEffects.field_38092)))) {
               if (Fog.hidesVanillaFog() || Atmosphere.hidesVanillaFog()) {
                  net.minecraft.client.render.Fog f = (net.minecraft.client.render.Fog)cir.getReturnValue();
                  if (f != null && f != net.minecraft.client.render.Fog.DUMMY) {
                     cir.setReturnValue(
                        new net.minecraft.client.render.Fog(viewDistance * 0.985F, 100001.0F, f.comp_3011(), f.comp_3012(), f.comp_3013(), f.comp_3014(), f.comp_3015())
                     );
                  }
               }
            }
         }
      }
   }
}
