package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.wardrobe.CosmeticDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.util.Identifier;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.model.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(PlayerEntityRenderer.class)
public abstract class GloveMixin {
   @Inject(method = "renderArm", at = @At("TAIL"))
   private void wifi$glove(MatrixStack matrices, VertexConsumerProvider buffers, int light, Identifier skin, ModelPart arm, boolean sleeve, CallbackInfo ci) {
      boolean right = arm == ((PlayerEntityModel)((PlayerEntityRenderer)this).getModel()).rightArm;
      CosmeticDraw.hand((layer, shape) -> shape.accept(buffers.getBuffer(layer)), matrices, light, arm, right);
   }
}
