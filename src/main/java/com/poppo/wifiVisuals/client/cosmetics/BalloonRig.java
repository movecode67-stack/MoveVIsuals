package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.Direction.Axis;

@Environment(EnvType.CLIENT)
public final class BalloonRig {
   private static final double STRING = 2.15;
   private static final int STRING_COLOR = -1185052;
   private final Scene.Local<Map<Integer, BalloonRig.State>> states = Scene.local(HashMap::new);

   public void begin() {
      for (BalloonRig.State s : this.states.get().values()) {
         s.seen = false;
      }
   }

   public void end() {
      this.states.get().values().removeIf(s -> !s.seen);
   }

   public void clear() {
      this.states.get().clear();
   }

   public void draw(VertexConsumer vc, VertexConsumer sprites, PlayerEntity p, float tickDelta, float dt, double now, Vec3d cam, BalloonDesign design, int color) {
      if (!p.isInvisible() && !p.isSpectator() && p.isAlive()) {
         BalloonRig.State st = (BalloonRig.State)this.states.get().computeIfAbsent(p.getId(), k -> new BalloonRig.State());
         st.seen = true;
         double scale = p.getScale();
         Vec3d feet = p.getLerpedPos(tickDelta);
         float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(p), p.bodyYaw));
         Vec3d right = new Vec3d(-Math.cos(yaw), 0.0, -Math.sin(yaw));
         double side = p.getMainArm() == Arm.field_6183 ? -1.0 : 1.0;
         boolean lying = Mc.isGliding(p) || p.getPose() == EntityPose.field_18079;
         double handY = lying ? 0.3 : (p.isInSneakingPose() ? 0.57 : 0.74);
         Vec3d hand = feet.add(0.0, handY * scale, 0.0).add(right.multiply(side * 0.37 * scale));
         if (!lying) {
            double swing = side * Mc.walkSwing(p, tickDelta);
            double forward = 0.52 * Math.sin(swing) * scale;
            hand = hand.add(-Math.sin(yaw) * forward, 0.52 * (1.0 - Math.cos(swing)) * scale, Math.cos(yaw) * forward);
         }

         double length = 2.15 * scale;
         double moved = Math.hypot(feet.x - st.lastX, feet.z - st.lastZ);
         boolean reset = !st.placed || moved > 6.0 || Math.abs(hand.y - st.height) > length + 4.0;
         if (reset) {
            st.speed = 0.0;
            st.placed = true;
         } else if (dt > 0.0F) {
            double speed = Math.min(1.0, moved / (5.6 * scale * dt));
            st.speed = st.speed + (speed - st.speed) * (1.0 - Math.exp(-7.0F * dt));
         }

         st.lastX = feet.x;
         st.lastZ = feet.z;
         double phase = p.getId() * 1.618;
         double behind = (0.74 + 0.39 * st.speed + 0.06 * Math.sin(now * 1.1 + phase)) * scale;
         double sideways = side * (0.88 + 0.1 * Math.cos(now * 1.35 + phase)) * scale;
         double x = feet.x + right.x * sideways + Math.sin(yaw) * behind;
         double z = feet.z + right.z * sideways - Math.cos(yaw) * behind;
         double dx = x - hand.x;
         double dz = z - hand.z;
         double topY = hand.y + Math.sqrt(Math.max(0.0, length * length - dx * dx - dz * dz));
         double targetY = topY - (0.04 + 0.035 * Math.sin(now * 2.1 + phase)) * scale;
         if (reset) {
            st.height = targetY;
         } else {
            st.height = st.height + (targetY - st.height) * (1.0 - Math.exp(-6.0F * dt));
         }

         st.height = Math.min(topY, Math.max(hand.y + 0.1 * scale, st.height));
         ClientWorld world = MinecraftClient.getInstance().world;
         if (world != null && !Stage.previewing()) {
            double top = st.height + design.height * scale;
            Mutable pos = new Mutable();

            for (int y = MathHelper.floor(hand.y); y <= MathHelper.floor(top); y++) {
               pos.set(MathHelper.floor(x), y, MathHelper.floor(z));
               VoxelShape shape = world.getBlockState(pos).getCollisionShape(world, pos);
               if (!shape.isEmpty() && !(y + shape.getMax(Axis.field_11052) <= hand.y)) {
                  double limit = y + shape.getMin(Axis.field_11052) - design.height * scale - 0.02;
                  if (st.height > limit) {
                     st.height = Math.max(hand.y + 0.1 * scale, limit);
                  }
                  break;
               }
            }
         }

