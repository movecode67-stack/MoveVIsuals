package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.LightType;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos.Mutable;

@Environment(EnvType.CLIENT)
public final class Debris {
   private static final int MAX = 1400;
   private static List<Debris.Piece> LIVE = new ArrayList(512);
   private static List<Debris.Piece> PENDING = new ArrayList();
   private static final Random RANDOM = new Random();
   private static final Mutable MUT = new Mutable();
   private static WorldDraw.Batch solid;
   private static WorldDraw.Batch sprites;
   private static WorldDraw.Batch glows;

   private Debris() {
   }

   static void swap(Debris.Store s) {
      List<Debris.Piece> a = LIVE;
      List<Debris.Piece> b = PENDING;
      LIVE = s.live;
      PENDING = s.pending;
      s.live = a;
      s.pending = b;
   }

   public static Debris.Piece spawn(Debris.Kind kind) {
      Debris.Piece p = new Debris.Piece();
      p.kind = kind;
      p.seed = RANDOM.nextFloat() * 100.0F;
      p.yaw = RANDOM.nextFloat() * 6.283F;
      p.tilt = RANDOM.nextFloat() * 6.283F;
      p.yawSpin = (RANDOM.nextFloat() - 0.5F) * 10.0F;
      p.tiltSpin = (RANDOM.nextFloat() - 0.5F) * 26.0F;
      if (LIVE.size() + PENDING.size() < 1400) {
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

   private static double solidTop(ClientWorld world, double x, double y, double z) {
      if (Scene.preview()) {
         return Scene.floorTop(y);
      }

      MUT.set(Math.floor(x), Math.floor(y), Math.floor(z));
      BlockState state = world.getBlockState(MUT);
      if (state.isAir()) {
         return Double.NaN;
      }

      VoxelShape shape = state.getCollisionShape(world, MUT);
      if (shape.isEmpty()) {
         return Double.NaN;
      }

      Box b = shape.getBoundingBox();
      double lx = x - MUT.getX();
      double ly = y - MUT.getY();
      double lz = z - MUT.getZ();
      return !(lx < b.minX) && !(lx > b.maxX) && !(ly < b.minY) && !(ly > b.maxY) && !(lz < b.minZ) && !(lz > b.maxZ)
         ? MUT.getY() + b.maxY
         : Double.NaN;
   }

   private static boolean solid(ClientWorld world, double x, double y, double z) {
      return !Double.isNaN(solidTop(world, x, y, z));
   }

   private static void step(ClientWorld world, Debris.Piece p, float dt) {
      float r = p.kind != Debris.Kind.CUBE && p.kind != Debris.Kind.ORB ? p.size * 0.35F : p.size;
      if (p.grounded) {
         if (!solid(world, p.x, p.y - r - 0.03, p.z)) {
            p.grounded = false;
         } else {
            float f = (float)Math.exp(-p.friction * dt);
            p.vx *= f;
            p.vz *= f;
            p.vy = 0.0F;
         }
      }

      if (!p.grounded) {
         p.vy = p.vy - p.gravity * dt;
         float d = (float)Math.exp(-p.airDrag * dt);
         p.vx *= d;
         p.vz *= d;
         if (p.flutter > 0.0F) {
            p.vy = Math.max(p.vy, -1.1F - p.flutter * 0.4F);
            p.vx = p.vx + (float)Math.sin(p.seed + p.life * 5.0) * p.flutter * dt * 3.0F;
            p.vz = p.vz + (float)Math.cos(p.seed * 1.7 + p.life * 4.3) * p.flutter * dt * 3.0F;
         }
      }

      double nx = p.x + p.vx * dt;
      if (p.vx != 0.0F && solid(world, nx + Math.signum(p.vx) * r, p.y, p.z)) {
         p.vx = -p.vx * p.bounce * 0.7F;
         p.yawSpin = -p.yawSpin * 0.6F;
      } else {
         p.x = nx;
      }

      double nz = p.z + p.vz * dt;
      if (p.vz != 0.0F && solid(world, p.x, p.y, nz + Math.signum(p.vz) * r)) {
         p.vz = -p.vz * p.bounce * 0.7F;
         p.yawSpin = -p.yawSpin * 0.6F;
      } else {
         p.z = nz;
      }

      if (!p.grounded) {
         double ny = p.y + p.vy * dt;
         if (p.vy < 0.0F) {
            double top = solidTop(world, p.x, ny - r, p.z);
            if (!Double.isNaN(top)) {
               ny = top + r + 0.002;
               float impact = -p.vy;
               if (impact * p.bounce < 1.3F) {
                  p.vy = 0.0F;
                  p.grounded = true;
               } else {
                  p.vy = impact * p.bounce;
                  p.tiltSpin *= 0.6F;
               }

               p.vx *= 0.72F;
               p.vz *= 0.72F;
            }
         } else if (p.vy > 0.0F && solid(world, p.x, ny + r, p.z)) {
            ny = p.y;
            p.vy = -p.vy * 0.3F;
         }

         p.y = ny;
      }

      if (p.grounded) {
         float speed = (float)Math.sqrt(p.vx * p.vx + p.vz * p.vz);
         float flat = p.kind == Debris.Kind.CUBE ? (float) (Math.PI / 2) : (float) Math.PI;
         float target = Math.round(p.tilt / flat) * flat;
         p.tilt = p.tilt + (target - p.tilt) * (1.0F - (float)Math.exp(-14.0F * dt));
         p.yaw = p.yaw + p.yawSpin * dt * Math.min(1.0F, speed * 0.6F);
      } else {
         p.yaw = p.yaw + p.yawSpin * dt;
         p.tilt = p.tilt + p.tiltSpin * dt;
      }
   }

   public static void render() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!PENDING.isEmpty()) {
         LIVE.addAll(PENDING);
         PENDING.clear();
      }

      if (!LIVE.isEmpty() && mc.world != null) {
         boolean preview = Scene.preview();
         float frame = Scene.paused() ? 0.0F : Math.min(Frame.delta(), 0.1F);
         int steps = frame > 0.034F ? 3 : (frame > 0.017F ? 2 : 1);
         float dt = frame / steps;
         ClientWorld world = mc.world;

         for (int i = LIVE.size() - 1; i >= 0; i--) {
            Debris.Piece p = (Debris.Piece)LIVE.get(i);
            p.life += frame;
            if (!(p.life >= p.maxLife) && !(p.y < (preview ? Scene.current().floorY : world.getBottomY()) - 8.0)) {
               if (frame > 0.0F) {
                  for (int s = 0; s < steps; s++) {
                     step(world, p, dt);
                  }

                  if (preview) {
                     p.light = 1.0F;
                  } else if (!p.glow && ((int)(p.life * 5.0F) != (int)((p.life - frame) * 5.0F) || p.life == frame)) {
                     MUT.set(Math.floor(p.x), Math.floor(p.y + 0.2), Math.floor(p.z));
                     int block = world.getLightLevel(LightType.field_9282, MUT);
                     int sky = world.getLightLevel(LightType.field_9284, MUT);
                     float skyLight = sky * (1.0F - 0.72F * SkyState.night());
                     float target = 0.3F + 0.7F * Math.max(block, skyLight) / 15.0F;
                     p.light = p.life == frame ? target : p.light + (target - p.light) * 0.5F;
                  }

                  if (p.trail && !p.grounded) {
                     p.trailTimer -= frame;
                     if (p.trailTimer <= 0.0F) {
                        p.trailTimer = 0.022F;
                        Fx.spawn()
                           .at(p.x, p.y, p.z)
                           .sprite(Sprite.GLOW)
                           .size(p.size * 1.6F, 0.0F)
                           .life(0.28F)
                           .color(Colors.fade(p.color, 0.55F))
                           .fade(0.0F, 1.0F)
                           .drag(1.0F);
                     }
                  }
               }
            } else {
               int last = LIVE.size() - 1;
               LIVE.set(i, (Debris.Piece)LIVE.get(last));
               LIVE.remove(last);
            }
         }

         if (!LIVE.isEmpty()) {
            WorldDraw.beginFrame();
            if (solid == null) {
               solid = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 65536);
               sprites = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 16384);
               glows = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 16384);
            }

