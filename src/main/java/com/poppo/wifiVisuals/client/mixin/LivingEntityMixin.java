package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
   private void wifi$swingDuration(CallbackInfoReturnable<Integer> cir) {
      SwingAnimations s = SwingAnimations.active();
      if (s != null && this == MinecraftClient.getInstance().player) {
         cir.setReturnValue(s.swingDuration(cir.getReturnValueI()));
      }
   }

   @Inject(method = "onDamaged", at = @At("HEAD"))
   private void wifi$damaged(DamageSource source, CallbackInfo ci) {
      KillEffects.hurt((LivingEntity)this, source);
   }

   @Inject(method = "handleStatus", at = @At("HEAD"))
   private void wifi$deathStatus(byte status, CallbackInfo ci) {
      if (status == 3) {
         KillEffects.diedStatus((LivingEntity)this);
      }
   }

   @Inject(method = "addDeathParticles", at = @At("HEAD"), cancellable = true)
   private void wifi$noDeathPoof(CallbackInfo ci) {
      if (KillEffects.hides((LivingEntity)this)) {
         ci.cancel();
      }
   }
}
