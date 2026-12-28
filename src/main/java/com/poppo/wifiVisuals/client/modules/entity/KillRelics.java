package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillRelics extends Shapes.Shape {
   private static final int WHITE = -1;
   private static final float DURATION = 3.65F;
   private final KillRelics.Kind kind;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet puppet;
   private final Voxels.Body body;
   private final float s;
   private final float yaw;
   private final float shake;
   private final int light;
   private final Vec3d base;
   private final Vec3d front;
   private final Vec3d right;
   private final BlockbenchEffectModel.Part first;
   private final BlockbenchEffectModel.Part second;
   private boolean hit;

   KillRelics(KillVoxels.Kill kill, KillPlayerSkin skin, KillRelics.Kind kind, int light) {
      super(3.65F);
      this.kind = kind;
      this.skin = skin;
      this.puppet = skin == null ? null : skin.model();
      this.body = kill.body();
      this.s = kill.s() * Math.max(0.82F, Math.min(1.48F, Math.max(kill.h() / 1.8F, kill.w() / 0.83F)));
      this.shake = kill.shake();
      this.light = light;
      this.base = new Vec3d(kill.pos().x, KillVoxels.ground(kill.pos()) + 0.026, kill.pos().z);
      this.front = kill.away().multiply(-1.0);
      this.right = new Vec3d(this.front.z, 0.0, -this.front.x);
      this.yaw = (float)Math.atan2(this.front.x, this.front.z);

      this.first = kind.model.part(switch (kind) {
         case GEYSER -> "spire";
         case BLOOM -> "petal";
         case GOLEM -> "body";
      });

      this.second = switch (kind) {
         case GEYSER -> null;
         case BLOOM -> kind.model.part("core");
         case GOLEM -> kind.model.part("fist");
      };
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      if (!(age >= 3.65F)) {
         this.drawScene(c, c.blocks(this.kind.model.layer()), this.skin == null ? null : this.skin.vertices(c), age);
      }
   }

   void drawScene(Shapes.Ctx c, VertexConsumer model, VertexConsumer victim, float age) {
      if (!(age >= 3.65F)) {
         float settle = 1.0F - smooth(age, 2.64F, 3.5800002F);
         float rim = Easing.outCubic(range(age, 0.0F, 0.32F)) * settle;
         this.part(this.kind.rim, model, c, 0.0, 0.0, 0.015, 0.0F, 0.0F, 0.0F, this.s * rim, this.s * rim, -1);
         if (!this.hit && age >= this.kind.impact) {
            this.hit = true;
            CameraFx.shake((this.kind == KillRelics.Kind.GOLEM ? 1.08F : 0.68F) * this.shake);
         }

         switch (this.kind) {
            case GEYSER:
               this.geyser(c, model, victim, age);
               break;
            case BLOOM:
               this.bloom(c, model, victim, age, settle);
               break;
            case GOLEM:
               this.golem(c, model, victim, age, settle);
         }
      }
   }

   private void geyser(Shapes.Ctx c, VertexConsumer model, VertexConsumer victim, float age) {
      for (int i = 0; i < 7; i++) {
         double a = i * (Math.PI * 2) / 7.0;
         float delay = i % 4 * 0.072F;
         float grow = Easing.outCubic(range(age, this.kind.impact - 0.13F + delay, this.kind.impact + 0.18F + delay));
         float split = smooth(age, 1.43F + delay, 2.4F + delay);
         float collapse = 1.0F - smooth(age, 1.62F + delay, 2.86F + delay);
         float width = this.s * (i % 3 == 0 ? 0.67F : 0.47F) * grow * collapse;
         double radius = 0.71 + 1.11 * split;
         this.part(
            this.first,
            model,
            c,
            radius * Math.sin(a),
            radius * Math.cos(a),
            -0.21 * (1.0F - grow) + 0.75 * Math.sin(split * Math.PI),
            (float)a,
            0.27F + split * 1.0F,
            0.06F,
            width,
            width * (i % 3 == 0 ? 1.52F : 1.22F),
            -1
         );
      }

      float launch = range(age, this.kind.impact - 0.03F, 1.62F);
      float melt = smooth(age, 1.34F, 1.92F);
      double up = (2.8 * Math.sin(Math.PI * launch) + 0.29 * launch) * this.s;
      this.drawVictim(c, victim, this.front.multiply(-this.s * launch * 0.62), up, 1.55F * launch, 0.85F * launch, 1.0F - melt, 1.0F);
      KillStormFlash.wave(c, this.base, age - this.kind.impact, 0.76F, 3.0F * this.s, this.light, 0.32F);
      KillStormFlash.embers(c, this.base.add(0.0, 0.19 * this.s, 0.0), age - this.kind.impact, 1.33F * this.s, this.light, 31, this.yaw);
      KillStormFlash.embers(c, this.base.add(0.0, this.s * 1.03, 0.0), age - 1.43F, 1.53F * this.s, this.light, 38, this.yaw + 0.3F);
   }

   private void bloom(Shapes.Ctx c, VertexConsumer model, VertexConsumer victim, float age, float settle) {
      float close = smooth(age, 0.76F, 1.39F);
      float release = Easing.outCubic(range(age, this.kind.impact, this.kind.impact + 0.38F));
      float before = Easing.outCubic(range(age, 0.06F, 0.6F));
      float floatUp = smooth(age, 0.48F, 1.21F);

      for (int i = 0; i < 6; i++) {
         double angle = i * (Math.PI * 2) / 6.0 + release * 0.34;
         float open = Easing.outCubic(range(age, 0.1F + i * 0.043F, 0.66F + i * 0.043F));
         float petal = this.s * open * settle * (1.0F - 0.39F * release);
         double radius = 0.77 + 0.91 * release - 0.23 * close;
         double lift = -0.44 * (1.0F - open) + 0.3 * release - 0.52 * smooth(age, 2.48F, 3.5F);
         float bend = 0.56F - 0.92F * close + 1.17F * release;
         this.part(
            this.first,
            model,
            c,
            radius * Math.sin(angle),
            radius * Math.cos(angle),
            lift,
            (float)angle,
            bend,
            0.09F * (float)Math.sin(age * 5.0F + i),
            petal,
            petal,
            -1
         );
      }

      float compress = smooth(age, 1.46F, this.kind.impact);
      float core = this.s * (0.29F + 1.16F * compress) * before * (1.0F - smooth(age, this.kind.impact, this.kind.impact + 0.24F));
      this.part(this.second, model, c, 0.0, 0.0, 0.28 + this.body.height / this.s * 0.83 * floatUp, age * 1.86F, 0.35F, 0.48F, core, core, -1);
      this.drawVictim(
         c, victim, Vec3d.ZERO, 0.4 * this.s * floatUp, 0.43F * floatUp, -0.16F * floatUp, 1.0F - smooth(age, 1.48F, this.kind.impact), 1.0F
      );
      KillStormFlash.wave(c, this.base, age - this.kind.impact, 0.88F, 3.05F * this.s, this.light, 0.56F);
      Vec3d center = this.at(0.0, 0.0, 0.28 + this.body.height / this.s * 0.83);
      float flash = 1.0F - smooth(age, this.kind.impact, this.kind.impact + 0.36F);
      if (age >= this.kind.impact && flash > 0.0F) {
         c.sprite(
            Sprite.PIXEL_STAR, center.x, center.y, center.z, (0.88F + release) * this.s, age * 0.8F, Colors.fade(this.light, flash)
         );
      }

      KillStormFlash.embers(c, center, age - this.kind.impact, 1.29F * this.s, this.light, 31, this.yaw);
   }

   private void golem(Shapes.Ctx c, VertexConsumer model, VertexConsumer victim, float age, float settle) {
      float rise = Easing.outCubic(range(age, 0.12F, 0.79F));
      float hoist = smooth(age, 0.62F, 1.29F);
      float slam = Easing.outCubic(range(age, 1.33F, this.kind.impact));
      float retire = smooth(age, 2.17F, 3.47F);
      float bounce = recoil(age, this.kind.impact);
      double forward = -1.37 + 0.45 * slam;
      double lift = -1.56 * (1.0F - rise) - 1.76 * retire - 0.08 * slam + 0.07 * bounce;
      float size = this.s * (0.93F + 0.1F * rise) * settle;
      this.part(this.first, model, c, 0.0, forward, lift, 0.0F, 0.1F * slam, 0.0F, size, size, -1);

      for (int d = -1; d <= 1; d += 2) {
         float pitch = -0.3F - 2.28F * hoist * (1.0F - slam) - 0.35F * slam - 0.18F * bounce;
         double x = d * (1.17 - 0.77 * slam + 0.09 * bounce);
         this.part(
            this.second,
            model,
            c,
            x,
            forward + 0.19 + 0.34 * slam,
            lift + 1.22 + 0.16 * hoist - 0.21 * slam,
            d * 0.08F,
            pitch,
            d * (0.16F - 0.1F * slam),
            size,
            size,
            -1
         );
      }

      float crush = smooth(age, this.kind.impact - 0.07F, this.kind.impact + 0.18F);
      this.drawVictim(c, victim, this.front.multiply(this.s * 0.16 * crush), -0.32 * crush, 0.56F * rise, -0.31F * hoist, 1.0F - crush, 1.0F);
      KillStormFlash.wave(c, this.base, age - this.kind.impact, 0.88F, 3.75F * this.s, this.light, this.yaw);
      KillStormFlash.wave(c, this.base.add(0.0, 0.01, 0.0), age - this.kind.impact - 0.14F, 0.82F, 2.83F * this.s, this.light, this.yaw + 0.42F);
      KillStormFlash.embers(c, this.base, age - this.kind.impact, 1.61F * this.s, this.light, 41, this.yaw);
   }

   private Vec3d at(double x, double z, double y) {
      return this.base.add(this.right.multiply(x * this.s)).add(this.front.multiply(z * this.s)).add(0.0, y * this.s, 0.0);
   }

   private void part(
      BlockbenchEffectModel.Part part,
      VertexConsumer target,
      Shapes.Ctx c,
      double x,
      double z,
      double y,
      float turn,
      float pitch,
      float roll,
      float width,
      float height,
      int tint
   ) {
      if (!(width <= 0.003F) && !(height <= 0.003F)) {
         Vec3d p = this.at(x, z, y);
         part.draw(target, c.cam, p.x, p.y, p.z, this.yaw + turn, pitch, roll, width, height, tint);
      }
   }

   private void drawVictim(Shapes.Ctx c, VertexConsumer target, Vec3d shift, double lift, float arms, float pitch, float visibility, float scale) {
      if (!(visibility <= 0.025F)) {
         if (target != null && this.puppet != null) {
            float unit = this.body.height / 30.7F * scale;
            this.puppet.place(this.body.origin.add(shift), this.body.right, this.body.forward, unit, lift);
            this.puppet.look(visibility, -1.0E9, 0.0F, 0.0F, -1);
            this.puppet.clipBelow((float)((this.base.y + 0.05 - this.body.origin.y - lift) / unit));
            this.puppet.rootPitch = pitch;
            this.puppet.roll[2] = arms * 0.6F;
            this.puppet.roll[3] = -arms * 0.67F;
            this.puppet.pitch[2] = -arms * 0.89F;
            this.puppet.pitch[3] = -arms * 0.76F;
            this.puppet.pitch[4] = 0.26F * arms;
            this.puppet.pitch[5] = -0.39F * arms;
            this.puppet.draw(target, null, c.cam);
         } else {
            float half = this.body.pixel * 0.5F * scale * visibility;

            for (int i = 0; i < this.body.count; i++) {
               double y = this.body.y[i] + lift;
               if (!(y + half <= this.base.y + 0.03)) {
                  c.cube(this.body.x[i] + shift.x, y, this.body.z[i] + shift.z, half, this.body.yaw, pitch, this.body.color[i]);
               }
            }
         }
      }
   }

   private static float range(float age, float start, float end) {
      return Easing.clamp01((age - start) / (end - start));
   }

   private static float smooth(float age, float start, float end) {
      return Easing.smooth(range(age, start, end));
   }

   private static float recoil(float age, float impact) {
      float phase = range(age, impact, impact + 0.46F);
      return (float)Math.sin(Math.PI * phase) * (1.0F - phase);
   }

   @Environment(EnvType.CLIENT)
   enum Kind {
      GEYSER("glacial_geyser", -6690305, 0.65F, "block.snow.break", "block.glass.break"),
      BLOOM("amethyst_bloom", -24853, 1.91F, "block.amethyst_block.chime", "block.amethyst_block.break"),
      GOLEM("grave_golem", -6294336, 1.64F, "block.deepslate.break", "entity.iron_golem.attack");

      final BlockbenchEffectModel model;
      final BlockbenchEffectModel.Part rim;
      final int accent;
      final float impact;
      final String startSound;
      final String impactSound;

      Kind(String id, int accent, float impact, String startSound, String impactSound) {
         this.model = new BlockbenchEffectModel(id);
         this.rim = this.model.part("rim");
         this.accent = accent;
         this.impact = impact;
         this.startSound = startSound;
         this.impactSound = impactSound;
      }

      void play(float volume, BiConsumer<Float, Runnable> later) {
         Sounds.play(Sounds.vanilla(this.startSound), 0.82F, volume * 0.68F);
         later.accept(this.impact, (Runnable)() -> Sounds.play(Sounds.vanilla(this.impactSound), 0.85F, volume));
         if (this == GEYSER) {
            later.accept(1.43F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.glass.break"), 1.31F, volume * 0.8F));
         }
      }
   }
}
