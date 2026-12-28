package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.multiplayer.DirectConnectScreen;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(Screen.class)
public abstract class MenuScreenBackgroundMixin {
   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void wifi$menuBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      Object screen = this;
      if ((MinecraftClient.getInstance().world == null || screen instanceof DirectConnectScreen || screen instanceof ConnectScreen) && MenuBackground.render(context)) {
         ci.cancel();
      }
   }
}
