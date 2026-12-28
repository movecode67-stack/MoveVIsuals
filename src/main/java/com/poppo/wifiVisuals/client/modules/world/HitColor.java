package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.mixin.OverlayTextureAccessor;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.render.OverlayTexture;

@Environment(EnvType.CLIENT)
public class HitColor extends Module {
   private static final int VANILLA = -1291911168;
   public final ModeSetting colorMode = this.add(new ModeSetting("color_mode", "single", "single", "rainbow", "pastel_rainbow"));
   public final ColorSetting color = this.add(new ColorSetting("color", -7709441, true)).visibleIf(() -> this.colorMode.is("single"));
   public final NumberSetting rainbowSpeed = this.add(new NumberSetting("rainbow_speed", 1.0, 0.1, 4.0, 0.05)).visibleIf(() -> !this.colorMode.is("single"));
   public final NumberSetting strength = this.add(new NumberSetting("strength", 0.6, 0.1, 1.0, 0.05));
   public final BoolSetting armor = this.add(new BoolSetting("armor", true));
   private int applied = -1291911168;
   private static int armorTint = -1;

   public HitColor() {
      super("hit_color", Category.WORLD, "palette");
   }

   private static HitColor instance() {
      HitColor h = Wifi.modules() == null ? null : Wifi.modules().get(HitColor.class);
      return h != null && h.isEnabled() ? h : null;
   }

   public static Integer flashColor() {
      HitColor h = instance();
      return h == null ? null : h.current() | 0xFF000000;
   }

   public int current() {
      if (this.colorMode.is("single")) {
         return this.color.color(0.2F);
      }

      double t = Frame.time() * 0.25 * this.rainbowSpeed.d();
      float hue = (float)(t - Math.floor(t));
      return this.colorMode.is("pastel_rainbow") ? Colors.hsv(hue, 0.42F, 1.0F, 255) : Colors.hsv(hue, 0.95F, 1.0F, 255);
   }

   private int overlayColor() {
      return Colors.withAlpha(this.current(), 1.0F - this.strength.f());
   }

   @Override
   public void renderWorld(float tickDelta) {
      if (!this.colorMode.is("single")) {
         int c = this.overlayColor();
         if (c != this.applied) {
            this.apply(c);
         }
      }
   }

   @Override
   public void onEnable() {
      this.applied = 0;
   }

   @Override
   public Play preview() {
      final int[] before = new int[]{0};
      return new Plays.Over(Plays.hits(this)) {
         @Override
         public void aroundActors(Stage s, boolean start) {
            super.aroundActors(s, start);
            if (start) {
               before[0] = HitColor.this.currentPixel();
               int c = HitColor.this.overlayColor();
               if (before[0] != c) {
                  HitColor.this.apply(c);
               } else {
                  before[0] = 0;
               }
            } else if (before[0] != 0) {
               HitColor.this.apply(before[0]);
            }
         }
      };
   }

   @Override
   public void onTick() {
      int c = this.overlayColor();
      if (c != this.applied || this.currentPixel() != c) {
         this.apply(c);
      }
   }

   @Override
   public void onDisable() {
      this.apply(-1291911168);
   }

   private NativeImageBackedTexture texture() {
      if (mc.gameRenderer == null) {
         return null;
      }

      OverlayTexture overlay = mc.gameRenderer.getOverlayTexture();
      return overlay == null ? null : ((OverlayTextureAccessor)overlay).getWifiTexture();
   }

   private int currentPixel() {
      NativeImageBackedTexture tex = this.texture();
      NativeImage image = tex == null ? null : tex.getImage();
      return image == null ? 0 : Mc.argb(image, 0, 0);
   }

   private void apply(int argb) {
      NativeImageBackedTexture tex = this.texture();
      NativeImage image = tex == null ? null : tex.getImage();
      if (image != null) {
         for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) {
               Mc.setArgb(image, x, y, argb);
            }
         }

         tex.upload();
         this.applied = argb;
      }
   }

   public static void beginArmor(boolean hurt) {
      HitColor h = instance();
      if (h != null && h.armor.on() && hurt) {
         int c = h.current();
         float s = h.strength.f();
         float r = 1.0F - s + s * Math.min(1.0F, Colors.red(c) / 255.0F * 1.15F + 0.08F);
         float g = 1.0F - s + s * Math.min(1.0F, Colors.green(c) / 255.0F * 1.15F + 0.08F);
         float b = 1.0F - s + s * Math.min(1.0F, Colors.blue(c) / 255.0F * 1.15F + 0.08F);
         armorTint = Colors.argb(1.0F, r, g, b);
      } else {
         armorTint = -1;
      }
   }

   public static void endArmor() {
      armorTint = -1;
   }

   public static int tintArmor(int argb) {
      int t = armorTint;
      return t == -1
         ? argb
         : Colors.argb(
            Colors.alpha(argb), Colors.red(argb) * Colors.red(t) / 255, Colors.green(argb) * Colors.green(t) / 255, Colors.blue(argb) * Colors.blue(t) / 255
         );
   }
}
