package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.EntityHitResult;

@Environment(EnvType.CLIENT)
public class GlassOutline extends Module {
   public static final int HITS = 8;
   public final BoolSetting self = this.add(new BoolSetting("self", true).section("wifi.section.targets"));
   public final BoolSetting players = this.add(new BoolSetting("players", true));
   public final BoolSetting mobs = this.add(new BoolSetting("mobs", false));
   public final BoolSetting targetOnly = this.add(new BoolSetting("target_only", false));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 0.75, 0.2, 1.0, 0.05).section("wifi.section.style"));
   public final NumberSetting seeThrough = this.add(new NumberSetting("see_through", 0.3, 0.0, 0.8, 0.05));
   public final NumberSetting bodyTint = this.add(new NumberSetting("body_tint", 0.7, 0.0, 1.0, 0.05));
   public final NumberSetting outline = this.add(new NumberSetting("outline", 0.018, 0.0, 0.08, 0.002));
   public final NumberSetting edge = this.add(new NumberSetting("edge", 1.0, 0.2, 2.0, 0.05));
   public final NumberSetting refraction = this.add(new NumberSetting("refraction", 0.5, 0.0, 1.5, 0.05));
   public final NumberSetting shine = this.add(new NumberSetting("shine", 0.7, 0.0, 2.0, 0.05));
   public final BoolSetting themeColors = this.add(new BoolSetting("theme_colors", true).section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -9846)).visibleIf(() -> !this.themeColors.on());
   public final BoolSetting wave = this.add(new BoolSetting("wave", true).section("wifi.section.hits"));
   public final NumberSetting waveReach = this.add(new NumberSetting("wave_reach", 1.4, 0.6, 3.0, 0.1)).visibleIf(this.wave::on);
   public final NumberSetting waveLife = this.add(new NumberSetting("wave_life", 1.2, 0.4, 3.0, 0.1).unit("s")).visibleIf(this.wave::on);
   public final NumberSetting waveStain = this.add(new NumberSetting("wave_stain", 0.6, 0.0, 1.0, 0.05)).visibleIf(this.wave::on);
   public final BoolSetting waveTheme = this.add(new BoolSetting("wave_theme", true)).visibleIf(this.wave::on);
   public final ColorSetting waveColor = this.add(new ColorSetting("wave_color", -6237)).visibleIf(() -> this.wave.on() && !this.waveTheme.on());
   public final ColorSetting waveColor2 = this.add(new ColorSetting("wave_color2", -25795)).visibleIf(() -> this.wave.on() && !this.waveTheme.on());
   private final List<GlassOutline.Hit> live = new ArrayList();

   public GlassOutline() {
      super("glass_outline", Category.ENTITY, "cube_outline");
   }

   @Override
   public void onDisable() {
      this.live.clear();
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

   @Override
   public void onAttack(Entity target) {
      if (this.wave.on() && target instanceof LivingEntity living && this.applies(living)) {
         Vec3d at;
         if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() == target) {
            at = ehr.getPos();
         } else {
            Vec3d eye = Scene.preview() ? WorldDraw.camera() : Mc.camPos();
            double cx = target.getX();
            double cy = target.getY() + target.getHeight() * 0.62;
            double cz = target.getZ();
            double dx = eye.x - cx;
            double dz = eye.z - cz;
            double len = Math.max(1.0E-4, Math.sqrt(dx * dx + dz * dz));
            double reach = target.getWidth() * 0.5;
            at = new Vec3d(cx + dx / len * reach, cy, cz + dz / len * reach);
         }

         GlassOutline.Hit h = new GlassOutline.Hit();
         h.entity = target;
         h.ox = at.x - target.getX();
         h.oy = at.y - target.getY();
         h.oz = at.z - target.getZ();
         h.x = at.x;
         h.y = at.y;
         h.z = at.z;
         h.start = Frame.time();
         float t = (float)(h.start * 0.37 % 1.0);
         int c = this.waveTheme.on() ? Theme.mix(t) : this.waveColor.color();
         h.r = (c >> 16 & 0xFF) / 255.0F;
         h.g = (c >> 8 & 0xFF) / 255.0F;
         h.b = (c & 0xFF) / 255.0F;
         this.live.add(h);

         while (this.live.size() > 8) {
            this.live.remove(0);
         }
      }
   }

   public int hits(float[] out, Vec3d cam, float tickDelta) {
      double now = Frame.time();
      double life = this.waveLife.d();
      this.live.removeIf(hx -> now - hx.start > life);
      if (!this.wave.on()) {
         return 0;
      }

      int n = 0;

      for (GlassOutline.Hit h : this.live) {
         if (n >= 8) {
            break;
         }

         Entity e = h.entity;
         if (e != null && !e.isRemoved()) {
            Vec3d p = e.getLerpedPos(tickDelta);
            h.x = p.x + h.ox;
            h.y = p.y + h.oy;
            h.z = p.z + h.oz;
         }

         int o = n * 8;
         out[o] = (float)(h.x - cam.x);
         out[o + 1] = (float)(h.y - cam.y);
         out[o + 2] = (float)(h.z - cam.z);
         out[o + 3] = (float)(now - h.start);
         out[o + 4] = h.r;
         out[o + 5] = h.g;
         out[o + 6] = h.b;
         out[o + 7] = 1.0F;
         n++;
      }

      return n;
   }

   public float[] tint() {
      return floats(this.themeColors.on() ? Theme.accent(0.0F) : this.color.color());
   }

   public float[] waveRgb2() {
      return floats(this.waveTheme.on() ? Theme.accent(0.5F) : this.waveColor2.color());
   }

   private static float[] floats(int c) {
      return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
   }

   @Environment(EnvType.CLIENT)
   private static final class Hit {
      Entity entity;
      double ox;
      double oy;
      double oz;
      double x;
      double y;
      double z;
      double start;
      float r;
      float g;
      float b;
   }
}
