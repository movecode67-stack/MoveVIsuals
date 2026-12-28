package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.world.fx.MobLimbs;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillRagdoll {
   private static final double STEP = 0.008333334F;
   private static final int SOLVER_PASSES = 6;
   private static final int MAX_STEPS = 600;
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   private static final int TORSO = 1;
   private final Voxels.Body body;
   private final KillShowcase.Puppet model;
   private final float pixel;
   private final KillRagdoll.Piece[] pieces;
   private final int[] labels;
   private final List<KillRagdoll.Joint> joints = new ArrayList();
   private final List<Box> terrain = new ArrayList();
   private final List<Box> nearby = new ArrayList();
   private final boolean usePlane;
   private final double floor;
   private int step;
   private Vec3d landing;
   private boolean landed;

   KillRagdoll(KillVoxels.Kill kill, KillPlayerSkin skin, boolean separated, float force) {
      this.body = kill.body();
      this.model = skin == null ? null : skin.model();
      this.pixel = this.body.height / 30.7F;
      this.floor = KillVoxels.ground(kill.pos());
      MinecraftClient mc = MinecraftClient.getInstance();
      this.usePlane = Scene.preview() || mc == null || mc.world == null;
      if (!this.usePlane) {
         double reach = 4.0F + 4.0F * kill.s();
         Vec3d at = this.body.origin;
         Box region = new Box(
            at.x - reach,
            at.y - 12.0,
            at.z - reach,
            at.x + reach,
            at.y + this.body.height + 3.0,
            at.z + reach
         );

         for (VoxelShape shape : mc.world.getBlockCollisions(mc.player, region)) {
            this.terrain.addAll(shape.getBoundingBoxes());
         }
      }

      MobLimbs limbs = this.model == null ? this.body.limbs : null;
      this.labels = this.model != null ? null : (limbs != null ? this.body.limb : (separated ? KillScenes.Pieces.limbs(this.body) : new int[this.body.count]));
      this.pieces = new KillRagdoll.Piece[limbs != null ? limbs.count : (this.model == null && !separated ? 1 : 6)];
      Vec3d away = kill.away();
      Vec3d over = this.body.onFours() ? this.body.right.multiply(away.dotProduct(this.body.right) < 0.0 ? -1.0 : 1.0) : away;
      Vec3d sideways = new Vec3d(over.z, 0.0, -over.x);

      for (int part = 0; part < this.pieces.length; part++) {
         Vec3d[] bounds = this.model == null ? this.capturedBounds(part) : this.model.bounds(part, this.pixel);
         if (bounds != null) {
            Vec3d center = bounds[0].lerp(bounds[1], 0.5);
            double spread = Math.copySign(1.0, center.x) * (0.65 + part % 3 * 0.28);
            Vec3d velocity = away.multiply(force * (1.65 + (separated ? part % 3 * 0.36 : 0.0)))
               .add(0.0, force * (1.13 + (separated ? part % 3 * 0.69 : 0.0)), 0.0);
            Vec3d spin = sideways.multiply(force * (separated ? 3.5 + part * 0.55 : 2.85));
            if (separated) {
               velocity = velocity.add(this.body.right.multiply(spread * force)).add(away.multiply(part == 1 ? -force * 1.35 : 0.0));
               spin = spin.add(UP.multiply(force * (part % 2 == 0 ? 2.6 : -2.6)));
            } else {
               velocity = velocity.add(over.multiply(force * (center.y / this.body.height - 0.32) * (over == away ? 2.55 : 4.4)));
               spin = spin.add(UP.multiply(spread * 0.46 * force));
               if (part >= 2) {
                  double swing = part <= 3 ? 2.7 : 1.1;
                  spin = spin.add(this.body.forward.multiply(Math.copySign(swing * force, center.x)));
               }
            }

            if (this.pieces.length == 1) {
               spin = spin.multiply(2.1);
            }

            this.pieces[part] = new KillRagdoll.Piece(bounds, this.rest(center), velocity, spin, part == 1 ? 2.75 : (part == 0 ? 1.35 : 0.88));
         }
      }

      if (this.model != null && !separated) {
         this.joint(0, 0.0F, 24.0F);
         this.joint(2, 4.0F, 22.0F);
         this.joint(3, -4.0F, 22.0F);
         this.joint(4, 2.0F, 12.0F);
         this.joint(5, -2.0F, 12.0F);
      }

      if (limbs != null && !separated) {
         for (int i = 0; i < limbs.count; i++) {
            int from = limbs.parent[i];
            if (from >= 0 && this.pieces[i] != null && this.pieces[from] != null) {
               float[] at = limbs.joint[i];
               this.joints.add(new KillRagdoll.Joint(this.pieces[from], this.pieces[i], new Vec3d(at[0], at[1], at[2])));
            }
         }
      }
   }

   void advance(float age) {
      int target = Math.min(600, (int)(Math.max(0.0F, age) / 0.008333334F));

      while (this.step < target) {
         this.step++;
         this.simulate();
      }
   }

   Vec3d takeLanding() {
      Vec3d point = this.landing;
      this.landing = null;
      return point;
   }

   Vec3d center() {
      KillRagdoll.Piece torso = this.pieces.length > 1 ? this.pieces[1] : this.pieces[0];
      return torso == null ? this.body.origin : torso.pose().center;
   }

   void draw(Shapes.Ctx c, VertexConsumer target, float opacity, int tint) {
      if (!(opacity < 0.025F)) {
         KillRagdoll.Pose[] poses = new KillRagdoll.Pose[this.pieces.length];

         for (int part = 0; part < this.pieces.length; part++) {
            if (this.pieces[part] != null) {
               poses[part] = this.pieces[part].pose();
            }
         }

         if (this.model != null) {
            if (target != null) {
               for (int part = 0; part < poses.length; part++) {
                  KillRagdoll.Pose pose = poses[part];
                  this.model.drawPart(target, c.cam, part, pose.center, pose.right, pose.up, pose.forward, this.pixel, opacity, tint);
               }
            }
         } else {
            float half = this.body.pixel * 0.5F;

            for (int i = 0; i < this.body.count; i++) {
               int part = this.labels[i];
               KillRagdoll.Pose p = poses[part];
               Vec3d rest = this.pieces[part].localCenter;
               double r = this.body.lr[i] - rest.x;
               double u = this.body.lu[i] - rest.y;
               double f = this.body.lf[i] - rest.z;
               int color = Colors.fade(this.body.color[i], opacity);
               c.cube(
                  p.center.x + r * p.right.x + u * p.up.x + f * p.forward.x,
                  p.center.y + r * p.right.y + u * p.up.y + f * p.forward.y,
                  p.center.z + r * p.right.z + u * p.up.z + f * p.forward.z,
                  (float)p.right.x * half,
                  (float)p.right.y * half,
                  (float)p.right.z * half,
                  (float)p.up.x * half,
                  (float)p.up.y * half,
                  (float)p.up.z * half,
                  (float)p.forward.x * half,
                  (float)p.forward.y * half,
                  (float)p.forward.z * half,
                  color,
                  true
               );
            }
         }
      }
   }

   private Vec3d[] capturedBounds(int part) {
      double x0 = Double.POSITIVE_INFINITY;
      double y0 = x0;
      double z0 = x0;
      double x1 = -x0;
      double y1 = x1;
      double z1 = x1;

      for (int i = 0; i < this.body.count; i++) {
         if (this.labels[i] == part) {
            x0 = Math.min(x0, this.body.lr[i]);
            y0 = Math.min(y0, this.body.lu[i]);
            z0 = Math.min(z0, this.body.lf[i]);
            x1 = Math.max(x1, this.body.lr[i]);
            y1 = Math.max(y1, this.body.lu[i]);
            z1 = Math.max(z1, this.body.lf[i]);
         }
      }

      if (!Double.isFinite(x0)) {
         return null;
      }

      float half = this.body.pixel * 0.5F;
      return new Vec3d[]{new Vec3d(x0 - half, y0 - half, z0 - half), new Vec3d(x1 + half, y1 + half, z1 + half)};
   }

   private Vec3d rest(Vec3d local) {
      return this.body
         .origin
         .add(this.body.right.multiply(local.x))
         .add(0.0, local.y, 0.0)
         .add(this.body.forward.multiply(local.z));
   }

   private void joint(int part, float x, float y) {
      Vec3d rest = new Vec3d(x * this.pixel, y * this.pixel, 0.0);
      this.joints.add(new KillRagdoll.Joint(this.pieces[1], this.pieces[part], rest));
   }

   private void simulate() {
      for (KillRagdoll.Piece piece : this.pieces) {
         if (piece != null) {
            for (KillRagdoll.Node n : piece.nodes) {
               n.integrate();
            }
         }
      }

      if (!this.usePlane) {
         this.collectNearby();
      }

      for (int pass = 0; pass < 6; pass++) {
         for (KillRagdoll.Piece piece : this.pieces) {
            if (piece != null) {
               piece.stiffen();
            }
         }

         for (KillRagdoll.Joint joint : this.joints) {
            joint.solve();
         }

         for (KillRagdoll.Piece piece : this.pieces) {
            if (piece != null) {
               for (KillRagdoll.Node n : piece.nodes) {
                  this.collide(n);
               }
            }
         }
      }

      for (KillRagdoll.Piece piece : this.pieces) {
         if (piece != null) {
            for (KillRagdoll.Node n : piece.nodes) {
               if (n.contact == 3 && n.downSpeed < -0.026 && this.step > 11 && !this.landed) {
                  this.landing = n.position();
                  this.landed = true;
               }

               n.react();
            }
         }
      }
   }

   private void collectNearby() {
      double x0 = Double.POSITIVE_INFINITY;
      double y0 = x0;
      double z0 = x0;
      double x1 = -x0;
      double y1 = x1;
      double z1 = x1;

      for (KillRagdoll.Piece piece : this.pieces) {
         if (piece != null) {
            for (KillRagdoll.Node n : piece.nodes) {
               x0 = Math.min(x0, n.x);
               y0 = Math.min(y0, n.y);
               z0 = Math.min(z0, n.z);
               x1 = Math.max(x1, n.x);
               y1 = Math.max(y1, n.y);
               z1 = Math.max(z1, n.z);
            }
         }
      }

      this.nearby.clear();

      for (Box box : this.terrain) {
         if (box.maxX >= x0 - 0.16
            && box.minX <= x1 + 0.16
            && box.maxY >= y0 - 0.23
            && box.minY <= y1 + 0.23
            && box.maxZ >= z0 - 0.16
            && box.minZ <= z1 + 0.16) {
            this.nearby.add(box);
         }
      }
   }

   private void collide(KillRagdoll.Node n) {
      if (this.usePlane) {
         if (n.y <= this.floor + 0.002) {
            n.y = this.floor + 0.002;
            n.contact = 3;
         }
      } else {
         for (Box box : this.nearby) {
            if (!(n.x <= box.minX) && !(n.x >= box.maxX) && !(n.z <= box.minZ) && !(n.z >= box.maxZ)) {
               if (n.py >= box.maxY && n.y <= box.maxY && n.y >= box.minY - 0.24) {
                  n.y = box.maxY + 0.002;
                  n.contact = 3;
               } else if (!(n.y <= box.minY) && !(n.y >= box.maxY)) {
                  double dx = Math.min(n.x - box.minX, box.maxX - n.x);
                  double dy = Math.min(n.y - box.minY, box.maxY - n.y);
                  double dz = Math.min(n.z - box.minZ, box.maxZ - n.z);
                  if (dy <= dx && dy <= dz) {
                     boolean top = n.y > (box.minY + box.maxY) * 0.5;
                     n.y = top ? box.maxY + 0.002 : box.minY - 0.002;
                     n.contact = top ? 3 : 4;
                  } else if (dx <= dz) {
                     boolean right = n.x > (box.minX + box.maxX) * 0.5;
                     n.x = right ? box.maxX + 0.002 : box.minX - 0.002;
                     n.contact = right ? 1 : 2;
                  } else {
                     boolean near = n.z > (box.minZ + box.maxZ) * 0.5;
                     n.z = near ? box.maxZ + 0.002 : box.minZ - 0.002;
                     n.contact = near ? 5 : 6;
                  }
               }
            }
         }
      }
   }

   private static double unit(double t, double min, double max) {
      return Math.max(0.0, Math.min(1.0, (t - min) / (max - min)));
   }

   @Environment(EnvType.CLIENT)
   private static final class Joint {
      final KillRagdoll.Piece a;
      final KillRagdoll.Piece b;
      final double[] wa;
      final double[] wb;
      final double denominator;

      Joint(KillRagdoll.Piece a, KillRagdoll.Piece b, Vec3d local) {
         this.a = a;
         this.b = b;
         this.wa = a.weights(local);
         this.wb = b.weights(local);
         this.denominator = 1.0 / (Arrays.stream(this.wa).map(w -> w * w).sum() * a.invMass + Arrays.stream(this.wb).map(w -> w * w).sum() * b.invMass);
      }

      void solve() {
         double x = 0.0;
         double y = 0.0;
         double z = 0.0;

         for (int i = 0; i < 8; i++) {
            KillRagdoll.Node p = this.a.nodes[i];
            KillRagdoll.Node q = this.b.nodes[i];
            x += q.x * this.wb[i] - p.x * this.wa[i];
            y += q.y * this.wb[i] - p.y * this.wa[i];
            z += q.z * this.wb[i] - p.z * this.wa[i];
         }

         for (int i = 0; i < 8; i++) {
            double c1 = this.wa[i] * this.a.invMass * this.denominator;
            double c2 = -this.wb[i] * this.b.invMass * this.denominator;
            this.a.nodes[i].add(c1 * x, c1 * y, c1 * z);
            this.b.nodes[i].add(c2 * x, c2 * y, c2 * z);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Node {
      double x;
      double y;
      double z;
      double px;
      double py;
      double pz;
      double downSpeed;
      int contact;

      Node(Vec3d p, Vec3d v) {
         this.x = p.x;
         this.y = p.y;
         this.z = p.z;
         this.px = this.x - v.x * 0.008333334F;
         this.py = this.y - v.y * 0.008333334F;
         this.pz = this.z - v.z * 0.008333334F;
      }

      void integrate() {
         double vx = (this.x - this.px) * 0.993;
         double vy = (this.y - this.py) * 0.993 - 9.375E-4;
         double vz = (this.z - this.pz) * 0.993;
         this.px = this.x;
         this.py = this.y;
         this.pz = this.z;
         this.downSpeed = vy;
         this.add(vx, vy, vz);
         this.contact = 0;
      }

      void react() {
         if (this.contact != 0) {
            double vx = (this.x - this.px) * 0.83;
            double vy = (this.y - this.py) * 0.83;
            double vz = (this.z - this.pz) * 0.83;
            switch (this.contact) {
               case 1:
               case 2:
                  vx *= -0.2;
                  break;
               case 3:
                  vy = this.downSpeed < -0.019 ? -0.22 * this.downSpeed : 0.0;
                  break;
               case 4:
                  vy = -0.17 * Math.max(0.0, vy);
                  break;
               case 5:
               case 6:
                  vz *= -0.2;
            }

            this.px = this.x - vx;
            this.py = this.y - vy;
            this.pz = this.z - vz;
         }
      }

      void add(double dx, double dy, double dz) {
         this.x += dx;
         this.y += dy;
         this.z += dz;
      }

      Vec3d position() {
         return new Vec3d(this.x, this.y, this.z);
      }
   }

   @Environment(EnvType.CLIENT)
   private final class Piece {
      final KillRagdoll.Node[] nodes = new KillRagdoll.Node[8];
      final double[] lengths = new double[28];
      final Vec3d min;
      final Vec3d max;
      final Vec3d localCenter;
      final double invMass;

      Piece(Vec3d[] bounds, Vec3d center, Vec3d velocity, Vec3d spin, double mass) {
         this.min = bounds[0];
         this.max = bounds[1];
         this.localCenter = this.min.lerp(this.max, 0.5);
         this.invMass = 1.0 / mass;

         for (int i = 0; i < 8; i++) {
            Vec3d at = KillRagdoll.this.rest(
               new Vec3d(
                  (i & 1) == 0 ? this.min.x : this.max.x,
                  (i & 2) == 0 ? this.min.y : this.max.y,
                  (i & 4) == 0 ? this.min.z : this.max.z
               )
            );
            Vec3d v = velocity.add(spin.crossProduct(at.subtract(center)));
            this.nodes[i] = new KillRagdoll.Node(at, v);
         }

         int at = 0;

         for (int a = 0; a < 8; a++) {
            for (int b = a + 1; b < 8; b++) {
               this.lengths[at++] = this.nodes[a].position().distanceTo(this.nodes[b].position());
            }
         }
      }

      void stiffen() {
         int at = 0;

         for (int a = 0; a < 8; a++) {
            for (int b = a + 1; b < 8; b++) {
               KillRagdoll.Node p = this.nodes[a];
               KillRagdoll.Node q = this.nodes[b];
               double x = q.x - p.x;
               double y = q.y - p.y;
               double z = q.z - p.z;
               double length = Math.sqrt(x * x + y * y + z * z);
               double rest = this.lengths[at++];
               if (!(length < 1.0E-7)) {
                  double error = 0.5 * (length - rest) / length;
                  p.add(x * error, y * error, z * error);
                  q.add(-x * error, -y * error, -z * error);
               }
            }
         }
      }

      double[] weights(Vec3d point) {
         double x = KillRagdoll.unit(point.x, this.min.x, this.max.x);
         double y = KillRagdoll.unit(point.y, this.min.y, this.max.y);
         double z = KillRagdoll.unit(point.z, this.min.z, this.max.z);
         double[] out = new double[8];

         for (int i = 0; i < 8; i++) {
            out[i] = ((i & 1) == 0 ? 1.0 - x : x) * ((i & 2) == 0 ? 1.0 - y : y) * ((i & 4) == 0 ? 1.0 - z : z);
         }

         return out;
      }

      KillRagdoll.Pose pose() {
         Vec3d center = Vec3d.ZERO;
         Vec3d r = Vec3d.ZERO;
         Vec3d u = Vec3d.ZERO;
         Vec3d f = Vec3d.ZERO;

         for (int i = 0; i < 8; i++) {
            Vec3d p = this.nodes[i].position();
            center = center.add(p);
            r = r.add(p.multiply((i & 1) == 0 ? -1.0 : 1.0));
            u = u.add(p.multiply((i & 2) == 0 ? -1.0 : 1.0));
            f = f.add(p.multiply((i & 4) == 0 ? -1.0 : 1.0));
         }

         r = r.normalize();
         u = u.subtract(r.multiply(r.dotProduct(u))).normalize();
         if (!(r.lengthSquared() < 0.5) && !(u.lengthSquared() < 0.5)) {
            Vec3d front = u.crossProduct(r).normalize();
            if (front.dotProduct(f) < 0.0) {
               front = front.multiply(-1.0);
            }

            return new KillRagdoll.Pose(center.multiply(0.125), r, u, front);
         } else {
            return new KillRagdoll.Pose(center.multiply(0.125), KillRagdoll.this.body.right, KillRagdoll.UP, KillRagdoll.this.body.forward);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Pose(Vec3d center, Vec3d right, Vec3d up, Vec3d forward) {
   }
}
