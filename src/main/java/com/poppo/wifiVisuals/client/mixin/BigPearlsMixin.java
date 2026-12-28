package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.BigPearls;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.FlyingItemEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.FlyingItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(FlyingItemEntityRenderer.class)
public abstract class BigPearlsMixin {
   @Inject(method = "method_62548(Lnet/minecraft/entity/Entity;Lnet/minecraft/client/render/entity/state/FlyingItemEntityRenderState;F)V", at = @At("TAIL"))
   private void wifi$identifyPearl(Entity entity, FlyingItemEntityRenderState state, float tickDelta, CallbackInfo ci) {
      ((BigPearls.RenderState)state).wifi$setPearl(entity.getType() == EntityType.field_6082);
   }

   @Redirect(
      method = "method_62550(Lnet/minecraft/client/render/entity/state/FlyingItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;scale(FFF)V")
   )
   private void wifi$pearlScale(MatrixStack matrix, float x, float y, float z, FlyingItemEntityRenderState state) {
      float scale = BigPearls.scale(((BigPearls.RenderState)state).wifi$isPearl());
      matrix.scale(x * scale, y * scale, z * scale);
   }
}
