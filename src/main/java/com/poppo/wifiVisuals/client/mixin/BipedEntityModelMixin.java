package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.PlayerAnimations;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.util.Arm;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.model.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(BipedEntityModel.class)
public abstract class BipedEntityModelMixin {
   @Shadow
   @Final
   public ModelPart rightArm;
   @Shadow
   @Final
   public ModelPart leftArm;
   @Shadow
   @Final
   public ModelPart rightLeg;
   @Shadow
   @Final
   public ModelPart leftLeg;

   @Inject(method = "method_17087(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("HEAD"))
   private void wifi$noWalk(BipedEntityRenderState state, CallbackInfo ci) {
      if (state instanceof PlayerEntityRenderState p && PlayerAnimations.stopsWalk(p.id, wifi$special(p))) {
         p.limbAmplitudeMultiplier = 0.0F;
      }
   }

   @Inject(method = "method_17087(Lnet/minecraft/client/render/entity/state/BipedEntityRenderState;)V", at = @At("TAIL"))
   private void wifi$pose(BipedEntityRenderState state, CallbackInfo ci) {
      if (state instanceof PlayerEntityRenderState p) {
         PlayerAnimations.pose(
            p.id,
            wifi$special(p),
            p.age,
            p.handSwingProgress,
            p.preferredArm == Arm.field_6183,
            this.rightArm,
            this.leftArm,
            this.rightLeg,
            this.leftLeg
         );
      }
   }

   @Unique
   private static boolean wifi$special(PlayerEntityRenderState p) {
      return p.isSwimming || p.isGliding || p.isInPose(EntityPose.field_18078);
   }
}
