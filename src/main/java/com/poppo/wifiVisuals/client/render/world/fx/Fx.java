package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.BlockPos.Mutable;

@Environment(EnvType.CLIENT)
public final class Fx {
   private static final int MAX = 9000;
   private static List<Fx.P> LIVE = new ArrayList(2048);
   private static List<Fx.P> PENDING = new ArrayList();
   private static final Random RANDOM = new Random();
   private static WorldDraw.Batch addBatch;
   private static WorldDraw.Batch alphaBatch;
   private static final Mutable MUT = new Mutable();

   static void swap(Fx.Store s) {
      List<Fx.P> a = LIVE;
      List<Fx.P> b = PENDING;
      LIVE = s.live;
      PENDING = s.pending;
      s.live = a;
      s.pending = b;
   }

   private Fx() {
   }

   public static Random random() {
      return RANDOM;
   }

   public static Fx.P spawn() {
      Fx.P p = new Fx.P();
      p.seed = RANDOM.nextFloat() * 100.0F;
      if (LIVE.size() + PENDING.size() < 9000) {
         PENDING.add(p);
      }

      return p;
   }

   public static int count() {
      return LIVE.size();
   }

   public static void clear() {
      LIVE.clear();
      PENDING.clear();
   }

   public static void tick() {
   }

   private static void simulate(float dt) {
      if (!PENDING.isEmpty()) {
         LIVE.addAll(PENDING);
         PENDING.clear();
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      float dragPow = dt * 20.0F;

      for (int i = LIVE.size() - 1; i >= 0; i--) {
         Fx.P p = (Fx.P)LIVE.get(i);
         p.life += dt;
         if (p.life >= p.maxLife) {
            int last = LIVE.size() - 1;
            LIVE.set(i, (Fx.P)LIVE.get(last));
            LIVE.remove(last);
         } else {
            float d = (float)Math.pow(p.drag, dragPow);
            p.vx *= d;
            p.vy = p.vy * d - p.gravity * dt;
            p.vz *= d;
            double nx = p.x + p.vx * dt;
            double ny = p.y + p.vy * dt;
            double nz = p.z + p.vz * dt;
            boolean preview = Scene.preview();
            if (p.collide && (preview || mc.world != null) && p.vy < 0.0F) {
               double floor = preview ? Scene.floorTop(ny) : Double.NaN;
               boolean hit;
               if (preview) {
                  hit = !Double.isNaN(floor);
               } else {
                  MUT.set(nx, ny, nz);
                  hit = !mc.world.getBlockState(MUT).getCollisionShape(mc.world, MUT).isEmpty();
               }

               if (hit) {
                  ny = preview ? floor + 0.01 : Math.floor(ny) + 1.0 + 0.01;
                  if (p.stick) {
                     p.vx = 0.0F;
                     p.vy = 0.0F;
                     p.vz = 0.0F;
                     p.gravity = 0.0F;
                     p.collide = false;
                     p.maxLife = Math.min(p.maxLife, p.life + 1.6F);
                  } else {
                     p.vy = -p.vy * 0.25F;
                     p.vx *= 0.6F;
                     p.vz *= 0.6F;
                  }
               }
            }

            p.x = nx;
            p.y = ny;
            p.z = nz;
            p.rot = p.rot + p.spin * dt;
         }
      }
   }

   public static void render(float tickDelta) {
      float dt = Scene.paused() ? 0.0F : Frame.delta();
      simulate(dt);
      if (!LIVE.isEmpty()) {
         WorldDraw.beginFrame();
         if (addBatch == null) {
            addBatch = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 262144);
            alphaBatch = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 65536);
         }

         Vec3d cam = WorldDraw.camera();
         VertexConsumer add = null;
         VertexConsumer alpha = null;
         double maxDist2 = 25600.0;

         for (Fx.P p : LIVE) {
            double rx = p.x - cam.x;
            double ry = p.y - cam.y;
            double rz = p.z - cam.z;
            double d2 = rx * rx + ry * ry + rz * rz;
            if (!(d2 > maxDist2)) {
               float t = p.life / p.maxLife;
               float a = d2 < 0.81 ? (float)Math.sqrt(d2) / 0.9F : 1.0F;
               if (p.fadeIn > 0.0F && t < p.fadeIn) {
                  a *= t / p.fadeIn;
               }

               if (p.fadeOut > 0.0F && t > 1.0F - p.fadeOut) {
                  a *= Math.min(1.0F, (1.0F - t) / p.fadeOut);
               }

               if (p.flicker > 0.0F) {
                  a *= 1.0F - p.flicker * (0.5F + 0.5F * (float)Math.sin(p.seed + p.life * 13.0F));
               }

               int col = p.colorEnd != 0 ? Colors.lerp(p.color, p.colorEnd, t) : p.color;
               col = Colors.fade(col, a);
               if (Colors.alpha(col) >= 2) {
                  float size = p.sizeEnd >= 0.0F ? p.size + (p.sizeEnd - p.size) * t : p.size;
                  VertexConsumer vc;
                  if (p.additive) {
                     if (add == null) {
                        add = addBatch.begin();
                     }

                     vc = add;
                  } else {
                     if (alpha == null) {
                        alpha = alphaBatch.begin();
                     }

                     vc = alpha;
                  }

                  Sprite s = p.sprite;
                  switch (p.mode) {
                     case FLAT:
                        WorldDraw.flat(vc, (float)rx, (float)ry, (float)rz, size, p.rot, s.u0(), s.v0(), s.u1(), s.v1(), col);
                        break;
                     case STREAK:
                        float speed = (float)Math.sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz);
                        if (speed < 1.0E-4F) {
                           WorldDraw.billboard(vc, (float)rx, (float)ry, (float)rz, size, p.rot, s.u0(), s.v0(), s.u1(), s.v1(), col);
                        } else {
                           float k = p.streakLength / speed;
                           WorldDraw.streak(
                              vc,
                              (float)(rx - p.vx * k),
                              (float)(ry - p.vy * k),
                              (float)(rz - p.vz * k),
                              (float)rx,
                              (float)ry,
                              (float)rz,
                              size,
                              s.u0(),
                              s.v0(),
                              s.u1(),
                              s.v1(),
                              Colors.fade(col, 0.15F),
                              col
                           );
                        }
                        break;
                     default:
                        WorldDraw.billboard(vc, (float)rx, (float)ry, (float)rz, size, p.rot, s.u0(), s.v0(), s.u1(), s.v1(), col);
                  }
               }
            }
         }

