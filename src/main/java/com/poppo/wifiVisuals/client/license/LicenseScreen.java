package com.poppo.wifiVisuals.client.license;

import com.poppo.wifiVisuals.client.gui.MenuStyle;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

public class LicenseScreen extends Screen {
   private static final float W = 520.0F;
   private static final float H = 276.0F;
   private final Screen parent;
   private String text = License.saved();
   private float s = 1.0F;
   private float left;
   private float top;

   public LicenseScreen() {
      this(null);
   }

   public LicenseScreen(Screen var1) {
      super(Text.literal("Licencja"));
      this.parent = var1;
   }

   public void renderBackground(DrawContext var1, int var2, int var3, float var4) {
      var1.fill(0, 0, this.width, this.height, -1610612736);
   }

   private static boolean in(float var0, float var1, float var2, float var3, float var4, float var5) {
      return var0 >= var2 && var0 < var2 + var4 && var1 >= var3 && var1 < var3 + var5;
   }

   private void button(DrawContext var1, String var2, float var3, float var4, float var5, float var6, float var7, boolean var8) {
      boolean var9 = in(var6, var7, var3, var4, var5, 32.0F);
      if (var8) {
         Ui.gradV(var1, var3, var4, var5, 32.0F, 9.0F, var9 ? -8026747 : -9211021, var9 ? -9408400 : -10461088);
      } else {
         Ui.rect(var1, var3, var4, var5, 32.0F, 9.0F, var9 ? -13882324 : -14869219);
      }

      Ui.stroke(var1, var3, var4, var5, 32.0F, 9.0F, 0.85F, var8 ? 1358954495 : 587202559);
      Ui.textCenter(var1, Fonts.DISPLAY, var2, var3 + var5 / 2.0F, var4 + 16.0F, 10.0F, -1);
   }

   public void render(DrawContext var1, int var2, int var3, float var4) {
      this.renderBackground(var1, var2, var3, var4);
      Ui.resetState();
      this.s = Math.min(1.6F, Math.min(this.width / 536.0F, this.height / 292.0F));
      this.left = (this.width - 520.0F * this.s) / 2.0F;
      this.top = (this.height - 276.0F * this.s) / 2.0F;
      float var5 = (var2 - this.left) / this.s;
      float var6 = (var3 - this.top) / this.s;
      Ui.push(var1);
      Ui.translate(var1, this.left, this.top);
      Ui.scale(var1, this.s, this.s);
      Ui.shadow(var1, 0.0F, 7.0F, 520.0F, 276.0F, 16.0F, 28.0F, -1342177280);
      Ui.gradV(var1, 0.0F, 0.0F, 520.0F, 276.0F, 16.0F, -15066598, -15658735);
      Ui.stroke(var1, 0.0F, 0.0F, 520.0F, 276.0F, 16.0F, 0.85F, 570425343);
      MenuStyle.logo(var1, 22.0F, 17.0F, 39.0F);
      Ui.textMid(var1, Fonts.DISPLAY, "Wklej licencję", 70.0F, 28.0F, 16.0F, -789517);
      Ui.textMid(var1, Fonts.REGULAR, "Klucz dostaniesz od bota na Discordzie.", 70.0F, 45.0F, 7.6F, -4868683);
      Ui.rect(var1, 22.0F, 76.0F, 476.0F, 112.0F, 12.0F, -14737633);
      Ui.stroke(var1, 22.0F, 76.0F, 476.0F, 112.0F, 12.0F, 0.85F, 587202559);
      Ui.textMid(var1, Fonts.DISPLAY, "Klucz licencji", 40.0F, 96.0F, 10.0F, -1);
      Ui.rect(var1, 40.0F, 110.0F, 440.0F, 38.0F, 9.0F, -15592942);
      Ui.stroke(var1, 40.0F, 110.0F, 440.0F, 38.0F, 9.0F, 1.2F, this.text.isEmpty() ? 822083583 : -1862270977);
      String var7 = System.currentTimeMillis() / 500L % 2L == 0L ? "_" : "";
      Ui.textCenter(
         var1,
         Fonts.DISPLAY,
         this.text.isEmpty() ? "XXXX-XXXX-XXXX-XXXX" : this.text + (this.text.length() < 19 ? var7 : ""),
         260.0F,
         129.0F,
         13.0F,
         this.text.isEmpty() ? -10855846 : -1
      );
      Ui.textCenter(var1, Fonts.REGULAR, License.status.isEmpty() ? "Ctrl+V wkleja klucz" : License.status, 260.0F, 169.0F, 8.0F, -3618616);
      Ui.textMid(var1, Fonts.REGULAR, "Enter  Aktywuj      Esc  Zamknij", 24.0F, 230.0F, 8.0F, -6645094);
      this.button(var1, "Wklej", 266.0F, 214.0F, 100.0F, var5, var6, false);
      this.button(var1, License.busy ? "Sprawdzam..." : (License.ok ? "Gotowe" : "Aktywuj"), 376.0F, 214.0F, 122.0F, var5, var6, true);
      Ui.pop(var1);
   }

   private void add(String var1) {
      this.text = this.text + var1.toUpperCase().replaceAll("[^A-Z0-9-]", "");
      if (this.text.length() > 19) {
         this.text = this.text.substring(0, 19);
      }
   }

   private void paste() {
      String var1 = MinecraftClient.getInstance().keyboard.getClipboard();
      if (var1 != null) {
         this.text = "";
         this.add(var1.trim());
      }
   }

   private void submit() {
      if (License.ok) {
         this.close();
      } else if (!this.text.isEmpty()) {
         License.check(this.text);
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 != 0) {
         return true;
      }

      float var6 = (float)(var1 - this.left) / this.s;
      float var7 = (float)(var3 - this.top) / this.s;
      if (in(var6, var7, 266.0F, 214.0F, 100.0F, 32.0F)) {
         this.paste();
      }

      if (in(var6, var7, 376.0F, 214.0F, 122.0F, 32.0F)) {
         this.submit();
      }

      return true;
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 256 || var1 == 96) {
         this.close();
         return true;
      }

      if (var1 == 257 || var1 == 335) {
         this.submit();
         return true;
      }

      if (var1 == 259) {
         if ((var3 & 2) != 0) {
            this.text = "";
         } else if (!this.text.isEmpty()) {
            this.text = this.text.substring(0, this.text.length() - 1);
         }

         return true;
      } else if (var1 == 86 && (var3 & 10) != 0) {
         this.paste();
         return true;
      } else {
         return true;
      }
   }

   public boolean charTyped(char var1, int var2) {
      this.add(String.valueOf(var1));
      return true;
   }

   public void close() {
      MinecraftClient.getInstance().setScreen(this.parent);
   }

   public boolean shouldPause() {
      return false;
   }
}