            Vec3d cam = WorldDraw.camera();
            VertexConsumer vs = null;
            VertexConsumer vt = null;
            VertexConsumer vg = null;

            for (Debris.Piece p : LIVE) {
               float rx = (float)(p.x - cam.x);
               float ry = (float)(p.y - cam.y);
               float rz = (float)(p.z - cam.z);
               if (!(rx * rx + ry * ry + rz * rz > 9216.0F)) {
                  float left = p.maxLife - p.life;
                  float scale = Math.min(1.0F, p.life / 0.06F) * Math.min(1.0F, left / 0.5F);
                  float s = p.size * scale;
                  if (!(s <= 5.0E-4F)) {
                     float light = p.glow ? 1.0F : p.light;
                     float cy = (float)Math.cos(p.yaw);
                     float sy = (float)Math.sin(p.yaw);
                     float ct = (float)Math.cos(p.tilt);
                     float st = (float)Math.sin(p.tilt);
                     float hx = cy;
                     float hy = 0.0F;
                     float hz = sy;
                     float nx = -sy * st;
                     float ny = ct;
                     float nz = cy * st;
                     float bx = hy * nz - hz * ny;
                     float by = hz * nx - hx * nz;
                     float bz = hx * ny - hy * nx;
                     switch (p.kind) {
                        case CUBE:
                        case PLATE:
                           if (vs == null) {
                              vs = solid.begin();
                           }

                           float sn = p.kind == Debris.Kind.PLATE ? s * p.thickness : s;
                           float sb = s * p.aspect;
                           box(vs, rx, ry, rz, hx * s, hy * s, hz * s, nx * sn, ny * sn, nz * sn, bx * sb, by * sb, bz * sb, p.color, light, p.glow);
                           if (p.glow) {
                              if (vg == null) {
                                 vg = glows.begin();
                              }

                              WorldDraw.billboard(
                                 vg,
                                 rx,
                                 ry,
                                 rz,
                                 s * 3.2F,
                                 0.0F,
                                 Sprite.GLOW.u0(),
                                 Sprite.GLOW.v0(),
                                 Sprite.GLOW.u1(),
                                 Sprite.GLOW.v1(),
                                 Colors.fade(p.color, 0.3F)
                              );
                           }
                           break;
                        case DISC:
                           if (vt == null) {
                              vt = sprites.begin();
                           }

                           float facing = Math.abs(nx * rx + ny * ry + nz * rz) / (float)Math.sqrt(rx * rx + ry * ry + rz * rz + 1.0E-6F);
                           float shade = light * (0.62F + 0.38F * Math.abs(ny));
                           int c = Colors.brightness(p.color, shade);
                           c = Colors.mixWhite(c, (float)Math.pow(facing, 6.0) * 0.45F);
                           Sprite sp = p.sprite;
                           float lift = p.grounded ? 0.004F : 0.0F;
                           vt.vertex(rx - hx * s - bx * s, ry - hy * s - by * s + lift, rz - hz * s - bz * s)
                              .texture(sp.u0(), sp.v1())
                              .color(c);
                           vt.vertex(rx - hx * s + bx * s, ry - hy * s + by * s + lift, rz - hz * s + bz * s)
                              .texture(sp.u0(), sp.v0())
                              .color(c);
                           vt.vertex(rx + hx * s + bx * s, ry + hy * s + by * s + lift, rz + hz * s + bz * s)
                              .texture(sp.u1(), sp.v0())
                              .color(c);
                           vt.vertex(rx + hx * s - bx * s, ry + hy * s - by * s + lift, rz + hz * s - bz * s)
                              .texture(sp.u1(), sp.v1())
                              .color(c);
                           if (p.glow) {
                              if (vg == null) {
                                 vg = glows.begin();
                              }

                              WorldDraw.billboard(
                                 vg,
                                 rx,
                                 ry,
                                 rz,
                                 s * 2.4F,
                                 0.0F,
                                 Sprite.GLOW.u0(),
                                 Sprite.GLOW.v0(),
                                 Sprite.GLOW.u1(),
                                 Sprite.GLOW.v1(),
                                 Colors.fade(p.color, 0.28F)
                              );
                           }
                           break;
                        case ORB:
                           if (vg == null) {
                              vg = glows.begin();
                           }

                           float pulse = 0.85F + 0.15F * (float)Math.sin(p.seed + p.life * 9.0F);
                           WorldDraw.billboard(
                              vg,
                              rx,
                              ry,
                              rz,
                              s * 3.4F * pulse,
                              0.0F,
                              Sprite.GLOW.u0(),
                              Sprite.GLOW.v0(),
                              Sprite.GLOW.u1(),
                              Sprite.GLOW.v1(),
                              Colors.fade(p.color, 0.55F)
                           );
                           WorldDraw.billboard(
                              vg,
                              rx,
                              ry,
                              rz,
                              s * 1.15F,
                              0.0F,
                              Sprite.CORE.u0(),
                              Sprite.CORE.v0(),
                              Sprite.CORE.u1(),
                              Sprite.CORE.v1(),
                              Colors.mixWhite(p.color, 0.6F)
                           );
                     }
                  }
               }
            }

