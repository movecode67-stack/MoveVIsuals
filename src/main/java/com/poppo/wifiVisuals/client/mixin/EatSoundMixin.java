package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.EatSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.UseAction;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Environment(EnvType.CLIENT)
@Mixin(ConsumableComponent.class)
public abstract class EatSoundMixin {
   @Redirect(method = "spawnParticlesAndPlaySound", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;playSound(Lnet/minecraft/sound/SoundEvent;FF)V"))
   private void wifi$eatSound(
      LivingEntity eater, SoundEvent sound, float volume, float pitch, Random random, LivingEntity user, ItemStack stack, int particles
   ) {
      if (((ConsumableComponent)this).useAction() == UseAction.field_8950) {
         EatSounds.playBite(eater, stack, sound, volume, pitch, particles == 16);
      } else {
         eater.playSound(sound, volume, pitch);
      }
   }
}
