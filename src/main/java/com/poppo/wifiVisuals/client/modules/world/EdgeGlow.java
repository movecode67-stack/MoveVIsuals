package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class EdgeGlow extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "outline", "outline", "marble", "circuit"));
   public final BoolSetting world = this.add(new BoolSetting("world", true));
   public final BoolSetting hand = this.add(new BoolSetting("hand", true));
   public final ModeSetting targets = this.add(new ModeSetting("targets", "all", "all", "blocks", "players"));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 1.0, 0.05, 1.0, 0.01));
   public final NumberSetting distance = this.add(new NumberSetting("max_distance", 520.0, 12.0, 520.0, 4.0) {
      @Override
      public String format() {
         return EdgeGlow.this.unlimited() ? "∞" : super.format();
      }
   });
   public final BoolSetting themeColor = this.add(new BoolSetting("theme_color", false).section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -16051)).visibleIf(() -> !this.themeColor.on());
   public final NumberSetting width = this.add(new NumberSetting("width", 1.5, 0.5, 4.0, 0.1));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.4, 0.2, 3.0, 0.05));
   public final NumberSetting darken = this.add(new NumberSetting("darken", 0.35, 0.0, 0.85, 0.01));
   public final NumberSetting handFill = this.add(new NumberSetting("hand_fill", 0.6, 0.0, 1.0, 0.01).section("wifi.section.details"));
   public final NumberSetting patternScale = this.add(new NumberSetting("pattern_scale", 0.3, 0.08, 1.0, 0.01)).visibleIf(this::patterned);
   public final NumberSetting patternSpeed = this.add(new NumberSetting("pattern_speed", 0.5, 0.0, 2.0, 0.05)).visibleIf(this::patterned);
   public final NumberSetting patternStrength = this.add(new NumberSetting("pattern_strength", 0.85, 0.0, 1.0, 0.01)).visibleIf(this::patterned);

   public EdgeGlow() {
      super("edge_glow", Category.WORLD, "sparkle");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   public boolean marble() {
      return this.style.is("marble");
   }

   public boolean patterned() {
      return !this.style.is("outline");
   }

   public float styleId() {
      return this.style.index();
   }

   public boolean unlimited() {
      return this.distance.d() >= this.distance.max - 0.5;
   }

   public float range() {
      return this.unlimited() ? 1000000.0F : this.distance.f();
   }

   public float targetId() {
      return this.targets.index();
   }

   public float[] rgb() {
      int c = this.themeColor.on() ? Theme.accent(0.0F) : this.color.color();
      return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
   }
}
