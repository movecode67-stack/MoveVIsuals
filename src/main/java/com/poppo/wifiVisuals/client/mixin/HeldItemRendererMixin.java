package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.HandDraw;
import com.poppo.wifiVisuals.client.core.util.SmoothEating;
import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import com.poppo.wifiVisuals.client.modules.camera.ViewModel;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {
   @Shadow
   private ItemStack mainHand;
   @Shadow
   private ItemStack offHand;

   @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), require = 0)
   private void wifi$hand(
      AbstractClientPlayerEntity player,
      float tickProgress,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      VertexConsumerProvider queue,
      int light,
      CallbackInfo ci
   ) {
      SwingAnimations.begin(player, hand, item, tickProgress, matrices);
   }

   @Inject(
      method = "renderFirstPersonItem",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ModelTransformationMode;ZLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V"
      ),
      require = 0
   )
   private void wifi$visibleArm(
      AbstractClientPlayerEntity player,
      float tickProgress,
      float pitch,
      Hand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      MatrixStack matrices,
      VertexConsumerProvider queue,
      int light,
      CallbackInfo ci
   ) {
      HandDraw.arm(player, hand == Hand.field_5808 ? player.getMainArm() : player.getMainArm().getOpposite(), item, matrices, queue, light);
   }

   @Inject(method = "applyEquipOffset", at = @At("TAIL"), require = 0)
   private void wifi$viewModel(MatrixStack matrices, Arm arm, float equipProgress, CallbackInfo ci) {
      ViewModel.apply(matrices, arm);
   }

   @Shadow
   protected abstract void applyEquipOffset(MatrixStack var1, Arm var2, float var3);

   @Inject(method = "swingArm", at = @At("HEAD"), cancellable = true, require = 0)
   private void wifi$swing(float swingProgress, float equipProgress, MatrixStack matrices, int armX, Arm arm, CallbackInfo ci) {
      SwingAnimations s = SwingAnimations.active();
      if (s != null && SwingAnimations.replacing()) {
         this.applyEquipOffset(matrices, arm, equipProgress);
         s.apply(matrices, arm);
         ci.cancel();
      }
   }

   @Redirect(method = "updateHeldItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;getAttackCooldownProgress(F)F"), require = 0)
   private float wifi$noDip(ClientPlayerEntity player, float tickDelta) {
      return SwingAnimations.blocksDip() ? 1.0F : player.getAttackCooldownProgress(tickDelta);
   }

   @Inject(method = "updateHeldItems", at = @At("HEAD"), require = 0)
   private void wifi$smoothEating(CallbackInfo ci) {
      ClientPlayerEntity p = MinecraftClient.getInstance().player;
      if (p != null) {
         SmoothEating.tick(p);
         if (SmoothEating.onlyEaten(this.mainHand, p.getMainHandStack())) {
            this.mainHand = p.getMainHandStack();
         }

         if (SmoothEating.onlyEaten(this.offHand, p.getOffHandStack())) {
            this.offHand = p.getOffHandStack();
         }

         if (SwingAnimations.hidesEquip(true)) {
            this.mainHand = p.getMainHandStack();
         }

         if (SwingAnimations.hidesEquip(false)) {
            this.offHand = p.getOffHandStack();
         }
      }
   }

   @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V", at = @At("HEAD"), require = 0)
   private void wifi$noSway(float tickDelta, MatrixStack matrices, Immediate queue, ClientPlayerEntity player, int light, CallbackInfo ci) {
      if (SwingAnimations.hidesSway()) {
         player.renderPitch = player.lastRenderPitch = player.getPitch(tickDelta);
         player.renderYaw = player.lastRenderYaw = player.getYaw(tickDelta);
      }
   }

   @Redirect(method = "renderFirstPersonItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;isUsingItem()Z", ordinal = 1), require = 0)
   private boolean wifi$eatingUsing(AbstractClientPlayerEntity player) {
      return player.isUsingItem() || SmoothEating.holding(player);
   }

   @Redirect(method = "renderFirstPersonItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getItemUseTimeLeft()I", ordinal = 2), require = 0)
   private int wifi$eatingTimeLeft(AbstractClientPlayerEntity player) {
      return SmoothEating.holding(player) ? 1 : player.getItemUseTimeLeft();
   }

   @Redirect(
      method = "renderFirstPersonItem",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/AbstractClientPlayerEntity;getActiveHand()Lnet/minecraft/util/Hand;", ordinal = 1),
      require = 0
   )
   private Hand wifi$eatingHand(AbstractClientPlayerEntity player) {
      return SmoothEating.holding(player) ? SmoothEating.hand() : player.getActiveHand();
   }

   @Redirect(method = "applyEatOrDrinkTransformation", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerEntity;getItemUseTimeLeft()I"), require = 0)
   private int wifi$eatingPose(PlayerEntity player) {
      return SmoothEating.useTimeLeft(player, player.getItemUseTimeLeft());
   }
}
