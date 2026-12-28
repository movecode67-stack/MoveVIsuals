package com.poppo.wifiVisuals.client.modules.entity;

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
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public class Hitboxes extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "glow", "outline", "glow", "filled", "corners"));
   public final ModeSetting colorMode = this.add(new ModeSetting("color_mode", "theme", "theme", "health", "team", "distance", "rainbow"));
   public final ColorSetting color = this.add(new ColorSetting("color", -8395777, true)).visibleIf(() -> this.colorMode.is("theme"));
   public final NumberSetting width = this.add(new NumberSetting("width", 1.0, 0.4, 3.0, 0.1));
   public final NumberSetting fillAlpha = this.add(new NumberSetting("fill_alpha", 0.14, 0.0, 0.6, 0.01))
      .visibleIf(() -> this.style.is("filled") || this.style.is("glow"));
   public final BoolSetting players = this.add(new BoolSetting("players", true).section("wifi.section.targets"));
   public final BoolSetting mobs = this.add(new BoolSetting("mobs", true));
   public final BoolSetting animals = this.add(new BoolSetting("animals", false));
   public final BoolSetting items = this.add(new BoolSetting("items", false));
   public final BoolSetting projectiles = this.add(new BoolSetting("projectiles", false));
   public final BoolSetting self = this.add(new BoolSetting("self", false));
   public final NumberSetting range = this.add(new NumberSetting("range", 48.0, 6.0, 128.0, 2.0));
   public final BoolSetting lookLine = this.add(new BoolSetting("look_line", true).section("wifi.section.details"));
   public final BoolSetting eyeLine = this.add(new BoolSetting("eye_line", false));
   public final BoolSetting hurtFlash = this.add(new BoolSetting("hurt_flash", true));
   public final BoolSetting highlight = this.add(new BoolSetting("highlight", true));
   private static WorldDraw.Batch lines;
   private static WorldDraw.Batch fills;
   private final Map<Integer, float[]> aim = new HashMap();
   private static final int[][] EDGES = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

   public Hitboxes() {
      super("hitboxes", Category.ENTITY, "target");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   private boolean wanted(Entity e) {
      if (e == null || e.isRemoved()) {
         return false;
      } else if (Stage.isSelf(e)) {
         return this.self.on() && !mc.options.getPerspective().isFirstPerson();
      } else if (e instanceof PlayerEntity p) {
         return this.players.on() && !p.isSpectator();
      } else if (e instanceof ItemEntity) {
         return this.items.on();
      } else if (e instanceof ProjectileEntity) {
         return this.projectiles.on();
      } else if (e instanceof AnimalEntity) {
         return this.animals.on();
      } else if (e instanceof Monster) {
         return this.mobs.on();
      } else {
         return !(e instanceof LivingEntity) ? false : this.mobs.on() || this.animals.on();
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      if (lines == null) {
         lines = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 65536);
      }

      if (fills == null) {
         fills = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 16384);
      }

      VertexConsumer lv = lines.begin();
      boolean fill = (this.style.is("filled") || this.style.is("glow")) && this.fillAlpha.f() > 0.001F;
      VertexConsumer fv = fill ? fills.begin() : null;
      Entity aimed = (Entity)(mc.crosshairTarget instanceof EntityHitResult ehr ? ehr.getEntity() : Stage.target());
      float maxD = this.range.f();
      float dt = Frame.delta();
      double now = Frame.time();
      float w = 0.0075F * this.width.f();
      boolean any = false;
      Set<Integer> seen = new HashSet();

      for (Entity e : Stage.entities()) {
         if (this.wanted(e)) {
            Vec3d p = e.getLerpedPos(tickDelta);
            double dist = p.distanceTo(cam);
            if (!(dist > maxD)) {
               float fade = (float)Math.min(1.0, (maxD - dist) / Math.max(1.0, maxD * 0.2));
               float[] a = (float[])this.aim.computeIfAbsent(e.getId(), k -> new float[1]);
               a[0] += ((this.highlight.on() && e == aimed ? 1.0F : 0.0F) - a[0]) * Math.min(1.0F, dt * 12.0F);
               seen.add(e.getId());
               Box bb = e.getBoundingBox();
               double ox = p.x - e.getX() - cam.x;
               double oy = p.y - e.getY() - cam.y;
               double oz = p.z - e.getZ() - cam.z;
               float x0 = (float)(bb.minX + ox);
               float y0 = (float)(bb.minY + oy);
               float z0 = (float)(bb.minZ + oz);
               float x1 = (float)(bb.maxX + ox);
               float y1 = (float)(bb.maxY + oy);
               float z1 = (float)(bb.maxZ + oz);
               int c = this.baseColor(e, dist, now);
               if (this.hurtFlash.on() && e instanceof LivingEntity l && l.hurtTime > 0) {
                  float k = Math.min(1.0F, (l.hurtTime - tickDelta) / 10.0F);
                  c = Colors.lerp(c, -50373, Math.max(0.0F, k));
               }

               float hl = a[0];
               if (hl > 0.01F) {
                  c = Colors.mixWhite(c, 0.25F * hl);
               }

               int top = Colors.fade(c, fade);
               int bot = Colors.fade(Colors.brightness(c, 0.75F), fade);
               float lw = w * (1.0F + hl * 0.8F);
               any = true;
               if (fv != null) {
                  float fa = this.fillAlpha.f() * (this.style.is("filled") ? 1.0F : 0.55F) * (1.0F + hl * 0.8F);
                  box(fv, x0, y0, z0, x1, y1, z1, Colors.fade(top, fa), Colors.fade(bot, fa * 0.5F));
               }

               boolean glow = this.style.is("glow");
               if (this.style.is("corners")) {
                  corners(lv, x0, y0, z0, x1, y1, z1, lw * 1.4F, top, bot, true);
               } else {
                  edges(lv, x0, y0, z0, x1, y1, z1, lw, top, bot, glow || hl > 0.3F);
               }

               if (this.eyeLine.on()) {
                  float ey = (float)(p.y + e.getStandingEyeHeight() - cam.y);
                  int ec = Colors.fade(-42406, fade * 0.9F);
                  float[][] r = new float[][]{{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};

                  for (int i = 0; i < 4; i++) {
                     float[] u = r[i];
                     float[] v = r[(i + 1) % 4];
                     WorldDraw.ribbonSegment(lv, u[0], ey, u[1], v[0], ey, v[1], lw * 0.7F, lw * 0.7F, ec, ec, 0.0F, 1.0F);
                  }
               }

               if (this.lookLine.on() && e instanceof LivingEntity) {
                  Vec3d look = e.getRotationVec(tickDelta);
                  float ex = (float)(p.x - cam.x);
                  float ey = (float)(p.y + e.getStandingEyeHeight() - cam.y);
                  float ez = (float)(p.z - cam.z);
                  float len = 1.6F;
                  int lc0 = Colors.fade(-10835713, fade);
                  int lc1 = Colors.fade(-10835713, 0.0F);
                  WorldDraw.ribbonSegment(
                     lv,
                     ex,
                     ey,
                     ez,
                     ex + (float)look.x * len,
                     ey + (float)look.y * len,
                     ez + (float)look.z * len,
                     lw * 0.9F,
                     lw * 0.5F,
                     lc0,
                     lc1,
                     0.0F,
                     1.0F
                  );
               }
            }
         }
      }

      this.aim.keySet().retainAll(seen);
      if (any) {
         if (fv != null) {
            fills.draw();
         }

         lines.draw();
      }
   }

   private int baseColor(Entity e, double dist, double now) {
      return switch ((String)this.colorMode.get()) {
         case "health" -> {
            if (e instanceof LivingEntity l && l.getMaxHealth() > 0.0F) {
               float h = Math.max(0.0F, Math.min(1.0F, l.getHealth() / l.getMaxHealth()));
               yield Colors.hsv(h * 0.33F, 0.85F, 1.0F, 255);
            }

            yield -1;
         }
         case "team" -> {
            int t = e.getTeamColorValue();
            yield (t & 16777215) != 16777215 && t != 0 ? t | 0xFF000000 : (e instanceof PlayerEntity ? -1 : -26022);
         }
         case "distance" -> {
            float k = (float)Math.min(1.0, dist / 24.0);
            yield Colors.lerp(-46518, -10813558, k);
         }
         case "rainbow" -> {
            double t = now * 0.25 + e.getId() * 0.137;
            yield Colors.hsv((float)(t - Math.floor(t)), 0.8F, 1.0F, 255);
         }
         default -> this.color.color(0.0F) | 0xFF000000;
      };
   }

   private static void edges(VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float w, int top, int bot, boolean glow) {
      float[][] p = new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};

      for (int[] e : EDGES) {
         float[] a = p[e[0]];
         float[] b = p[e[1]];
         int ca = e[0] >= 4 ? top : bot;
         int cb = e[1] >= 4 ? top : bot;
         if (glow) {
            WorldDraw.ribbonSegment(vc, a[0], a[1], a[2], b[0], b[1], b[2], w * 4.5F, w * 4.5F, Colors.fade(ca, 0.25F), Colors.fade(cb, 0.25F), 0.0F, 1.0F);
         }

         WorldDraw.ribbonSegment(vc, a[0], a[1], a[2], b[0], b[1], b[2], w, w, ca, cb, 0.0F, 1.0F);
      }
   }

   private static void corners(VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float w, int top, int bot, boolean glow) {
      float lx = (x1 - x0) * 0.28F;
      float ly = (y1 - y0) * 0.2F;
      float lz = (z1 - z0) * 0.28F;
      float[] xs = new float[]{x0, x1};
      float[] ys = new float[]{y0, y1};
      float[] zs = new float[]{z0, z1};

      for (int i = 0; i < 2; i++) {
         for (int j = 0; j < 2; j++) {
            for (int k = 0; k < 2; k++) {
               float x = xs[i];
               float y = ys[j];
               float z = zs[k];
               float sx = i == 0 ? lx : -lx;
               float sy = j == 0 ? ly : -ly;
               float sz = k == 0 ? lz : -lz;
               int c = j == 1 ? top : bot;
               seg(vc, x, y, z, x + sx, y, z, w, c, glow);
               seg(vc, x, y, z, x, y + sy, z, w, c, glow);
               seg(vc, x, y, z, x, y, z + sz, w, c, glow);
            }
         }
      }
   }

   private static void seg(VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float w, int c, boolean glow) {
      if (glow) {
         WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w * 4.0F, w * 4.0F, Colors.fade(c, 0.25F), Colors.fade(c, 0.1F), 0.0F, 1.0F);
      }

      WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w, w, c, Colors.fade(c, 0.6F), 0.0F, 1.0F);
   }

   private static void box(VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int top, int bottom) {
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y0, z1).color(bottom);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y0, z1).color(bottom);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x1, y0, z1).color(bottom);
   }
}
