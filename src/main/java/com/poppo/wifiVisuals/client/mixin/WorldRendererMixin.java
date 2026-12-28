package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.SkyColors;
import com.poppo.wifiVisuals.client.modules.ambience.Ambience;
import com.poppo.wifiVisuals.client.modules.hud.TargetHud;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.Camera;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.ObjectAllocator;
import net.minecraft.client.render.DimensionEffects.SkyType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
   @Shadow
   private ClientWorld world;

   @Inject(method = "render", at = @At("RETURN"))
   private void wifi$finishFollowWorld(CallbackInfo ci) {
      TargetHud.finishFollowWorld();
   }

   @Inject(method = "render", at = @At("HEAD"))
   private void wifi$captureMatrices(
      ObjectAllocator allocator,
      RenderTickCounter tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      GameRenderer gameRenderer,
      Matrix4f positionMatrix,
      Matrix4f projectionMatrix,
      CallbackInfo ci
   ) {
      PostFx.capture(positionMatrix, projectionMatrix);
      TargetHud.beginFollowWorld();
      if (this.world != null) {
         float td = tickCounter.getTickDelta(false);
         int sky = SkyColors.argb(this.world.getSkyColor(camera.getPos(), td));
         if (Ambience.active()) {
            sky = Ambience.get().tintSky(sky);
         }

         SkyState.skyColor = sky;
         SkyState.starBrightness = this.world.getStarBrightness(td);
         SkyState.rainGradient = 1.0F - this.world.getRainGradient(td);
         SkyState.overworldSky = this.world.getDimensionEffects().getSkyType() == SkyType.NORMAL;
      }
   }
}
