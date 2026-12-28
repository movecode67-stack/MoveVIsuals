package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.screen.ScreenTexts;

@Environment(EnvType.CLIENT)
public final class MenuBackgroundPreviewScreen extends CompatScreen {
   private final Screen parent;
   private final MenuBackground module;

   public MenuBackgroundPreviewScreen(Screen parent, MenuBackground module) {
      super(Lang.text("wifi.module.menu_background.preview"));
      this.parent = parent;
      this.module = module;
   }

   protected void init() {
      this.addDrawableChild(
         ButtonWidget.builder(ScreenTexts.DONE, button -> this.close())
            .dimensions(this.width / 2 - 50, this.height - 39, 100, 20)
            .build()
      );
   }

   public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
      Ui.resetState();
      this.module.drawPreview(context, this.module.background.get(), 0.0F, 0.0F, this.width, this.height);
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      String mode = this.module.background.get();
      String label = this.module.hasPreview(mode) ? this.module.background.modeName(mode) : Lang.text("wifi.mode.no_files").getString();
      int labelWidth = this.textRenderer.getWidth(label) + 20;
      Ui.rect(context, (this.width - labelWidth) * 0.5F, this.height - 61, labelWidth, 16.0F, 8.0F, -1156969974);
      context.drawCenteredTextWithShadow(this.textRenderer, label, this.width / 2, this.height - 57, -1);
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }
}
