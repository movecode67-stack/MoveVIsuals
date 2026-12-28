package com.poppo.wifiVisuals.client.wardrobe;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class CosmeticTrail {
   private static final double INTERVAL = 0.58;
   private static final double LATERAL = 0.125;
   private static final double LIFE = 1.5;
   private static final int MAX = 8;
   private static final int LIGHT = 15728880;
   private static final ArrayDeque<CosmeticTrail.Step> STEPS = new ArrayDeque();
   private static double lx;
   private static double ly;
   private static double lz;
   private static double lt;
   private static double total;
   private static boolean lground;
   private static boolean has;
   private static int side = 1;
   private static World lastWorld;
   private static final Map<String, WorldDraw.Batch> PREVIEW = new HashMap();
   public static final double PACE = 2.4;

   private CosmeticTrail() {
   }

   private static double now() {
      return System.nanoTime() / 1.0E9;
   }

   public static void reset() {
      STEPS.clear();
      has = false;
      total = 0.0;
      side = 1;
   }

   public static void tick() {
      MinecraftClient mc = MinecraftClient.getInstance();
      ClientPlayerEntity p = mc.player;
      double t = now();

      while (!STEPS.isEmpty() && t - ((CosmeticTrail.Step)STEPS.peekFirst()).t() >= 1.5) {
         STEPS.pollFirst();
      }

      if (p != null && mc.world != null) {
         if (mc.world != lastWorld) {
            reset();
            lastWorld = mc.world;
         }

         Map<String, String> outfit = CosmeticDraw.outfit(p);
         String id = outfit == null ? null : (String)outfit.get("slad");
         if (id != null && CosmeticModel.of(id) != null) {
            double x = p.getX();
            double y = p.getY();
            double z = p.getZ();
            boolean ground = p.isOnGround() && !p.isTouchingWater() && !p.isSpectator();
            if (has && (lt > t || lt + 0.5 < t || Math.hypot(x - lx, z - lz) > 3.0 || Math.abs(y - ly) > 2.0)) {
               reset();
            }

            if (has && lground && ground) {
               double dx = x - lx;
               double dz = z - lz;
               double len = Math.hypot(dx, dz);
               if (len > 1.0E-5) {
                  double ux = dx / len;
                  double uz = dz / len;

                  double along;
                  for (along = 0.58 - total; along <= len + 1.0E-10; along += 0.58) {
                     double u = Math.min(1.0, along / len);
                     STEPS.addLast(
                        new CosmeticTrail.Step(
                           lx + u * dx + side * uz * 0.125,
                           ly + u * (y - ly),
                           lz + u * dz - side * ux * 0.125,
                           (float)Math.atan2(ux, uz),
                           lt + u * (t - lt),
                           id
                        )
                     );
                     if (STEPS.size() > 8) {
                        STEPS.pollFirst();
                     }

                     side = -side;
                  }

                  total = Math.max(0.0, 0.58 + len - along);
               }
            } else {
               total = 0.0;
            }

            lx = x;
            ly = y;
            lz = z;
            lt = t;
            lground = ground;
            has = true;
         } else {
            has = false;
         }
      } else {
         reset();
         lastWorld = null;
      }
   }

   public static void preview(String id, double x, double y, double z) {
      CosmeticModel m = CosmeticModel.of(id);
      if (m != null) {
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         double every = 0.24166666F;
         double t = now();
         double first = Math.floor(t / every) * every;
         WorldDraw.Batch batch = (WorldDraw.Batch)PREVIEW.computeIfAbsent(id, k -> new WorldDraw.Batch(m.layer(), 32768));
         VertexConsumer vc = batch.begin();

         for (int i = 0; i < 8; i++) {
            double born = first - i * every;
            double age = t - born;
            if (!(age >= 1.5) && !(age < 0.0)) {
               int foot = Math.floorMod(Math.round(born / every), 2L) == 0L ? 1 : -1;
               m.draw(
                  vc,
                  "",
                  new Matrix4f()
                     .translate((float)(x + foot * 0.125 - cam.x), (float)(y - cam.y + 0.002), (float)(z - age * 2.4 - cam.z))
                     .scale(0.0625F)
                     .translate(-8.0F, 0.0F, -8.0F),
                  (float)Math.min(1.499, age),
                  15728880
               );
            }
         }

         batch.draw();
      }
   }

   public static boolean any() {
      return !STEPS.isEmpty();
   }

   public static void draw(CosmeticDraw.Sink sink, MatrixStack matrices) {
      if (!STEPS.isEmpty()) {
         Vec3d cam = Mc.camPos();
         double t = now();

         for (CosmeticTrail.Step s : STEPS) {
            CosmeticModel m = CosmeticModel.of(s.id());
            if (m != null) {
               float age = (float)Math.min(1.499, Math.max(0.0, t - s.t()));
               matrices.push();
               matrices.translate(s.x() - cam.x, s.y() - cam.y + 0.002, s.z() - cam.z);
               matrices.multiply(RotationAxis.POSITIVE_Y.rotation(s.yaw()));
               matrices.scale(0.0625F, 0.0625F, 0.0625F);
               matrices.translate(-8.0F, 0.0F, -8.0F);
               Matrix4f base = new Matrix4f(matrices.peek().getPositionMatrix());
               sink.draw(m.layer(), vc -> m.draw(vc, "", base, age, 15728880));
               matrices.pop();
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Step(double x, double y, double z, float yaw, double t, String id) {
   }
}
