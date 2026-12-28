package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Theme extends Module {
   private static Theme instance;
   public final ModeSetting palette = this.add(
      new ModeSetting("palette", "signal", "signal", "palette_obsidian", "palette_voltage", "palette_copper", "palette_pearl", "custom")
   );
   public final ColorSetting customA = this.add(new ColorSetting("custom_a", -855310)).visibleIf(() -> this.palette.is("custom"));
   public final ColorSetting customB = this.add(new ColorSetting("custom_b", -1447447)).visibleIf(() -> this.palette.is("custom"));
   public final BoolSetting flow = this.add(new BoolSetting("flow", true));
   public final NumberSetting flowSpeed = this.add(new NumberSetting("flow_speed", 0.25, 0.05, 1.5, 0.05)).visibleIf(() -> this.flow().on());
   public final NumberSetting glass = this.add(new NumberSetting("glass", 0.78, 0.35, 1.0, 0.01).section("wifi.section.hud"));
   public final ModeSetting hudStyle = this.add(new ModeSetting("hud_style", "hud_normal", "hud_normal", "hud_liquid"));
   public final BoolSetting hudShadows = this.add(new BoolSetting("hud_shadows", true));
   public final BoolSetting hudShine = this.add(new BoolSetting("hud_shine", true));
   public final NumberSetting shineEvery = this.add(new NumberSetting("shine_every", 4.0, 3.0, 30.0, 1.0).unit("s")).visibleIf(() -> this.hudShine().on());
   private static final double SHINE_TIME = 2.8;

   public Theme() {
      super("theme", Category.CLIENT, "palette");
      this.alwaysOn();
      instance = this;
   }

   private BoolSetting flow() {
      return this.flow;
   }

   private BoolSetting hudShine() {
      return this.hudShine;
   }

   private static Theme get() {
      if (instance == null) {
         instance = Wifi.modules() != null ? Wifi.modules().get(Theme.class) : null;
      }

      return instance;
   }

   public static int a() {
      return paletteColor(false);
   }

   public static int b() {
      return paletteColor(true);
   }

   private static int paletteColor(boolean end) {
      Theme t = get();
      return paletteColor(t == null ? "signal" : t.palette.get(), end);
   }

   public static int paletteColor(String palette, boolean end) {
      return switch (palette) {
         case "custom" -> {
            Theme theme = get();
            yield theme == null ? (end ? -1447447 : -855310) : end ? theme.customB.get() : theme.customA.get();
         }
         case "palette_obsidian" -> end ? -6645094 : -1579033;
         case "palette_voltage" -> end ? -986896 : -394759;
         case "palette_copper" -> end ? -1447447 : -12662;
         case "palette_pearl" -> end ? -1118482 : -1644826;
         default -> end ? -1447447 : -855310;
      };
   }

   public static boolean liquidHud() {
      Theme theme = get();
      return theme != null && theme.hudStyle.is("hud_liquid");
   }

   public static int accent(float t) {
      Theme th = get();
      float p = t;
      if (th != null && th.flow.on()) {
         p = t + (float)(Frame.time() * th.flowSpeed.d());
      }

      float f = p - (float)Math.floor(p);
      float w = f < 0.5F ? f * 2.0F : 2.0F - f * 2.0F;
      return Colors.lerp(a(), b(), w);
   }

   public static int mix(float t) {
      return Colors.lerp(a(), b(), t);
   }

   public static float glassOpacity() {
      Theme t = get();
      return t == null ? 0.78F : t.glass.f();
   }

   public static float shineAt() {
      Theme t = get();
      if (t != null && t.hudShine.on()) {
         double period = Math.max(3.3, t.shineEvery.d());
         double ph = Frame.time() % period;
         return ph > 2.8 ? Float.NaN : Easing.inOutSine((float)(ph / 2.8));
      } else {
         return Float.NaN;
      }
   }

   public static boolean shadows() {
      Theme t = get();
      return t == null || t.hudShadows.on();
   }
}