            if (vs != null) {
               solid.draw();
            }

            if (vt != null) {
               sprites.draw();
            }

            if (vg != null) {
               glows.draw();
            }
         }
      }
   }

   private static void box(
      VertexConsumer vc,
      float cx,
      float cy,
      float cz,
      float ax,
      float ay,
      float az,
      float bx,
      float by,
      float bz,
      float dx,
      float dy,
      float dz,
      int color,
      float light,
      boolean glow
   ) {
      face(vc, cx, cy, cz, ax, ay, az, bx, by, bz, dx, dy, dz, color, light, glow);
      face(vc, cx, cy, cz, -ax, -ay, -az, dx, dy, dz, bx, by, bz, color, light, glow);
      face(vc, cx, cy, cz, bx, by, bz, dx, dy, dz, ax, ay, az, color, light, glow);
      face(vc, cx, cy, cz, -bx, -by, -bz, ax, ay, az, dx, dy, dz, color, light, glow);
      face(vc, cx, cy, cz, dx, dy, dz, ax, ay, az, bx, by, bz, color, light, glow);
      face(vc, cx, cy, cz, -dx, -dy, -dz, bx, by, bz, ax, ay, az, color, light, glow);
   }

   private static void face(
      VertexConsumer vc,
      float cx,
      float cy,
      float cz,
      float nx,
      float ny,
      float nz,
      float ux,
      float uy,
      float uz,
      float vx,
      float vy,
      float vz,
      int color,
      float light,
      boolean glow
   ) {
      float fx = cx + nx;
      float fy = cy + ny;
      float fz = cz + nz;
      if (!(fx * nx + fy * ny + fz * nz >= 0.0F)) {
         float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz) + 1.0E-6F;
         float up = ny / len;
         float side = Math.abs(nx / len) * 0.82F + Math.abs(nz / len) * 0.66F;
         float shade = up > 0.0F ? side * (1.0F - up) + up : side * (1.0F + up) - up * 0.5F;
         shade = glow ? 0.75F + 0.25F * shade : (0.35F + 0.65F * shade) * light;
         int c = Colors.brightness(color, shade);
         vc.vertex(fx - ux - vx, fy - uy - vy, fz - uz - vz).color(c);
         vc.vertex(fx - ux + vx, fy - uy + vy, fz - uz + vz).color(c);
         vc.vertex(fx + ux + vx, fy + uy + vy, fz + uz + vz).color(c);
         vc.vertex(fx + ux - vx, fy + uy - vy, fz + uz - vz).color(c);
      }
   }

   @Environment(EnvType.CLIENT)
   public enum Kind {
      CUBE,
      PLATE,
      DISC,
      ORB;
   }

   @Environment(EnvType.CLIENT)
   public static final class Piece {
      Debris.Kind kind = Debris.Kind.CUBE;
      double x;
      double y;
      double z;
      float vx;
      float vy;
      float vz;
      float size = 0.05F;
      float thickness = 0.2F;
      float aspect = 1.0F;
      float yaw;
      float tilt;
      float yawSpin;
      float tiltSpin;
      float gravity = 22.0F;
      float bounce = 0.42F;
      float friction = 7.0F;
      float airDrag = 0.4F;
      float flutter;
      float life;
      float maxLife = 4.0F;
      int color = -1;
      Sprite sprite = Sprite.DISC;
      boolean glow;
      boolean trail;
      boolean grounded;
      float light = 1.0F;
      float seed;
      float trailTimer;

      public Debris.Piece at(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public Debris.Piece vel(double vx, double vy, double vz) {
         this.vx = (float)vx;
         this.vy = (float)vy;
         this.vz = (float)vz;
         return this;
      }

      public Debris.Piece size(float s) {
         this.size = s;
         return this;
      }

      public Debris.Piece thickness(float t) {
         this.thickness = t;
         return this;
      }

      public Debris.Piece aspect(float a) {
         this.aspect = a;
         return this;
      }

      public Debris.Piece color(int c) {
         this.color = c;
         return this;
      }

      public Debris.Piece life(float seconds) {
         this.maxLife = Math.max(0.3F, seconds);
         return this;
      }

      public Debris.Piece gravity(float g) {
         this.gravity = g;
         return this;
      }

      public Debris.Piece bounce(float b) {
         this.bounce = b;
         return this;
      }

      public Debris.Piece friction(float f) {
         this.friction = f;
         return this;
      }

      public Debris.Piece airDrag(float d) {
         this.airDrag = d;
         return this;
      }

      public Debris.Piece flutter(float f) {
         this.flutter = f;
         return this;
      }

      public Debris.Piece sprite(Sprite s) {
         this.sprite = s;
         return this;
      }

      public Debris.Piece glow() {
         this.glow = true;
         return this;
      }

      public Debris.Piece trail() {
         this.trail = true;
         return this;
      }

      public Debris.Piece spin(float yawSpin, float tiltSpin) {
         this.yawSpin = yawSpin;
         this.tiltSpin = tiltSpin;
         return this;
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Store {
      List<Debris.Piece> live = new ArrayList();
      List<Debris.Piece> pending = new ArrayList();
   }
}
