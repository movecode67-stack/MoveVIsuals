package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Events;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.modules.camera.CameraTweaks;
import com.poppo.wifiVisuals.client.modules.camera.ViewRatio;
import com.poppo.wifiVisuals.client.modules.camera.Zoom;
import com.poppo.wifiVisuals.client.modules.world.CleanView;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   @Inject(method = "render", at = @At("HEAD"))
   private void wifi$frame(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
      Frame.tick();
   }

   @Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), require = 0)
   private void wifi$viewRatio(float fov, CallbackInfoReturnable<Matrix4f> cir) {
      float s = ViewRatio.stretch();
      if (s != 1.0F && cir.getReturnValue() != null) {
         ((Matrix4f)cir.getReturnValue()).m00(((Matrix4f)cir.getReturnValue()).m00() * s);
      }
   }

   @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
   private void wifi$zoom(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      float mul = Zoom.fovMultiplier() * CameraFx.fovMultiplier();
      if (mul != 1.0F) {
         cir.setReturnValue(cir.getReturnValueF() * mul);
      }
   }

   @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
   private void wifi$noHurtCam(MatrixStack matrices, float tickDelta, CallbackInfo ci) {
      CameraFx.applyShake(matrices);
      CameraTweaks c = CameraTweaks.active();
      if (c != null && c.noHurtCam.on()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderHand", at = @At("RETURN"))
   private void wifi$handRendered(CallbackInfo ci) {
      PostFx.handRendered();
   }

   @Inject(method = "renderHand", at = @At("HEAD"), cancellable = true)
   private void wifi$hideHand(Camera camera, float tickDelta, Matrix4f positionMatrix, CallbackInfo ci) {
      if (Zoom.hidesHand()) {
         ci.cancel();
      } else {
         PostFx.beforeHand();
      }
   }

   @Redirect(method = "renderWorld", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;lerp(FFF)F", ordinal = 0), require = 0)
   private float wifi$nausea(float delta, float start, float end) {
      CleanView c = CleanView.active();
      return c != null && c.nausea.on() ? 0.0F : MathHelper.lerp(delta, start, end);
   }

   @Inject(
      method = "renderWorld",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/WorldRenderer;render(Lnet/minecraft/client/util/ObjectAllocator;Lnet/minecraft/client/render/RenderTickCounter;ZLnet/minecraft/client/render/Camera;Lnet/minecraft/client/render/GameRenderer;Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V",
         shift = Shift.AFTER
      )
   )
   private void wifi$afterWorld(RenderTickCounter tickCounter, CallbackInfo ci) {
      PostFx.afterWorld(Mc.tickDelta(tickCounter));
      Events.onAfterPost(Mc.tickDelta(tickCounter));
   }

   @Inject(method = "renderWorld", at = @At("RETURN"))
   private void wifi$afterHand(RenderTickCounter tickCounter, CallbackInfo ci) {
      PostFx.afterHand();
   }
}
