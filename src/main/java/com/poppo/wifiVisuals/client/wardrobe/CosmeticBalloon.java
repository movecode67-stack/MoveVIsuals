package com.poppo.wifiVisuals.client.wardrobe;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.cosmetics.MeshDraw;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.world.ClientWorld;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class CosmeticBalloon {
   private static final double STRING = 1.3;
   private static final double LIFT = 7.0;
   private static final double DRAG = 2.4;
   private static final double BREEZE = 0.8;
   private static final double OUTWARD = 2.2;
   private static final double HEIGHT = 0.75;
   private static final int COLOR = -1185052;
   private final Scene.Local<CosmeticBalloon.State> states = Scene.local(CosmeticBalloon.State::new);
   private final Map<String, WorldDraw.Batch> batches = new HashMap();
   private static WorldDraw.Batch strings;

   public void forget() {
      this.states.get().placed = false;
   }

   public static void drawAll() {
      if (strings != null) {
         strings.draw();
      }

      Mc.drawInWorld(() -> MeshQueue.flush(CosmeticBalloon.class));
   }

   public void draw(PlayerEntity p, String id, float tickDelta) {
      CosmeticModel model = CosmeticModel.of(id);
      if (model != null && !p.isInvisible() && !p.isSpectator() && p.isAlive()) {
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         CosmeticBalloon.State st = this.states.get();
         double scale = p.getScale();
         double now = Scene.now();
         float dt = Scene.paused() ? 0.0F : Math.min(0.05F, Frame.delta());
         Vec3d feet = p.getLerpedPos(tickDelta);
         float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(p), p.bodyYaw));
         Vec3d left = new Vec3d(Math.cos(yaw), 0.0, Math.sin(yaw));
         Vec3d front = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
         double side = p.getMainArm() == Arm.field_6183 ? 1.0 : -1.0;
         boolean lying = Mc.isGliding(p) || p.getPose() == EntityPose.field_18079;
         double handY = lying ? 0.3 : (p.isInSneakingPose() ? 0.5 : 0.7);
         Vec3d hand = feet.add(0.0, handY * scale, 0.0).add(left.multiply(side * 0.37 * scale));
         double length = 1.3 * scale;
         if (!st.placed || hand.squaredDistanceTo(st.x, st.y, st.z) > 36.0) {
            Vec3d at = hand.add(left.multiply(side * length * 0.22)).add(front.multiply(-length * 0.2));
            st.x = at.x;
            st.y = hand.y + length * 0.95;
            st.z = at.z;
            st.vx = st.vy = st.vz = 0.0;
            st.placed = true;
         }

         if (dt > 0.0F) {
            st.vy += 7.0 * dt;
            st.vx = st.vx + (Math.sin(now * 0.9) * 0.8 + (left.x * side - front.x * 0.7) * 2.2) * dt;
            st.vz = st.vz + (Math.cos(now * 0.7) * 0.8 + (left.z * side - front.z * 0.7) * 2.2) * dt;
            double drag = Math.exp(-2.4 * dt);
            st.vx *= drag;
            st.vy *= drag;
            st.vz *= drag;
            st.x = st.x + st.vx * dt;
            st.y = st.y + st.vy * dt;
            st.z = st.z + st.vz * dt;
         }

         Vec3d pull = new Vec3d(st.x, st.y, st.z).subtract(hand);
         double reach = pull.length();
         if (reach > length) {
            Vec3d n = pull.multiply(1.0 / reach);
            st.x = hand.x + n.x * length;
            st.y = hand.y + n.y * length;
            st.z = hand.z + n.z * length;
            double out = st.vx * n.x + st.vy * n.y + st.vz * n.z;
            if (out > 0.0) {
               st.vx = st.vx - n.x * out;
               st.vy = st.vy - n.y * out;
               st.vz = st.vz - n.z * out;
            }
         }

         int light = 15728880;
         float bright = 1.0F;
         ClientWorld world = MinecraftClient.getInstance().world;
         if (world != null && !Stage.previewing()) {
            BlockPos above = BlockPos.ofFloored(st.x, st.y + 0.75 * scale, st.z);
            if (!world.getBlockState(above).getCollisionShape(world, above).isEmpty()) {
               st.y = Math.max(hand.y + 0.1, above.getY() - 0.75 * scale - 0.02);
               st.vy = Math.min(st.vy, 0.0);
            }

            BlockPos at = BlockPos.ofFloored(st.x, st.y + 0.3, st.z);
            light = world.getLightLevel(LightType.field_9282, at) << 4 | world.getLightLevel(LightType.field_9284, at) << 20;
            bright = MeshDraw.light(new Vec3d(st.x, st.y, st.z));
         }

         Vec3d knot = new Vec3d(st.x, st.y, st.z);
         Vec3d along = knot.subtract(hand);
         Vec3d up = along.lengthSquared() > 0.04
            ? along.normalize().multiply(0.5).add(0.0, 1.0, 0.0).normalize()
            : new Vec3d(0.0, 1.0, 0.0);
         double turn = 0.35 * Math.sin(now * 0.6);
         Vec3d look = front.multiply(Math.cos(turn)).add(left.multiply(Math.sin(turn)));
         Vec3d x = up.crossProduct(look).normalize();
         Vec3d z = x.crossProduct(up);
         Matrix4f at = new Matrix4f(
               (float)x.x,
               (float)x.y,
               (float)x.z,
               0.0F,
               (float)up.x,
               (float)up.y,
               (float)up.z,
               0.0F,
               (float)z.x,
               (float)z.y,
               (float)z.z,
               0.0F,
               (float)(knot.x - cam.x),
               (float)(knot.y - cam.y),
               (float)(knot.z - cam.z),
               1.0F
            )
            .scale((float)(scale * 0.9375 / 16.0))
            .translate(-8.0F, 0.0F, -8.0F);
         MeshQueue.Item item = MeshQueue.on() ? MeshQueue.add(CosmeticBalloon.class, model, light) : null;
         if (item != null) {
            model.pose(item.bones, "", at, (float)(Frame.time() % 4800.0));
         } else {
            WorldDraw.Batch batch = (WorldDraw.Batch)this.batches.computeIfAbsent(id, k -> new WorldDraw.Batch(model.layer(), 131072));
            model.draw(batch.begin(), "", at, (float)(Frame.time() % 4800.0), light);
            batch.draw();
         }

         if (strings == null) {
            strings = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 4096);
         }

         int color = Colors.brightness(-1185052, bright);
         double sag = Math.max(0.0, length - along.length()) * 0.45;
         Vec3d prev = hand.subtract(cam);

         for (int i = 1; i <= 10; i++) {
            double t = i / 10.0;
            Vec3d point = hand.add(along.multiply(t)).add(0.0, -sag * Math.sin(Math.PI * t), 0.0).subtract(cam);
            MeshDraw.strip(strings.begin(), prev, point, 0.014 * scale, color);
            prev = point;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class State {
      double x;
      double y;
      double z;
      double vx;
      double vy;
      double vz;
      boolean placed;
   }
}
