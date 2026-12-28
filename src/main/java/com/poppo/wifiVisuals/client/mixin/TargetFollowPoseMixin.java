package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.hud.TargetHud;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(EntityRenderDispatcher.class)
public abstract class TargetFollowPoseMixin {
   @Inject(
      method = "render(Lnet/minecraft/entity/Entity;DDDFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/EntityRenderer;)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(DDD)V", ordinal = 0, shift = Shift.AFTER)
   )
   private void wifi$captureTargetPose(
      Entity entity,
      double x,
      double y,
      double z,
      float tickDelta,
      MatrixStack matrices,
      VertexConsumerProvider consumers,
      int light,
      EntityRenderer<?, ?> renderer,
      CallbackInfo ci
   ) {
      TargetHud.captureFollowPose(entity, matrices.peek().getPositionMatrix(), entity.getWidth(), entity.getHeight());
   }
}
