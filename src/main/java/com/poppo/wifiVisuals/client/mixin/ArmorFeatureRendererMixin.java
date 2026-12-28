package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.world.HitColor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
   @Unique
   private int wifi$wearer = -1;

   @Inject(method = "method_17157(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V", at = @At("HEAD"), require = 0)
   private void wifi$armorStart(
      MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci
   ) {
      HitColor.beginArmor(state.hurt);
      this.wifi$wearer = state instanceof PlayerEntityRenderState player ? player.id : -1;
   }

   @Inject(method = "method_17157(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V", at = @At("RETURN"), require = 0)
   private void wifi$armorEnd(
      MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light, BipedEntityRenderState state, float limbAngle, float limbDistance, CallbackInfo ci
   ) {
      HitColor.endArmor();
      this.wifi$wearer = -1;
   }

   @Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true, require = 0)
   private void wifi$hatInsteadOfHelmet(
      MatrixStack matrices, VertexConsumerProvider vertexConsumers, ItemStack stack, EquipmentSlot slot, int light, BipedEntityModel<?> model, CallbackInfo ci
   ) {
      if (slot == EquipmentSlot.field_6169 && this.wifi$wearer >= 0 && Cosmetics.hidesHelmet(this.wifi$wearer)) {
         ci.cancel();
      }
   }
}
