package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillFinishes extends Shapes.Shape {
   private static final float KO_FLIGHT = 0.47F;
   private final KillVoxels.Kill kill;
   private final KillPlayerSkin skin;
   private final KillFinishes.Kind kind;
   private final KillVictim standing;
   private final KillFall arcadeFall;
   private final Vec3d feet;
   private final Vec3d front;
   private final Vec3d right;
   private final float s;
   private final float h;
   private final float shake;
   private final int accent;
   private final boolean autoSound;
   private KillRagdoll ragdoll;
   private Vec3d contact;
   private float contactTime;
   private boolean struck;

   KillFinishes(KillVoxels.Kill kill, KillPlayerSkin skin, KillFinishes.Kind kind, int accent, boolean autoSound) {
      super(kind.duration);
      this.kill = kill;
      this.skin = skin;
      this.kind = kind;
      this.accent = accent;
      this.autoSound = autoSound;
      this.s = kill.s();
      this.h = kill.body().height;
      this.shake = kill.shake();
      this.feet = kill.body().origin;
      this.front = kill.away();
      this.right = new Vec3d(this.front.z, 0.0, -this.front.x);
      this.standing = new KillVictim(kill.body(), skin);
      this.arcadeFall = kind == KillFinishes.Kind.KO ? new KillFall(kill, skin, 1.02F, 0.47F, 0.58F) : null;
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      this.drawScene(c, this.skin == null ? null : this.skin.vertices(c), age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer player, float age) {
      if (!(age >= this.kind.duration)) {
         float t = age - this.kind.strike;
         float opacity = 1.0F - smooth(age, this.kind.duration - 0.65F, this.kind.duration);
         if (!this.struck && t >= 0.0F) {
            this.struck = true;
            this.strike();
         }

         if (this.kind == KillFinishes.Kind.KO) {
            this.arcadeFall.draw(c, player, t, smooth(age, 0.03F, this.kind.strike), opacity);
            this.knockout(c, t);
            KillKnockout.title(c, this.feet.add(0.0, this.h + 0.26 * this.s, 0.0), this.front.multiply(-1.0), t, this.s, this.accent);
            if (this.contact == null && t >= 0.47F) {
               this.contact = this.arcadeFall.landing();
               this.dust(this.contact);
            }
         } else if (t < 0.0F) {
            this.standing.draw(c, player, this.feet, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, Double.NEGATIVE_INFINITY, 1.0F, -1);
         } else {
            this.ragdoll.advance(t);
            Vec3d floor = this.ragdoll.takeLanding();
            if (floor != null) {
               this.contact = floor;
               this.contactTime = age;
               if (this.kind == KillFinishes.Kind.RAGDOLL) {
                  this.dust(floor);
                  CameraFx.shake(0.38F * this.shake);
                  if (this.autoSound) {
                     Sounds.play(Sounds.vanilla("entity.generic.big_fall"), 0.82F, this.kill.volume());
                  }
               }
            }

            this.ragdoll.draw(c, player, opacity, -1);
            if (this.kind == KillFinishes.Kind.CRIMSON && this.contact != null) {
               KillBlood.pool(c, this.contact, this.front, age - this.contactTime, this.s * 0.84F, opacity * 0.75F);
            }
         }
      }
   }

   private void strike() {
      if (this.kind == KillFinishes.Kind.KO) {
         CameraFx.shake(0.86F * this.shake);
      } else {
         float force = 0.76F + this.s * 0.32F;
         this.ragdoll = new KillRagdoll(this.kill, this.skin, this.kind == KillFinishes.Kind.CRIMSON, force);
         if (this.kind == KillFinishes.Kind.CRIMSON) {
            CameraFx.shake(0.62F * this.shake);
            KillBlood.cut(this.feet.add(0.0, this.h * 0.58, 0.0), this.front.multiply(-1.0), -0.54F, this.s, true);
            Shapes.add(
               new Shapes.Slash(
                  this.feet.add(0.0, this.h * 0.42, 0.0),
                  this.right.multiply(-1.0).add(0.0, 0.58, 0.0).normalize(),
                  this.front.crossProduct(this.right.multiply(-1.0).add(0.0, 0.58, 0.0)).normalize(),
                  0.89F * this.s,
                  2.71F,
                  0.044F * this.s,
                  0.23F,
                  -1275116958,
                  -150857
               )
            );
         } else {
            CameraFx.shake(0.26F * this.shake);
         }
      }
   }

   private void dust(Vec3d at) {
      for (int i = 0; i < 12; i++) {
         double a = i * (Math.PI * 2) / 12.0;
         Vec3d p = at.add(Math.cos(a) * 0.22 * this.s, 0.03, Math.sin(a) * 0.22 * this.s);
         double speed = (0.4 + i % 4 * 0.35) * this.s;
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(Math.cos(a) * speed, 0.14 + i % 3 * 0.1, Math.sin(a) * speed)
            .drag(0.92F)
            .sprite(Sprite.PUFF)
            .additive(false)
            .size(0.16F * this.s, 0.34F * this.s)
            .life(0.56F)
            .color(Colors.fade(Colors.lerp(this.accent, -6317672, 0.72F), 0.52F))
            .fade(0.05F, 0.59F);
      }
   }

   private void knockout(Shapes.Ctx c, float t) {
      float pop = (1.0F - smooth(t, 0.04F, 0.34F)) * (t >= 0.0F ? 1.0F : 0.0F);
      if (pop > 0.0F) {
         Vec3d at = this.feet.add(0.0, this.h * 0.78, 0.0);
         c.sprite(
            Sprite.PIXEL_STAR, at.x, at.y, at.z, (0.69F + 0.53F * (1.0F - pop)) * this.s, -0.18F, Colors.fade(this.accent, pop)
         );

         for (int i = 0; i < 8; i++) {
            double a = i * (Math.PI * 2) / 8.0 - 0.21;
            Vec3d p = at.add(this.right.multiply(Math.cos(a) * (0.38 + 0.54 * (1.0F - pop)) * this.s))
               .add(0.0, Math.sin(a) * (0.34 + 0.56 * (1.0F - pop)) * this.s, 0.0);
            c.sprite(
               i % 2 == 0 ? Sprite.PIXEL_PLUS : Sprite.PIXEL_STAR,
               p.x,
               p.y,
               p.z,
               0.19F * this.s * pop,
               (float)a,
               Colors.fade(Colors.mixWhite(this.accent, 0.37F), pop)
            );
         }
      }

      float stars = smooth(t, 0.47F, 0.72F) * (1.0F - smooth(t, 1.88F, 2.6F));
      if (!(stars <= 0.02F)) {
         Vec3d head = this.arcadeFall.landing().add(this.front.multiply(this.h * 0.32)).add(0.0, 0.62F * this.s + 0.11F * this.h, 0.0);

         for (int i = 0; i < 5; i++) {
            double a = i * (Math.PI * 2) / 5.0 + t * 4.4;
            Vec3d p = head.add(Math.cos(a) * 0.42 * this.s, Math.sin(a * 2.0) * 0.09 * this.s, Math.sin(a) * 0.42 * this.s);
            c.sprite(
               Sprite.PIXEL_STAR,
               p.x,
               p.y,
               p.z,
               (0.2F + 0.05F * (i % 2)) * this.s,
               (float)a,
               Colors.fade(i % 2 == 0 ? this.accent : Colors.mixWhite(this.accent, 0.46F), stars)
            );
         }
      }
   }

   private static float smooth(float t, float from, float to) {
      return Easing.smooth(Easing.clamp01((t - from) / (to - from)));
   }

   @Environment(EnvType.CLIENT)
   enum Kind {
      RAGDOLL(0.075F, 4.05F, -3154191),
      KO(0.19F, 3.16F, -12983),
      CRIMSON(0.23F, 4.05F, -2153400);

      final float strike;
      final float duration;
      final int accent;

      Kind(float strike, float duration, int accent) {
         this.strike = strike;
         this.duration = duration;
         this.accent = accent;
      }
   }
}