         Vec3d knot = new Vec3d(x, st.height, z);
         Vec3d along = knot.subtract(hand);
         double span = along.length();
         Vec3d axis = span > 0.2 ? along.multiply(0.52 / span).add(0.0, 1.0, 0.0).normalize() : new Vec3d(0.0, 1.0, 0.0);
         double turn = -yaw - 0.14 + 0.32 * Math.sin(now * 0.8 + p.getId() * 0.27);
         double time = now + (p.getId() & 31) * 0.1875;
         double sag = Math.min(Math.max(0.0, length - span) * 0.45, 0.42 * scale);
         render(vc, sprites, design, color, cam, hand, knot, axis, turn, scale, time, sag);
      }
   }

   public static void sample(VertexConsumer vc, VertexConsumer sprites, Vec3d cam, BalloonDesign design, int color, double time) {
      double phase = time * Math.PI / 3.0;
      Vec3d knot = new Vec3d(0.5 + 0.04 * Math.sin(phase), 3201.14 + 0.036 * Math.sin(2.0 * phase), 0.5);
      Vec3d axis = new Vec3d(0.063 * Math.sin(phase), 1.0, 0.025 * Math.cos(phase)).normalize();
      Vec3d start = knot.add(-0.08 * Math.sin(phase), -1.0, 0.0);
      render(vc, sprites, design, color, cam, start, knot, axis, 0.14 * Math.sin(phase), 1.0, time, 0.0);
   }

   private static void render(
      VertexConsumer vc,
      VertexConsumer sprites,
      BalloonDesign design,
      int color,
      Vec3d cam,
      Vec3d hand,
      Vec3d knot,
      Vec3d axis,
      double turn,
      double scale,
      double time,
      double sag
   ) {
      Vec3d across = axis.crossProduct(new Vec3d(Math.sin(turn), 0.0, Math.cos(turn)));
      if (across.lengthSquared() < 1.0E-6) {
         across = axis.crossProduct(new Vec3d(1.0, 0.0, 0.0));
      }

      across = across.normalize();
      Vec3d depth = across.crossProduct(axis);
      float bright = MeshDraw.light(knot);
      boolean gold = design == BalloonDesign.FOIL_STAR;
      float materialLight = gold ? 1.0F : bright;
      float detailLight = design == BalloonDesign.FESTIVAL_LANTERN ? Math.max(0.7F, bright) : materialLight;
      if (gold) {
         starGlow(sprites, knot.subtract(cam), across, axis, scale, time);
      }

      design.model.draw(knot.subtract(cam), across.negate(), axis, depth, scale, color, design.trim, materialLight, detailLight, time, 0.0F);
      Vec3d along = knot.subtract(hand);
      int string = Colors.brightness(-1185052, bright);
      Vec3d prev = hand.subtract(cam);

      for (int i = 1; i <= 10; i++) {
         double t = i / 10.0;
         Vec3d point = hand.add(along.multiply(t)).add(0.0, -sag * Math.sin(Math.PI * t), 0.0).subtract(cam);
         MeshDraw.strip(vc, prev, point, 0.014 * scale, string);
         prev = point;
      }
   }

   private static void starGlow(VertexConsumer sprites, Vec3d knot, Vec3d across, Vec3d up, double scale, double time) {
      float pulse = (float)(0.5 + 0.5 * Math.sin(time * Math.PI));
      Vec3d middle = knot.add(up.multiply(0.46 * scale));
      halo(sprites, middle, scale * 0.77, 0.43F + 0.08F * pulse);
      halo(sprites, knot.add(up.multiply(0.81 * scale)), scale * 0.25, 0.39F);

      for (int side = -1; side <= 1; side += 2) {
         Vec3d arm = knot.add(up.multiply(0.54 * scale)).add(across.multiply(side * 0.35 * scale));
         Vec3d tip = knot.add(up.multiply(0.16 * scale)).add(across.multiply(side * 0.22 * scale));
         halo(sprites, arm, scale * 0.24, 0.34F);
         halo(sprites, tip, scale * 0.28, 0.41F + 0.09F * pulse);
      }
   }

   private static void halo(VertexConsumer sprites, Vec3d point, double size, float opacity) {
      double back = 1.0 + 0.7 * size / Math.max(0.5, point.length());
      point = point.multiply(back);
      size *= back;
      Sprite glow = Sprite.GLOW;
      WorldDraw.billboard(
         sprites,
         (float)point.x,
         (float)point.y,
         (float)point.z,
         (float)size,
         0.0F,
         glow.u0(),
         glow.v0(),
         glow.u1(),
         glow.v1(),
         Colors.fade(-19419, opacity)
      );
   }

   @Environment(EnvType.CLIENT)
   private static final class State {
      double lastX;
      double lastZ;
      double speed;
      double height;
      boolean placed;
      boolean seen;
   }
}