         if (alpha != null) {
            alphaBatch.draw();
         }

         if (add != null) {
            addBatch.draw();
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public enum Mode {
      BILLBOARD,
      FLAT,
      STREAK;
   }

   @Environment(EnvType.CLIENT)
   public static final class P {
      public double x;
      public double y;
      public double z;
      public float vx;
      public float vy;
      public float vz;
      public float size = 0.1F;
      public float sizeEnd = -1.0F;
      public float life;
      public float maxLife = 1.0F;
      public float drag = 0.98F;
      public float gravity;
      public int color = -1;
      public int colorEnd = 0;
      public Sprite sprite = Sprite.GLOW;
      public Fx.Mode mode = Fx.Mode.BILLBOARD;
      public boolean additive = true;
      public float rot;
      public float spin;
      public float fadeIn = 0.08F;
      public float fadeOut = 0.45F;
      public float streakLength = 0.12F;
      public boolean collide;
      public boolean stick;
      public float flicker;
      public float seed;

      public Fx.P at(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public Fx.P vel(double vx, double vy, double vz) {
         this.vx = (float)vx;
         this.vy = (float)vy;
         this.vz = (float)vz;
         return this;
      }

      public Fx.P size(float s) {
         this.size = s;
         return this;
      }

      public Fx.P size(float s, float end) {
         this.size = s;
         this.sizeEnd = end;
         return this;
      }

      public Fx.P life(float seconds) {
         this.maxLife = Math.max(0.05F, seconds);
         return this;
      }

      public Fx.P color(int c) {
         this.color = c;
         return this;
      }

      public Fx.P color(int c, int end) {
         this.color = c;
         this.colorEnd = end;
         return this;
      }

      public Fx.P sprite(Sprite s) {
         this.sprite = s;
         return this;
      }

      public Fx.P mode(Fx.Mode m) {
         this.mode = m;
         return this;
      }

      public Fx.P drag(float d) {
         this.drag = d;
         return this;
      }

      public Fx.P gravity(float g) {
         this.gravity = g;
         return this;
      }

      public Fx.P additive(boolean a) {
         this.additive = a;
         return this;
      }

      public Fx.P spin(float rot, float spin) {
         this.rot = rot;
         this.spin = spin;
         return this;
      }

      public Fx.P fade(float in, float out) {
         this.fadeIn = in;
         this.fadeOut = out;
         return this;
      }

      public Fx.P streak(float len) {
         this.streakLength = len;
         this.mode = Fx.Mode.STREAK;
         return this;
      }

      public Fx.P collide() {
         this.collide = true;
         return this;
      }

      public Fx.P stick() {
         this.collide = true;
         this.stick = true;
         return this;
      }

      public Fx.P flicker(float f) {
         this.flicker = f;
         return this;
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Store {
      List<Fx.P> live = new ArrayList();
      List<Fx.P> pending = new ArrayList();
   }
}
