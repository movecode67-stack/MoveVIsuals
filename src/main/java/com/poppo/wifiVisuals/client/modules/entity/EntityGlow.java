package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Combat;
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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

@Environment(EnvType.CLIENT)
public class EntityGlow extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "flame", "neon", "flame", "electric", "hologram", "crystal"));
   public final BoolSetting self = this.add(new BoolSetting("self", true).section("wifi.section.targets"));
   public final BoolSetting players = this.add(new BoolSetting("players", true));
   public final BoolSetting mobs = this.add(new BoolSetting("mobs", false));
   public final BoolSetting targetOnly = this.add(new BoolSetting("target_only", false));
   public final BoolSetting themeColor = this.add(new BoolSetting("theme_color", false).section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -50385)).visibleIf(() -> !this.themeColor.on());
   public final ColorSetting color2 = this.add(new ColorSetting("color2", -19641)).visibleIf(() -> !this.themeColor.on());
   public final NumberSetting width = this.add(new NumberSetting("width", 4.0, 1.0, 10.0, 0.1).section("wifi.section.details"));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.2, 0.2, 3.0, 0.05));
   public final NumberSetting fill = this.add(new NumberSetting("fill", 0.15, 0.0, 1.0, 0.01));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.2, 3.0, 0.05));

   public EntityGlow() {
      super("entity_glow", Category.ENTITY, "sparkle");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   public boolean applies(LivingEntity e) {
      if (this.targetOnly.on()) {
         return e == Combat.target(4000L, true);
      } else if (e == mc.player || e == mc.getCameraEntity()) {
         return this.self.on();
      } else {
         return e instanceof PlayerEntity ? this.players.on() : this.mobs.on();
      }
   }

   public float[] rgb() {
      return floats(this.themeColor.on() ? Theme.accent(0.0F) : this.color.color());
   }

   public float[] rgb2() {
      return floats(this.themeColor.on() ? Theme.accent(0.5F) : this.color2.color());
   }

   private static float[] floats(int c) {
      return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
   }
}
