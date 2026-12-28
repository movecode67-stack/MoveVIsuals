package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.world.HitColor;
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
public class HitWave extends Module {
   public static final int HITS = 8;
   public final BoolSetting self = this.add(new BoolSetting("self", true).section("wifi.section.targets"));
   public final BoolSetting players = this.add(new BoolSetting("players", true));
   public final BoolSetting mobs = this.add(new BoolSetting("mobs", true));
   public final BoolSetting targetOnly = this.add(new BoolSetting("target_only", false));
   public final NumberSetting strength = this.add(new NumberSetting("strength", 1.0, 0.3, 2.0, 0.05).section("wifi.section.style"));
   public final NumberSetting reach = this.add(new NumberSetting("reach", 1.4, 0.6, 3.0, 0.1));
   public final NumberSetting life = this.add(new NumberSetting("life", 1.0, 0.4, 3.0, 0.1).unit("s"));
   public final NumberSetting stain = this.add(new NumberSetting("stain", 0.55, 0.0, 1.0, 0.05));
   public final BoolSetting themeColors = this.add(new BoolSetting("theme_colors", true).section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -6237)).visibleIf(() -> !this.themeColors.on());
   public final ColorSetting color2 = this.add(new ColorSetting("color2", -25795)).visibleIf(() -> !this.themeColors.on());
   public final BoolSetting hitColor = this.add(new BoolSetting("hit_color", true));
   private final List<HitWave.Hit> live = new ArrayList();

   public HitWave() {
      super("hit_wave", Category.ENTITY, "ripple");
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

   public boolean active() {
      double now = Frame.time();

      for (HitWave.Hit h : this.live) {
         if (now - h.start <= this.life.d()) {
            return true;
         }
      }

      return false;
   }

   @Override
   public void onAttack(Entity target) {
      if (target instanceof LivingEntity living && this.applies(living)) {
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
            double r = target.getWidth() * 0.5;
            at = new Vec3d(cx + dx / len * r, cy, cz + dz / len * r);
         }

         HitWave.Hit h = new HitWave.Hit();
         h.entity = target;
         h.ox = at.x - target.getX();
         h.oy = at.y - target.getY();
         h.oz = at.z - target.getZ();
         h.x = at.x;
         h.y = at.y;
         h.z = at.z;
         h.start = Frame.time();
         float t = (float)(h.start * 0.37 % 1.0);
         int c = this.themeColors.on() ? Theme.mix(t) : this.color.color();
         Integer flash = this.hitColor.on() ? HitColor.flashColor() : null;
         if (flash != null) {
            c = flash;
         }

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
      double l = this.life.d();
      this.live.removeIf(hx -> now - hx.start > l);
      int n = 0;

      for (HitWave.Hit h : this.live) {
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

   public float[] rgb2() {
      int c = this.themeColors.on() ? Theme.accent(0.5F) : this.color2.color();
      Integer flash = this.hitColor.on() ? HitColor.flashColor() : null;
      if (flash != null) {
         c = Colors.mixWhite(flash, 0.4F);
      }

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
