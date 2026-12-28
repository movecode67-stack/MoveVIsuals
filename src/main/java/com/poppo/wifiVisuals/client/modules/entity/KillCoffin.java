package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillCoffin extends Shapes.Shape {
   static final float SLAM = 1.82F;
   private static final float DUR = 4.3F;
   private static final int PALE = -5313303;
   private static final int TEAL = -10238520;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("coffin");
   private static final BlockbenchEffectModel.Part BASIN = MODEL.part("basin");
   private static final BlockbenchEffectModel.Part LID = MODEL.part("lid");
   private static final BlockbenchEffectModel.Part LOCK = MODEL.part("lock");
   private final KillVoxels.Kill kill;
   private final Voxels.Body body;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet player;
   private final Vec3d forward;
   private final Vec3d left;
   private final Vec3d center;
   private final float size;
   private final float yaw;
   private boolean slammed;

   KillCoffin(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.3F);
      this.kill = kill;
      this.skin = skin;
      this.player = skin == null ? null : skin.model();
      this.body = kill.body();
      this.forward = kill.away().negate();
      this.left = new Vec3d(-this.forward.z, 0.0, this.forward.x);
      this.yaw = (float)Math.atan2(this.forward.x, this.forward.z);
      float base = Math.max(0.64F, Math.max(this.body.height / 1.75F, this.body.limbs == null ? kill.w() * 1.31F : this.body.reach * 1.2F));
      this.size = base * Math.max(1.0F, kill.s() * 0.79F);
      double floor = KillVoxels.ground(kill.pos());
      this.center = new Vec3d(this.body.origin.x, Math.min(this.body.origin.y, floor + 0.43), this.body.origin.z)
         .subtract(this.forward.multiply(0.63 * this.size));
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer victim = this.skin != null && age < 1.82F ? this.skin.vertices(c) : null;
      this.drawScene(c, c.blocks(MODEL.layer()), victim, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer vc, VertexConsumer victim, float age) {
      float rise = Easing.outCubic(range(age, 0.05F, 0.62F));
      float drop = Easing.inOutCubic(range(age, 2.89F, 4.08F));
      double y = this.center.y - this.size * (1.83 * (1.0F - rise) + 2.32 * drop);
      float height = this.size * (0.28F + 0.72F * rise) * (1.0F - drop * 0.3F);
      if (rise > 0.0F && drop < 1.0F) {
         BASIN.draw(vc, c.cam, this.center.x, y, this.center.z, this.yaw, 0.0F, 0.0F, this.size, height, -1);
         float swing = Easing.inOutCubic(range(age, 1.28F, 1.82F));
         float open = 1.0F - swing;
         float bounce = age < 1.82F ? 0.0F : (float)Math.abs(Math.sin((age - 1.82F) * 31.0F)) * (float)Math.exp((1.82F - age) * 18.0F);
         Vec3d hinge = new Vec3d(this.center.x, y, this.center.z)
            .add(this.left.multiply(0.40625 * this.size))
            .add(this.forward.multiply(0.24625 * this.size));
         LID.draw(vc, c.cam, hinge.x, hinge.y, hinge.z, this.yaw + open * 1.84F + bounce * 0.09F, 0.0F, 0.0F, this.size, height, -1);
         this.drawGround(c, age);
         if (age >= 1.82F) {
            this.drawSeal(c, vc, age, y + height * 1.04);
         }
      }

      if (age < 1.82F) {
         this.placeVictim(c, victim, age);
      } else if (!this.slammed) {
         this.slammed = true;
         this.close();
      }
   }

   private void placeVictim(Shapes.Ctx c, VertexConsumer victim, float age) {
      float pull = Easing.inOutCubic(range(age, 0.47F, 1.52F));
      float recoil = (float)Math.sin(Math.PI * pull);
      double lift = (this.center.y + this.size * 3.4 / 16.0 - this.body.origin.y) * pull + this.size * recoil * 0.13;
      Vec3d root = this.body.origin.subtract(this.forward.multiply(this.size * 0.61 * pull)).add(0.0, lift, 0.0);
      float angle = -this.body.yaw + (float)Math.IEEEremainder(this.yaw + this.body.yaw, Math.PI * 2) * pull;
      if (victim != null) {
         Vec3d f = new Vec3d(Math.sin(angle), 0.0, Math.cos(angle));
         this.player.place(root, new Vec3d(-f.z, 0.0, f.x), f, this.body.height / 30.7F, 0.0);
         this.player.rootPitch = 0.23F * recoil;
         this.player.roll[2] = 0.42F * recoil;
         this.player.roll[3] = -0.31F * recoil;
         this.player.pitch[5] = 0.17F * recoil;
         this.player.look(1.0F, -1.0E9, 0.0F, 0.0F, -1);
         this.player.draw(victim, null, c.cam);
      } else {
         EffectBodyPose pose = new EffectBodyPose(root.x, root.y, root.z, 0.0F, 0.0F, 0.0F, angle, -0.23F * recoil, 0.0F);
         float fit = this.body.limbs == null ? 1.0F : 1.0F - pull * (1.0F - Math.min(1.0F, this.size * 0.42F / this.body.reach));

         for (int i = 0; i < this.body.count; i++) {
            pose.draw(c, this.body, i, this.body.pixel * 0.5F, this.body.color[i], fit);
         }
      }
   }

   private void drawSeal(Shapes.Ctx c, VertexConsumer vc, float age, double y) {
      float t = range(age, 1.82F, 2.49F);
      if (!(t >= 1.0F)) {
         Vec3d point = new Vec3d(this.center.x, y, this.center.z)
            .add(this.forward.multiply(this.size * (0.34 + 0.22 * t)));
         float swell = this.size * (0.36F + 1.45F * t) * (1.0F - t * t);
         LOCK.draw(vc, c.cam, point.x, point.y, point.z, this.yaw, 0.0F, t * 2.7F, swell, swell, -1);
         c.sprite(
            Sprite.PIXEL_PLUS,
            point.x,
            point.y,
            point.z,
            this.size * (0.23F + t * 0.54F),
            t * 1.6F,
            Colors.fade(-5313303, 0.79F * (1.0F - t))
         );
      }
   }

   private void drawGround(Shapes.Ctx c, float age) {
      float in = Easing.outCubic(range(age, 0.05F, 0.58F));
      float out = range(age, 3.18F, 4.08F);
      int color = Colors.fade(-10238520, in * (1.0F - out) * 0.66F);

      for (int i : new int[]{-1, 1}) {
         Vec3d a = this.center.add(this.left.multiply(this.size * 0.4 * i)).add(this.forward.multiply(this.size * 0.37));
         Vec3d b = a.add(this.left.multiply(in * i * this.size * 0.24));
         Vec3d d = b.add(this.forward.multiply(-in * this.size * 0.58));
         c.groundLine(
            a.x, a.z, b.x, b.z, this.center.y + 0.025, this.size * 0.024F, this.size * 0.018F, color, color
         );
         c.groundLine(
            b.x, b.z, d.x, d.z, this.center.y + 0.025, this.size * 0.018F, this.size * 0.012F, color, color
         );
      }
   }

   private void close() {
      CameraFx.shake(this.kill.shake() * 0.51F);

      for (int i = 0; i < 15; i++) {
         double side = i % 2 == 0 ? -1.0 : 1.0;
         Vec3d p = this.center
            .add(this.left.multiply(side * this.size * 0.42))
            .add(this.forward.multiply(this.size * 0.28))
            .add(0.0, this.size * (0.24 + i * 0.12), 0.0);
         Vec3d v = this.left.multiply(side * (1.0 + i % 4 * 0.38)).add(0.0, 0.6, 0.0);
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .drag(0.92F)
            .sprite(Sprite.PIXEL_PLUS)
            .size(0.081F * this.size, 0.01F)
            .life(0.4F + i % 4 * 0.06F)
            .color(i % 3 == 0 ? -5313303 : -10238520)
            .fade(0.0F, 0.68F);
      }
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }
}
