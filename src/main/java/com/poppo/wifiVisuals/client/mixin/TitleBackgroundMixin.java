package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Environment(EnvType.CLIENT)
@Mixin(TitleScreen.class)
public abstract class TitleBackgroundMixin extends Screen {
   protected TitleBackgroundMixin(Text title) {
      super(title);
   }

   @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/TitleScreen;renderPanoramaBackground(Lnet/minecraft/client/gui/DrawContext;F)V"))
   private void wifi$titleBackground(TitleScreen screen, DrawContext context, float delta) {
      if (!MenuBackground.render(context)) {
         this.renderPanoramaBackground(context, delta);
      }
   }
}
