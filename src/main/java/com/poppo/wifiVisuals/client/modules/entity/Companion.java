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
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class Companion extends Module {
   public final ModeSetting pet = this.add(new ModeSetting("pet", "jellyfish", "jellyfish", "wisp"));
   public final ColorSetting color = this.add(new ColorSetting("color", -4879105));
   public final ColorSetting color2 = this.add(new ColorSetting("color2", -1));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.5, 0.05));
   public final NumberSetting distance = this.add(new NumberSetting("distance", 1.0, 0.5, 2.5, 0.05));
   public final BoolSetting sparkles = this.add(new BoolSetting("sparkles", true));
   private static final int TAIL = 28;
   private double x;
   private double y;
   private double z;
   private double vx;
   private double vy;
   private double vz;
   private boolean placed;
   private float sparkleTimer;
   private final double[] tx = new double[28];
   private final double[] ty = new double[28];
   private final double[] tz = new double[28];
   private float tailTimer;
   private final Scene.Local<Companion.Saved> saved = Scene.local(Companion.Saved::new);
   private Companion.Saved loaded;

   public Companion() {
      super("companion", Category.ENTITY, "sparkle");
   }

   @Override
   public String suffix() {
      return this.pet.modeName(this.pet.get());
   }

   @Override
   public void onEnable() {
      this.placed = false;
   }

   @Override
   public Play preview() {
      return Plays.walk(this);
   }

   private void useScene() {
      Companion.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.x = this.x;
            this.loaded.y = this.y;
            this.loaded.z = this.z;
            this.loaded.vx = this.vx;
            this.loaded.vy = this.vy;
            this.loaded.vz = this.vz;
            this.loaded.placed = this.placed;
            this.loaded.sparkleTimer = this.sparkleTimer;
            this.loaded.tailTimer = this.tailTimer;
            System.arraycopy(this.tx, 0, this.loaded.tx, 0, 28);
            System.arraycopy(this.ty, 0, this.loaded.ty, 0, 28);
            System.arraycopy(this.tz, 0, this.loaded.tz, 0, 28);
         }

         this.x = s.x;
         this.y = s.y;
         this.z = s.z;
         this.vx = s.vx;
         this.vy = s.vy;
         this.vz = s.vz;
         this.placed = s.placed;
         this.sparkleTimer = s.sparkleTimer;
         this.tailTimer = s.tailTimer;
         System.arraycopy(s.tx, 0, this.tx, 0, 28);
         System.arraycopy(s.ty, 0, this.ty, 0, 28);
         System.arraycopy(s.tz, 0, this.tz, 0, 28);
         this.loaded = s;
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (me != null) {
         this.useScene();
         float dt = Scene.paused() ? 0.0F : Math.min(Frame.delta(), 0.1F);
         float time = Frame.timeF();
         Vec3d pos = me.getLerpedPos(tickDelta);
         double yaw = Math.toRadians(me.getYaw(tickDelta));
         double fx = -Math.sin(yaw);
         double fz = Math.cos(yaw);
         double rx = -fz;
         double rz = fx;
         double d = this.distance.d();
         double gx = pos.x + rx * 0.95 * d + fx * 0.9 * d + Math.sin(time * 0.6) * 0.3;
         double gy = pos.y + me.getHeight() * 0.92 + 0.25 + Math.sin(time * 0.9) * 0.14;
         double gz = pos.z + rz * 0.95 * d + fz * 0.9 * d + Math.cos(time * 0.47) * 0.3;
         double far = (gx - this.x) * (gx - this.x) + (gy - this.y) * (gy - this.y) + (gz - this.z) * (gz - this.z);
         if (!this.placed || far > 576.0) {
            this.x = gx;
            this.y = gy;
            this.z = gz;
            this.vx = this.vy = this.vz = 0.0;

            for (int i = 0; i < 28; i++) {
               this.tx[i] = this.x;
               this.ty[i] = this.y;
               this.tz[i] = this.z;
            }

            this.placed = true;
         } else if (dt > 0.0F) {
            double k = 1.0 - Math.exp(-2.6 * dt);
            double nx = this.x + (gx - this.x) * k;
            double ny = this.y + (gy - this.y) * k;
            double nz = this.z + (gz - this.z) * k;
            double s = 1.0 - Math.exp(-8.0 * dt);
            this.vx = this.vx + ((nx - this.x) / dt - this.vx) * s;
            this.vy = this.vy + ((ny - this.y) / dt - this.vy) * s;
            this.vz = this.vz + ((nz - this.z) / dt - this.vz) * s;
            this.x = nx;
            this.y = ny;
            this.z = nz;
            this.tailTimer -= dt;
            if (this.tailTimer <= 0.0F) {
               this.tailTimer = 0.02F;
               System.arraycopy(this.tx, 0, this.tx, 1, 27);
               System.arraycopy(this.ty, 0, this.ty, 1, 27);
               System.arraycopy(this.tz, 0, this.tz, 1, 27);
            }

            this.tx[0] = this.x;
            this.ty[0] = this.y;
            this.tz[0] = this.z;
         }

         float sz = this.size.f();
         if (this.sparkles.on() && dt > 0.0F) {
            this.sparkleTimer -= dt;
            if (this.sparkleTimer <= 0.0F) {
               this.sparkleTimer = 0.09F + Fx.random().nextFloat() * 0.12F;
               Fx.spawn()
                  .at(this.x + (Fx.random().nextDouble() - 0.5) * 0.3 * sz, this.y - 0.1 * sz, this.z + (Fx.random().nextDouble() - 0.5) * 0.3 * sz)
                  .vel(0.0, -0.25, 0.0)
                  .drag(0.97F)
                  .sprite(Fx.random().nextBoolean() ? Sprite.STAR : Sprite.GLOW)
                  .size(0.035F * sz, 0.0F)
                  .life(0.8F + Fx.random().nextFloat() * 0.6F)
                  .color(Colors.fade(Fx.random().nextBoolean() ? this.color.color() : this.color2.color(), 0.8F))
                  .fade(0.1F, 0.7F)
                  .flicker(0.5F);
            }
         }

         boolean jelly = this.pet.is("jellyfish");
         Shapes.frame((c, age, k, d2) -> {
            if (jelly) {
               this.jellyfish(c, time, sz);
            } else {
               this.wisp(c, time, sz);
            }
         });
      }
   }

   private void jellyfish(Shapes.Ctx c, float time, float sz) {
      int c1 = this.color.color();
      int c2 = this.color2.color();
      double ux = this.vx * 0.22;
      double uy = 1.0;
      double uz = this.vz * 0.22;
      double ul = Math.sqrt(ux * ux + uy * uy + uz * uz);
      ux /= ul;
      uy /= ul;
      uz /= ul;
      double ax = uy;
      double ay = -ux;
      double az = 0.0;
      double al = Math.sqrt(ax * ax + ay * ay) + 1.0E-9;
      ax /= al;
      ay /= al;
      double bx = uy * az - uz * ay;
      double by = uz * ax - ux * az;
      double bz = ux * ay - uy * ax;
      double phase = time * 0.9 % 1.0;
      double stroke = phase < 0.3 ? Math.sin(phase / 0.3 * Math.PI * 0.5) : Math.cos((phase - 0.3) / 0.7 * Math.PI * 0.5);
      double R = 0.2 * sz * (1.0 - 0.2 * stroke);
      double H = 0.17 * sz * (1.0 + 0.16 * stroke);
      int meridians = 12;
      int rows = 7;
      double[][] rim = new double[meridians][3];

      for (int j = 0; j < meridians; j++) {
         double phi = j * Math.PI * 2.0 / meridians;
         double cx = ax * Math.cos(phi) + bx * Math.sin(phi);
         double cy = ay * Math.cos(phi) + by * Math.sin(phi);
         double cz = az * Math.cos(phi) + bz * Math.sin(phi);
         double px = 0.0;
         double py = 0.0;
         double pz = 0.0;

         for (int i = 0; i <= rows; i++) {
            double f = (double)i / rows;
            double th = f * Math.PI * 0.56;
            double r = R * Math.pow(Math.sin(Math.min(th, Math.PI / 2)), 0.8) * (f > 0.9 ? 1.0 - (f - 0.9) * 1.2 : 1.0);
            r *= 1.0 + 0.04 * Math.sin(phi * 3.0 + time * 3.0) * f;
            double hgt = H * Math.cos(th);
            double qx = this.x + ux * hgt + cx * r;
            double qy = this.y + uy * hgt + cy * r;
            double qz = this.z + uz * hgt + cz * r;
            if (i > 0) {
               float t0 = (float)((double)(i - 1) / rows);
               float t1 = (float)f;
               c.ribbon(
                  px, py, pz, qx, qy, qz, 0.012F * sz, 0.012F * sz, Colors.fade(Colors.lerp(c2, c1, t0), 0.75F), Colors.fade(Colors.lerp(c2, c1, t1), 0.75F)
               );
            }

            px = qx;
            py = qy;
            pz = qz;
         }

         rim[j][0] = px;
         rim[j][1] = py;
         rim[j][2] = pz;
      }

      for (int j = 0; j < meridians; j++) {
         double[] a = rim[j];
         double[] b = rim[(j + 1) % meridians];
         c.ribbon(a[0], a[1], a[2], b[0], b[1], b[2], 0.02F * sz, 0.02F * sz, Colors.mixWhite(c1, 0.35F), Colors.mixWhite(c1, 0.35F));
      }

      c.sprite(Sprite.GLOW, this.x + ux * H * 0.35, this.y + uy * H * 0.35, this.z + uz * H * 0.35, (float)R * 2.6F, 0.0F, Colors.fade(c1, 0.42F));
      c.sprite(Sprite.GLOW, this.x + ux * H * 0.5, this.y + uy * H * 0.5, this.z + uz * H * 0.5, (float)R * 1.3F, 0.0F, Colors.fade(c2, 0.4F));
      c.sprite(
         Sprite.CORE,
         this.x + ux * H * 0.45,
         this.y + uy * H * 0.45,
         this.z + uz * H * 0.45,
         (float)R * 0.42F,
         0.0F,
         Colors.fade(Colors.mixWhite(c1, 0.7F), 0.75F)
      );
      int segs = 14;

      for (int j = 0; j < meridians; j++) {
         if (j % 3 != 1) {
            double phi = j * Math.PI * 2.0 / meridians;
            double cx = ax * Math.cos(phi) + bx * Math.sin(phi);
            double cy = ay * Math.cos(phi) + by * Math.sin(phi);
            double cz = az * Math.cos(phi) + bz * Math.sin(phi);
            double px = rim[j][0];
            double py = rim[j][1];
            double pz = rim[j][2];
            double len = (0.055 + 0.012 * (j * 7 % 5)) * sz;

            for (int i = 1; i <= segs; i++) {
               double f = (double)i / segs;
               double sway = Math.sin(time * 2.6 - i * 0.55 + j * 1.3) * 0.016 * sz * i * 0.5;
               double swirl = Math.cos(time * 1.9 - i * 0.4 + j * 2.1) * 0.012 * sz * i * 0.5;
               double lag = Math.min(0.5, i * i * 0.0022);
               double pull = 1.0 - 0.35 * stroke * f;
               double qx = rim[j][0] + cx * sway * pull - cz * swirl - ux * len * i * 0.25 - this.vx * lag;
               double qy = rim[j][1] - len * i * 0.9 - Math.abs(sway) * 0.3 - this.vy * lag * 0.6 + uy * 0.0;
               double qz = rim[j][2] + cz * sway * pull + cx * swirl - uz * len * i * 0.25 - this.vz * lag;
               float f0 = (float)((double)(i - 1) / segs);
               float f1 = (float)f;
               float w0 = (0.011F - 0.008F * f0) * sz;
               float w1 = (0.011F - 0.008F * f1) * sz;
               c.ribbon(
                  px,
                  py,
                  pz,
                  qx,
                  qy,
                  qz,
                  w0,
                  w1,
                  Colors.fade(Colors.lerp(c1, c2, f0 * 0.6F), 0.7F * (1.0F - f0)),
                  Colors.fade(Colors.lerp(c1, c2, f1 * 0.6F), 0.7F * (1.0F - f1))
               );
               px = qx;
               py = qy;
               pz = qz;
            }
         }
      }

      for (int j = 0; j < 4; j++) {
         double phi = j * Math.PI / 2.0 + 0.4;
         double cx = ax * Math.cos(phi) + bx * Math.sin(phi);
         double cz = az * Math.cos(phi) + bz * Math.sin(phi);
         double sx = this.x + cx * R * 0.22;
         double sy = this.y - H * 0.05;
         double s2 = this.z + cz * R * 0.22;
         double px = sx;
         double py = sy;
         double pz = s2;
         int n = 9;

         for (int i = 1; i <= n; i++) {
            double f = (double)i / n;
            double wob = Math.sin(time * 3.4 - i * 0.9 + j * 1.7) * 0.022 * sz * f * 2.0;
            double lag = Math.min(0.35, i * i * 0.003);
            double qx = sx + cx * wob - this.vx * lag;
            double qy = sy - 0.036 * sz * i - this.vy * lag * 0.5;
            double qz = s2 + cz * wob - this.vz * lag;
            float f0 = (float)((double)(i - 1) / n);
            float f1 = (float)f;
            float w0 = (0.03F - 0.02F * f0) * sz;
            float w1 = (0.03F - 0.02F * f1) * sz;
            c.ribbon(px, py, pz, qx, qy, qz, w0, w1, Colors.fade(c2, 0.55F * (1.0F - f0)), Colors.fade(Colors.lerp(c2, c1, f1), 0.55F * (1.0F - f1)));
            px = qx;
            py = qy;
            pz = qz;
         }
      }
   }

   private void wisp(Shapes.Ctx c, float time, float sz) {
      int c1 = this.color.color();
      int c2 = this.color2.color();
      float pulse = 0.9F + 0.1F * (float)Math.sin(time * 5.0F);

      for (int i = 1; i < 28; i++) {
         float f0 = (i - 1) / 28.0F;
         float f1 = i / 28.0F;
         double w0 = Math.sin(time * 6.0F - i * 0.5) * 0.03 * sz * f0;
         double w1 = Math.sin(time * 6.0F - (i + 1) * 0.5) * 0.03 * sz * f1;
         c.ribbon(
            this.tx[i - 1],
            this.ty[i - 1] + w0,
            this.tz[i - 1],
            this.tx[i],
            this.ty[i] + w1,
            this.tz[i],
            0.07F * sz * (1.0F - f0),
            0.07F * sz * (1.0F - f1),
            Colors.fade(Colors.lerp(c2, c1, f0), 0.8F * (1.0F - f0)),
            Colors.fade(Colors.lerp(c2, c1, f1), 0.8F * (1.0F - f1))
         );
      }

      c.sprite(Sprite.GLOW, this.x, this.y, this.z, 0.34F * sz * pulse, 0.0F, Colors.fade(c1, 0.6F));
      c.sprite(Sprite.GLOW, this.x, this.y, this.z, 0.16F * sz * pulse, 0.0F, Colors.fade(c2, 0.7F));
      c.sprite(Sprite.CORE, this.x, this.y, this.z, 0.07F * sz, 0.0F, -1);

      for (int i = 0; i < 3; i++) {
         double a = time * 3.2 + i * Math.PI * 2.0 / 3.0;
         double r = 0.2 * sz;
         double ox = this.x + Math.cos(a) * r;
         double oy = this.y + Math.sin(a * 1.3 + i) * 0.08 * sz;
         double oz = this.z + Math.sin(a) * r;
         c.sprite(Sprite.GLOW, ox, oy, oz, 0.06F * sz, 0.0F, Colors.fade(Colors.lerp(c1, c2, i / 3.0F), 0.8F));
         c.sprite(Sprite.CORE, ox, oy, oz, 0.02F * sz, 0.0F, -1);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      boolean placed;
      float sparkleTimer;
      float tailTimer;
      final double[] tx = new double[28];
      final double[] ty = new double[28];
      final double[] tz = new double[28];
   }
}
