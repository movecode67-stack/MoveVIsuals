package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class KillFall {
   private final Voxels.Body body;
   private final KillShowcase.Puppet actor;
   private final Vec3d away;
   private final float distance;
   private final float flight;
   private final float loft;
   private final float faceAwayFromFall;
   private final double floor;

   KillFall(KillVoxels.Kill kill, KillPlayerSkin skin, float reach, float flight, float loft) {
      this.body = kill.body();
      this.actor = skin == null ? null : skin.model();
      this.away = kill.away();
      this.floor = KillVoxels.ground(kill.pos());
      this.distance = this.clearDistance(reach * kill.s(), kill.w());
      this.flight = flight;
      this.loft = loft * kill.s();
      this.faceAwayFromFall = (float)Math.atan2(-this.away.dotProduct(this.body.right), -this.away.dotProduct(this.body.forward));
   }

   private float clearDistance(float reach, float width) {
      if (Scene.preview()) {
         return reach;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null && mc.player != null) {
            Vec3d from = this.body.origin.add(0.0, this.body.height * 0.46, 0.0);
            BlockHitResult hit = mc.world
               .raycast(
                  new RaycastContext(
                     from, from.add(this.away.multiply(reach + width * 0.31)), ShapeType.field_17558, FluidHandling.field_1348, mc.player
                  )
               );
            return hit.getType() == Type.field_1333
               ? reach
               : Math.max(0.0F, Math.min(reach, (float)from.distanceTo(hit.getPos()) - width * 0.31F));
         } else {
            return reach;
         }
      }
   }

   Vec3d landing() {
      Vec3d end = this.body.origin.add(this.away.multiply(this.distance));
      return new Vec3d(end.x, this.groundAt(end), end.z);
   }

   private double groundAt(Vec3d at) {
      Vec3d probe = new Vec3d(at.x, Math.max(this.floor, this.body.origin.y) + 0.28, at.z);
      double result = KillVoxels.ground(probe);
      return result == probe.y ? this.floor : result;
   }

   void draw(Shapes.Ctx c, VertexConsumer skin, float time, float windup, float opacity) {
      if (!(opacity < 0.026F)) {
         float t = Math.max(0.0F, time);
         float airborne = Easing.clamp01(t / this.flight);
         float after = Math.max(0.0F, t - this.flight);
         float slide = 1.0F - (float)Math.exp(-2.65F * t);
         Vec3d at = this.body.origin.add(this.away.multiply(this.distance * slide));
         double floorAt = time <= 0.0F ? this.floor : this.groundAt(at);
         float rise = this.loft * 4.0F * airborne * (1.0F - airborne);
         float rebound = hop(after, 0.0F, 0.28F) * this.loft * 0.29F + hop(after, 0.28F, 0.43F) * this.loft * 0.1F;
         double base = this.body.origin.y + (floorAt - this.body.origin.y) * airborne + rise + rebound;
         float swing = 0.5F + 0.5F * (float)Math.cos(t * 10.0F);
         float damp = (float)Math.exp(-5.2F * after);
         float turn = Easing.outCubic(airborne);
         float pitch = 1.56F * turn - windup * 0.1F * (1.0F - turn);
         float roll = turn * 0.31F * (float)Math.sin(t * 12.0F) * damp;
         double yaw = this.faceAwayFromFall * Easing.smooth(airborne);
         if (this.body.onFours()) {
            yaw = 0.0;
            roll += this.faceAwayFromFall < 0.0F ? -pitch : pitch;
            pitch = 0.0F;
         }

         double cs = Math.cos(yaw);
         double sn = Math.sin(yaw);
         Vec3d right = this.body.right.multiply(cs).subtract(this.body.forward.multiply(sn));
         Vec3d forward = this.body.forward.multiply(cs).add(this.body.right.multiply(sn));
         if (this.actor == null) {
            this.drawCaptured(c, at, base, right, forward, turn, pitch, roll, opacity);
         } else if (skin != null) {
            this.actor.rootPitch = pitch;
            this.actor.rootRoll = roll;
            float loose = turn * damp;
            this.actor.pitch[0] = 0.17F * turn - 0.53F * loose * swing;
            this.actor.pitch[2] = -0.21F * turn - loose * (0.67F + 0.92F * swing);
            this.actor.pitch[3] = 0.26F * turn + loose * (1.25F - 0.43F * swing);
            this.actor.roll[2] = (0.56F + 0.33F * damp) * turn;
            this.actor.roll[3] = -(0.22F + 0.62F * damp) * turn;
            this.actor.pitch[4] = -turn * 0.16F - 0.91F * swing * loose;
            this.actor.pitch[5] = turn * 0.31F + (0.55F - 0.82F * swing) * loose;
            this.actor.roll[5] = -0.3F * turn;
            Vec3d feet = new Vec3d(at.x, base, at.z);
            float pixel = this.body.height / 30.7F;
            this.actor.place(feet, right, forward, pixel, 0.0);
            double clearance = base - this.actor.lowestY();
            this.actor.place(feet, right, forward, pixel, clearance * turn);
            this.actor.look(opacity, -1.0E9, 0.0F, 0.0F, -1);
            this.actor.draw(skin, null, c.cam);
         }
      }
   }

   private static float hop(float time, float from, float to) {
      float t = Easing.clamp01((time - from) / (to - from));
      return 4.0F * t * (1.0F - t);
   }

   private void drawCaptured(
      Shapes.Ctx c, Vec3d at, double base, Vec3d bodyRight, Vec3d bodyForward, float turn, float pitch, float roll, float opacity
   ) {
      Quaternionf pose = new Quaternionf().rotationZ(roll).rotateX(-pitch);
      Vector3f r = pose.transform(new Vector3f(1.0F, 0.0F, 0.0F));
      Vector3f u = pose.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      Vector3f f = pose.transform(new Vector3f(0.0F, 0.0F, 1.0F));
      float half = this.body.pixel * 0.5F;
      float pivot = this.body.height * 0.38F;
      float edge = half * (Math.abs(r.y) + Math.abs(u.y) + Math.abs(f.y));
      double min = 0.0;

      for (int i = 0; i < this.body.count; i++) {
         min = Math.min(min, this.body.lr[i] * r.y + (this.body.lu[i] - pivot) * u.y + this.body.lf[i] * f.y + pivot - edge);
      }

      Vec3d right = world(r, bodyRight, bodyForward).multiply(half);
      Vec3d up = world(u, bodyRight, bodyForward).multiply(half);
      Vec3d front = world(f, bodyRight, bodyForward).multiply(half);
      Vector3f dest = new Vector3f();

      for (int i = 0; i < this.body.count; i++) {
         pose.transform(dest.set(this.body.lr[i], this.body.lu[i] - pivot, this.body.lf[i]));
         Vec3d p = world(dest, bodyRight, bodyForward);
         c.cube(
            at.x + p.x,
            base + p.y + pivot - min * turn,
            at.z + p.z,
            (float)right.x,
            (float)right.y,
            (float)right.z,
            (float)up.x,
            (float)up.y,
            (float)up.z,
            (float)front.x,
            (float)front.y,
            (float)front.z,
            Colors.fade(this.body.color[i], opacity)
         );
      }
   }

   private static Vec3d world(Vector3f v, Vec3d right, Vec3d forward) {
      return new Vec3d(right.x * v.x + forward.x * v.z, v.y, right.z * v.x + forward.z * v.z);
   }
}
