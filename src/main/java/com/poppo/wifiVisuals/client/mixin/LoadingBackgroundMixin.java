package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DownloadingTerrainScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(DownloadingTerrainScreen.class)
public abstract class LoadingBackgroundMixin {
   @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
   private void wifi$loadingBackground(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
      if (MenuBackground.render(context)) {
         ci.cancel();
      }
   }
}
