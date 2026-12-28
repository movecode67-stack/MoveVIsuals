package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Input;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.hud.HudClicks;
import com.poppo.wifiVisuals.client.modules.camera.Zoom;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Mouse.class)
public abstract class MouseMixin {
   @Inject(method = "onMouseButton", at = @At("HEAD"), cancellable = true)
   private void wifi$onMouseButton(long window, int button, int action, int mods, CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (window == mc.getWindow().getHandle()) {
         if (mc.currentScreen == null) {
            if (Input.mouseButton(button, action == 1)) {
               ci.cancel();
            }
         } else {
            if (action == 1 && button == 0 && HudClicks.active() && HudClicks.click(Mc.mouseX(), Mc.mouseY())) {
               ci.cancel();
            }
         }
      }
   }

   @Inject(method = "onMouseScroll", at = @At("HEAD"), cancellable = true)
   private void wifi$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.currentScreen == null && Wifi.modules() != null) {
         Zoom zoom = Wifi.modules().get(Zoom.class);
         if (zoom != null && zoom.isZooming() && zoom.onScroll(vertical)) {
            ci.cancel();
         }
      }
   }
}
