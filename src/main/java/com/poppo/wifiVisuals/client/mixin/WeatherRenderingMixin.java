package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.ambience.AmbientParticles;
import com.poppo.wifiVisuals.client.modules.ambience.BetterRain;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WeatherRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(WeatherRendering.class)
public abstract class WeatherRenderingMixin {
   @Inject(method = "renderPrecipitation(Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/util/math/Vec3d;IFLjava/util/List;Ljava/util/List;)V", at = @At("HEAD"))
   private void wifi$precipitation(
      VertexConsumerProvider vertexConsumers, Vec3d pos, int range, float gradient, List<?> rainPieces, List<?> snowPieces, CallbackInfo ci
   ) {
      boolean ours = BetterRain.render(pos, gradient);
      if (ours) {
         rainPieces.clear();
      }

      if (AmbientParticles.hidesVanillaSnow() || ours && BetterRain.replacesSnow()) {
         snowPieces.clear();
      }
   }
}
