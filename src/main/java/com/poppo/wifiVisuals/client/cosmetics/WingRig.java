package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public final class WingRig {
   private static final double NEAR = 12.0;
   private final Scene.Local<Map<Integer, WingRig.State>> states = Scene.local(HashMap::new);
   private final WingPose pose = new WingPose();
   private final double[] at = new double[3];

   public void begin() {
      for (WingRig.State s : this.states.get().values()) {
         s.seen = false;
      }
   }

   public void end() {
      for (Costume wing : OldWardrobe.WINGS) {
         if (wing != null) {
            wing.flush();
         }
      }

      this.states.get().values().removeIf(s -> !s.seen);
   }

   public void clear() {
      this.states.get().clear();
   }

   public void draw(PlayerEntity p, WingRig.Params o, float tickDelta, float dt, double now, Vec3d cam, VertexConsumer solid, VertexConsumer sprites) {
      if (!Emotes.doing(p)) {
         if (!p.isInvisible() && !p.isSpectator() && p.isAlive()) {
            WingRig.State st = (WingRig.State)this.states.get().computeIfAbsent(p.getId(), kx -> new WingRig.State());
            st.seen = true;
            Vec3d feet = p.getLerpedPos(tickDelta);
            if (st.lastTime >= 0.0 && now > st.lastTime) {
               double t = now - st.lastTime;
               float vy = (float)((feet.y - st.lastY) / t);
               float sp = (float)(Math.hypot(feet.x - st.lastX, feet.z - st.lastZ) / t);
               if (Math.abs(vy) < 40.0F && sp < 40.0F) {
                  float k = 1.0F - (float)Math.exp(-t * 10.0);
                  st.vy = st.vy + (vy - st.vy) * k;
                  st.speed = st.speed + (sp - st.speed) * k;
               }
            }

            st.lastX = feet.x;
            st.lastY = feet.y;
            st.lastZ = feet.z;
            st.lastTime = now;
            boolean gliding = Mc.isGliding(p);
            boolean swimming = p.getPose() == EntityPose.field_18079;
            boolean sneaking = p.isInSneakingPose();
            boolean ground = p.isOnGround();
            float ampT;
            float freqT;
            float openT;
            if (!o.react) {
               openT = 0.55F;
               ampT = 0.2F;
               freqT = 0.4F;
            } else if (gliding) {
               openT = 1.0F;
               ampT = 0.3F;
               freqT = 0.5F;
            } else if (swimming) {
               openT = 0.45F;
               ampT = 0.35F;
               freqT = 0.7F;
            } else if (!ground && !p.getAbilities().flying && st.vy < -6.0F) {
               openT = 1.0F;
               ampT = 0.2F;
               freqT = 0.5F;
            } else if (!ground) {
               openT = 1.0F;
               ampT = 1.0F;
               freqT = 1.45F;
            } else if (sneaking) {
               openT = 0.02F;
               ampT = 0.04F;
               freqT = 0.3F;
            } else if (st.speed > 4.5F) {
               openT = 0.22F;
               ampT = 0.1F;
               freqT = 0.9F;
            } else if (st.speed > 0.6F) {
               openT = 0.35F;
               ampT = 0.14F;
               freqT = 0.6F;
            } else {
               openT = 0.55F;
               ampT = 0.16F;
               freqT = 0.33F;
            }

            float k = 1.0F - (float)Math.exp(-dt * 4.5F);
            st.open = st.open + (openT - st.open) * k;
            st.amp = st.amp + (ampT * o.flapStrength - st.amp) * k;
            st.freq = st.freq + (freqT - st.freq) * k;
            st.phase = (float)((st.phase + dt * st.freq * o.flapSpeed * Math.PI * 2.0) % (Math.PI * 2));
            float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(p), p.bodyYaw));
            Vec3d fwd = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
            Vec3d up = new Vec3d(0.0, 1.0, 0.0);
            Vec3d right = new Vec3d(-Math.cos(yaw), 0.0, -Math.sin(yaw));
            double tilt;
            double pivotY;
            if (gliding || swimming) {
               tilt = Math.toRadians(90.0F + p.getPitch(tickDelta));
               pivotY = 0.3;
            } else if (sneaking) {
               tilt = 0.5;
               pivotY = 0.6;
            } else {
               tilt = 0.0;
               pivotY = 0.75;
            }

            double scale = p.getScale();
            Vec3d upT = up.multiply(Math.cos(tilt)).add(fwd.multiply(Math.sin(tilt)));
            Vec3d fwdT = fwd.multiply(Math.cos(tilt)).subtract(up.multiply(Math.sin(tilt)));
            Vec3d back = fwdT.multiply(-1.0);
            Vec3d anchor = feet.add(0.0, pivotY * scale, 0.0)
               .add(upT.multiply(0.58 * scale))
               .subtract(fwdT.multiply(0.17 * scale));
            int body = o.body | 0xFF000000;
            int accent = o.accent | 0xFF000000;
            float alpha = o.alpha;
            float glow = o.glow;
            double toCamera = anchor.distanceTo(cam);
            if (toCamera < 1.2) {
               float fade = (float)Math.max(0.0, (toCamera - 0.35) / 0.85);
               if (fade <= 0.01F) {
                  return;
               }

               alpha *= fade;
               glow *= fade;
            }

            if (o.style >= 6 && o.style < OldWardrobe.WING_COUNT) {
               Costume wing = OldWardrobe.WINGS[o.style - 6];
               if (wing != null) {
                  Vec3d pivot = feet.add(0.0, pivotY * scale, 0.0)
                     .add(upT.multiply(0.375 * scale))
                     .add(back.multiply(0.135 * scale));
                  float beat = (float)(0.32 * (0.55 - st.open) + Math.sin(st.phase) * (0.06 + 0.28 * st.amp));
                  float light = Math.max(0.55F, MeshDraw.light(pivot));
                  double size = o.size * scale * 0.9375;
                  wing.wings(
                     pivot.subtract(cam),
                     right.negate(),
                     upT,
                     fwdT,
                     size,
                     beat,
                     Colors.fade(Colors.brightness(body, light), alpha),
                     Colors.fade(Colors.brightness(accent, light), alpha),
                     Colors.fade(Colors.brightness(-1, Math.min(1.0F, light + glow * 0.3F)), alpha)
                  );
                  if (o.particles && glow > 0.0F) {
                     for (int side = -1; side <= 1; side += 2) {
                        for (int i = 0; i < 3; i++) {
                           double u = (now * 0.62 + i * 0.33 + side * 0.14) % 1.0;
                           Vec3d mote = pivot.add(right.multiply(size * side * (0.64 + 0.28 * i)))
                              .add(upT.multiply(size * (0.24 - 0.81 * u)))
                              .add(back.multiply(0.35 * size));
                           sprite(
                              sprites,
                              Sprite.STAR,
                              mote,
                              cam,
                              (float)(0.036 * size),
                              Colors.fade(accent, alpha * (float)Math.sin(Math.PI * u) * 0.44F * Math.min(1.0F, glow))
                           );
                        }
                     }
                  }
               }
            } else {
               int style = Math.floorMod(o.style, 6);
               int[] palette = WingDesigns.PALETTES[style];
               int dark = Colors.lerp(palette[0], Colors.brightness(body, 0.36F), 0.31F);
               double sz = o.size * 0.72 * scale;
               Mesh mesh = WingDesigns.mesh(style, toCamera > 12.0);
               float bright = MeshDraw.light(anchor);
               double spread = 0.72 + 0.29 * st.open;
               double beat = Math.sin(st.phase) * (0.08 + 0.34 * st.amp);
               this.pose.set(spread, beat);

               for (int side = -1; side <= 1; side += 2) {
                  Vec3d shoulder = anchor.add(right.multiply(0.11 * side * scale));
                  Vec3d out = right.multiply(side);
                  MeshDraw.draw(solid, mesh, this.pose, shoulder.subtract(cam), out, upT, back, sz, dark, body, accent, accent, glow, bright, alpha);

                  for (int i = 0; i < 3; i++) {
                     double[] planet = WingDesigns.planet(style, i, now);
                     if (planet == null) {
                        break;
                     }

                     Vec3d centre = this.place(shoulder, out, upT, back, sz, planet[0], planet[1], planet[2]);
                     MeshDraw.draw(
                        solid,
                        WingDesigns.planetMesh(),
                        null,
                        centre.subtract(cam),
                        out,
                        upT,
                        back,
                        planet[3] * sz,
                        dark,
                        body,
                        accent,
                        accent,
                        glow,
                        bright,
                        alpha
                     );
                     sprite(sprites, Sprite.GLOW, centre, cam, (float)(planet[3] * sz * 3.2), Colors.fade(accent, alpha * Math.min(1.0F, glow) * 0.32F));
                  }

                  if (o.particles && glow > 0.0F) {
                     for (int i = 0; i < 4; i++) {
                        double progress = (now * 0.72 + i * 0.24 + side * 0.13) % 1.0;
                        double x = 0.9 + 0.29 * i + 0.11 * Math.sin(now + i * 3);
                        Vec3d mote = this.place(shoulder, out, upT, back, sz, x, -0.13 - progress * 0.74 + i * 0.12, 0.5 + progress * 0.3);
                        sprite(
                           sprites,
                           Sprite.STAR,
                           mote,
                           cam,
                           (float)((0.035 + 0.019 * Math.sin(progress * Math.PI)) * sz),
                           Colors.fade(accent, alpha * (float)Math.sin(progress * Math.PI) * 0.46F * Math.min(1.0F, glow))
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private Vec3d place(Vec3d shoulder, Vec3d out, Vec3d up, Vec3d back, double sz, double x, double y, double z) {
      this.pose.point(x, y, z, this.at);
      return shoulder.add(out.multiply(this.at[0] * sz)).add(up.multiply(this.at[1] * sz)).add(back.multiply(this.at[2] * sz));
   }

   private static void sprite(VertexConsumer vc, Sprite s, Vec3d p, Vec3d cam, float size, int color) {
      if (color >>> 24 >= 2) {
         WorldDraw.billboard(
            vc,
            (float)(p.x - cam.x),
            (float)(p.y - cam.y),
            (float)(p.z - cam.z),
            size,
            0.0F,
            s.u0(),
            s.v0(),
            s.u1(),
            s.v1(),
            color
         );
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Params {
      public int style;
      public int body = -1;
      public int accent = -1;
      public float size = 1.0F;
      public float alpha = 1.0F;
      public float glow = 1.0F;
      public float flapSpeed = 1.0F;
      public float flapStrength = 1.0F;
      public boolean react = true;
      public boolean particles = true;
   }

   @Environment(EnvType.CLIENT)
   private static final class State {
      float open;
      float amp;
      float freq = 0.35F;
      float phase;
      double lastX;
      double lastY;
      double lastZ;
      double lastTime = -1.0;
      float vy;
      float speed;
      boolean seen;
   }
}
