package com.poppo.wifiVisuals.client.compat;

import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public abstract class CompatScreen extends Screen {
   protected CompatScreen(Text title) {
      super(title);
   }

   protected boolean onMouseDown(double mx, double my, int button) {
      return false;
   }

   protected boolean onMouseDrag(double mx, double my, int button, double dx, double dy) {
      return false;
   }

   protected boolean onMouseUp(double mx, double my, int button) {
      return false;
   }

   protected boolean onKey(int key, int scancode, int mods) {
      return false;
   }

   protected boolean onChar(String text) {
      return false;
   }

   protected void onDropFiles(List<Path> paths) {
   }

   public void onFilesDropped(List<Path> paths) {
      this.onDropFiles(paths);
   }

   protected static boolean ctrl(int mods) {
      return (mods & 2) != 0;
   }

   protected void blur(DrawContext ctx, float delta) {
      this.applyBlur();
   }

   protected void backdrop(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.renderBackground(ctx, mouseX, mouseY, delta);
   }

   public boolean mouseClicked(double mouseX, double mouseY, int button) {
      return this.onMouseDown(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
   }

   public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
      return this.onMouseDrag(mouseX, mouseY, button, deltaX, deltaY) || super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
   }

   public boolean mouseReleased(double mouseX, double mouseY, int button) {
      return this.onMouseUp(mouseX, mouseY, button) || super.mouseReleased(mouseX, mouseY, button);
   }

   public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
      return this.onKey(keyCode, scanCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers);
   }

   public boolean charTyped(char chr, int modifiers) {
      return this.onChar(String.valueOf(chr)) || super.charTyped(chr, modifiers);
   }
}
