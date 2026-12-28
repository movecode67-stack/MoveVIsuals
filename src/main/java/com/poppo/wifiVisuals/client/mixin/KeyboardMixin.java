package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.Input;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Keyboard.class)
public abstract class KeyboardMixin {
   @Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
   private void wifi$onKey(long window, int key, int scancode, int action, int modifiers, CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (action == 1 && mc.currentScreen == null && window == mc.getWindow().getHandle()) {
         if (Input.keyPressed(key, scancode)) {
            ci.cancel();
         }
      }
   }
}
