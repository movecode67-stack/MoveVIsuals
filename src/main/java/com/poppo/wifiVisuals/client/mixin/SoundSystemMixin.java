package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import com.poppo.wifiVisuals.client.modules.entity.HitSounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(SoundSystem.class)
public abstract class SoundSystemMixin {
   @Inject(method = "stop()V", at = @At("HEAD"))
   private void wifi$stop(CallbackInfo ci) {
      CustomSounds.invalidate();
   }

   @Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)V", at = @At("HEAD"), cancellable = true)
   private void wifi$mute(SoundInstance sound, CallbackInfo ci) {
      if (sound != null && HitSounds.mutes(sound)) {
         ci.cancel();
      }
   }
}
