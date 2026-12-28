package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Optional;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.EntityHitResult;

@Environment(EnvType.CLIENT)
public class HitEffects extends Module {
   public final ModeSetting mode = this.add(
      new ModeSetting(
         "mode",
         "cubes",
         "cubes",
         "neon_cubes",
         "sparks",
         "shards",
         "crystals",
         "coins",
         "orbs",
         "embers",
         "droplets",
         "ice",
         "confetti",
         "petals",
         "hearts",
         "stars",
         "impact",
         "slash",
         "lightning",
         "shockwave",
         "giant_ring",
         "sonic",
         "saturn",
         "nova",
         "magic_circle",
         "vortex",
         "galaxy",
         "claws",
         "cross_slash",
         "black_flash",
         "comic",
         "fireworks",
         "glitch_hit",
         "bloom",
         "splash",
         "cube_ring",
         "blade_ring",
         "quake",
         "broken_glass",
         "block_wave",
         "glass_wave",
         "electric_ring",
         "big_coins",
         "star_cloud",
         "random"
      )
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting amount = this.add(new NumberSetting("amount", 1.0, 0.3, 3.0, 0.05));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.0, 0.05));
   public final NumberSetting lifetime = this.add(new NumberSetting("lifetime", 4.0, 1.0, 12.0, 0.5).unit("s"));
   public final NumberSetting force = this.add(new NumberSetting("force", 1.0, 0.4, 2.0, 0.05));
   public final BoolSetting flash = this.add(new BoolSetting("flash", true));
   public final BoolSetting critBoost = this.add(new BoolSetting("crit_boost", true));
   public final BoolSetting onlyLiving = this.add(new BoolSetting("only_living", false));
   private static final String[] RANDOM_MODES = new String[]{
      "cubes",
      "neon_cubes",
      "sparks",
      "shards",
      "crystals",
      "coins",
      "orbs",
      "embers",
      "droplets",
      "ice",
      "confetti",
      "petals",
      "hearts",
      "stars",
      "impact",
      "slash",
      "lightning",
      "shockwave",
      "giant_ring",
      "sonic",
      "saturn",
      "nova",
      "magic_circle",
      "vortex",
      "galaxy",
      "claws",
      "cross_slash",
      "black_flash",
      "comic",
      "fireworks",
      "glitch_hit",
      "bloom",
      "splash",
      "cube_ring",
      "blade_ring",
      "quake",
      "broken_glass",
      "block_wave",
      "glass_wave",
      "electric_ring",
      "big_coins",
      "star_cloud"
   };
   private final Random random = new Random();

   public HitEffects() {
      super("hit_effects", Category.ENTITY, "burst");
   }

   @Override
   public String suffix() {
      return this.mode.modeName(this.mode.get());
   }

   private int col(float t) {
      return this.color.followsTheme() ? Theme.accent(t) : this.color.color();
   }

   private int shade(float t) {
      return Colors.withAlpha(Colors.brightness(this.col(t), 0.72F + this.random.nextFloat() * 0.28F), 255);
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   @Override
   public void onAttack(Entity target) {
      PlayerEntity me = Stage.self();
      if (me != null) {
         if (!this.onlyLiving.on() || target instanceof LivingEntity) {
            float td = Mc.tickDelta();
            Vec3d eye = me.getCameraPosVec(td);
            Vec3d look = me.getRotationVec(td);
            Box box = target.getBoundingBox().expand(target.getTargetingMargin());
            Vec3d hit = this.hitPoint(target, box, eye, look);
            Vec3d n = faceNormal(box, hit, look);
            Vec3d p = hit.add(n.multiply(0.03));
            boolean crit = this.critBoost.on() && Combat.lastWasCrit();
            float mul = this.amount.f() * (crit ? 1.7F : 1.0F);
            float sz = this.size.f() * (crit ? 1.2F : 1.0F);
            String m = this.mode.is("random") ? RANDOM_MODES[this.random.nextInt(RANDOM_MODES.length)] : this.mode.get();
            switch (m) {
               case "neon_cubes":
                  this.cubes(p, n, mul, sz, true);
                  break;
               case "sparks":
                  this.sparks(p, n, mul, sz);
                  break;
               case "shards":
                  this.shards(p, n, mul, sz, false);
                  break;
               case "crystals":
                  this.shards(p, n, mul, sz, true);
                  break;
               case "coins":
                  this.coins(p, n, mul, sz);
                  break;
               case "orbs":
                  this.orbs(p, n, mul, sz);
                  break;
               case "embers":
                  this.embers(p, n, mul, sz);
                  break;
               case "droplets":
                  this.droplets(p, n, mul, sz);
                  break;
               case "ice":
                  this.ice(p, n, mul, sz);
                  break;
               case "confetti":
                  this.confetti(p, n, mul, sz);
                  break;
               case "petals":
                  this.discs(p, n, mul, sz, Sprite.PETAL, -22839, 1.3F, false);
                  break;
               case "hearts":
                  this.discs(p, n, mul, sz, Sprite.HEART, -45699, 0.0F, false);
                  break;
               case "stars":
                  this.discs(p, n, mul, sz, Sprite.STAR, -8090, 0.0F, true);
                  break;
               case "impact":
                  this.impact(p, n, sz);
                  break;
               case "slash":
                  this.slash(p, n, mul, sz);
                  break;
               case "lightning":
                  this.lightning(p, n, mul, sz);
                  break;
               case "shockwave":
                  this.shockwave(target, p, n, sz);
                  break;
               default:
                  HitScenes.Hit scene = new HitScenes.Hit(
                     target, p, n, look.multiply(-1.0).normalize(), sz, mul, this.col(0.0F), this.col(0.6F), this.color.followsTheme()
                  );
                  if (HitScenes.play(m, scene)) {
                     return;
                  }

                  this.cubes(p, n, mul, sz, false);
            }

            if (this.flash.on()) {
               this.flash(p, sz, crit);
            }
         }
      }
   }

   private Vec3d hitPoint(Entity target, Box box, Vec3d eye, Vec3d look) {
      Optional<Vec3d> ray = box.raycast(eye, eye.add(look.multiply(12.0)));
      if (ray.isPresent()) {
         return (Vec3d)ray.get();
      } else if (box.contains(eye)) {
         return eye.add(look.multiply(0.35));
      } else if (mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() == target) {
         return ehr.getPos();
      } else {
         Vec3d c = box.getCenter();
         double t = Math.max(0.0, c.subtract(eye).dotProduct(look));
         Vec3d q = eye.add(look.multiply(t));
         return new Vec3d(
            Math.max(box.minX, Math.min(box.maxX, q.x)),
            Math.max(box.minY, Math.min(box.maxY, q.y)),
            Math.max(box.minZ, Math.min(box.maxZ, q.z))
         );
      }
   }

   private static Vec3d faceNormal(Box box, Vec3d p, Vec3d look) {
      double e = 0.001;
      if (Math.abs(p.x - box.minX) < e) {
         return new Vec3d(-1.0, 0.0, 0.0);
      } else if (Math.abs(p.x - box.maxX) < e) {
         return new Vec3d(1.0, 0.0, 0.0);
      } else if (Math.abs(p.z - box.minZ) < e) {
         return new Vec3d(0.0, 0.0, -1.0);
      } else if (Math.abs(p.z - box.maxZ) < e) {
         return new Vec3d(0.0, 0.0, 1.0);
      } else if (Math.abs(p.y - box.maxY) < e) {
         return new Vec3d(0.0, 1.0, 0.0);
      } else {
         return Math.abs(p.y - box.minY) < e ? new Vec3d(0.0, -1.0, 0.0) : look.multiply(-1.0).normalize();
      }
   }

   private Vec3d spray(Vec3d n, double spread) {
      for (int i = 0; i < 8; i++) {
         Vec3d v = new Vec3d(this.random.nextGaussian(), this.random.nextGaussian(), this.random.nextGaussian());
         if (!(v.lengthSquared() < 1.0E-4)) {
            v = v.normalize();
            if (v.dotProduct(n) < 0.0) {
               v = v.multiply(-1.0);
            }

            return n.multiply(1.0 - spread).add(v.multiply(spread)).normalize();
         }
      }

      return n;
   }

   private double rnd(double a, double b) {
      return a + this.random.nextDouble() * (b - a);
   }

   private float rndf(double a, double b) {
      return (float)this.rnd(a, b);
   }

   private Vec3d launch(Vec3d n, double spread, double speedMin, double speedMax, double up) {
      Vec3d v = this.spray(n, spread).multiply(this.rnd(speedMin, speedMax) * this.force.d());
      return v.add(0.0, up * this.force.d(), 0.0);
   }

   private void flash(Vec3d p, float sz, boolean crit) {
      float k = crit ? 1.5F : 1.0F;
      Fx.spawn()
         .at(p.x, p.y, p.z)
         .sprite(Sprite.GLOW)
         .size(0.42F * sz * k, 0.05F)
         .life(0.16F)
         .color(Colors.withAlpha(Colors.mixWhite(this.col(0.0F), 0.5F), 0.75F))
         .fade(0.0F, 1.0F);
      Fx.spawn().at(p.x, p.y, p.z).sprite(Sprite.CORE).size(0.11F * sz * k, 0.01F).life(0.12F).color(-1).fade(0.0F, 1.0F);
      if (crit) {
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .sprite(Sprite.STAR)
            .size(0.5F * sz, 0.05F)
            .life(0.3F)
            .color(Colors.mixWhite(this.col(0.5F), 0.6F))
            .fade(0.0F, 0.8F)
            .spin(this.random.nextFloat() * 3.0F, 5.0F);
      }
   }

   private void cubes(Vec3d p, Vec3d n, float mul, float sz, boolean neon) {
      int count = Math.round(13.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.75, 1.6, 5.2, this.rnd(1.2, 3.6));
         Debris.Piece d = Debris.spawn(Debris.Kind.CUBE)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.028, 0.06) * sz)
            .color(this.shade(this.random.nextFloat()))
            .life(this.lifetime.f() * this.rndf(0.75, 1.15))
            .bounce(this.rndf(0.32, 0.5));
         if (neon) {
            d.glow();
         }
      }
   }

   private void shards(Vec3d p, Vec3d n, float mul, float sz, boolean crystal) {
      int count = Math.round(12.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.7, 2.0, 6.0, this.rnd(1.0, 3.2));
         int c = crystal ? Colors.withAlpha(Colors.mixWhite(this.col(this.random.nextFloat()), this.rndf(0.1, 0.5)), 235) : this.shade(this.random.nextFloat());
         Debris.Piece d = Debris.spawn(Debris.Kind.PLATE)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.03, 0.055) * sz)
            .thickness(this.rndf(0.12, 0.22))
            .aspect(this.rndf(1.6, 2.8))
            .color(c)
            .life(this.lifetime.f() * this.rndf(0.75, 1.15))
            .bounce(this.rndf(0.35, 0.52));
         if (crystal) {
            d.glow();
         }
      }

      if (crystal) {
         for (int i = 0; i < Math.round(6.0F * mul); i++) {
            Vec3d v = this.spray(n, 0.9).multiply(this.rnd(0.6, 1.8));
            Fx.spawn()
               .at(p.x, p.y, p.z)
               .vel(v.x, v.y + 0.4, v.z)
               .drag(0.9F)
               .sprite(Sprite.STAR)
               .size(0.06F * sz, 0.0F)
               .life(this.rndf(0.35, 0.7))
               .color(Colors.mixWhite(this.col(this.random.nextFloat()), 0.6F))
               .fade(0.0F, 0.7F)
               .spin(this.random.nextFloat() * 6.0F, 6.0F)
               .flicker(0.5F);
         }
      }
   }

   private void coins(Vec3d p, Vec3d n, float mul, float sz) {
      int count = Math.round(7.0F * mul);
      boolean gold = this.color.followsTheme();

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.7, 1.2, 3.6, this.rnd(2.6, 5.0));
         int c = gold ? Colors.lerp(-14275, -5725, this.random.nextFloat()) : this.shade(this.random.nextFloat());
         Debris.spawn(Debris.Kind.DISC)
            .sprite(Sprite.DISC)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.05, 0.065) * sz)
            .color(c)
            .life(this.lifetime.f() * this.rndf(0.8, 1.1))
            .bounce(this.rndf(0.5, 0.62))
            .friction(4.5F)
            .spin(this.rndf(-6.0, 6.0), this.rndf(14.0, 30.0));
      }

      for (int i = 0; i < 3; i++) {
         Vec3d v = this.spray(n, 0.9).multiply(this.rnd(0.4, 1.2));
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y + 0.5, v.z)
            .drag(0.9F)
            .sprite(Sprite.STAR)
            .size(0.07F * sz, 0.0F)
            .life(this.rndf(0.3, 0.55))
            .color(gold ? -3656 : Colors.mixWhite(this.col(0.0F), 0.6F))
            .fade(0.0F, 0.7F)
            .spin(this.random.nextFloat() * 6.0F, 7.0F);
      }
   }

   private void orbs(Vec3d p, Vec3d n, float mul, float sz) {
      int count = Math.round(7.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.8, 1.6, 4.4, this.rnd(1.6, 4.0));
         Debris.spawn(Debris.Kind.ORB)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.03, 0.05) * sz)
            .color(this.col(this.random.nextFloat()))
            .life(Math.min(this.lifetime.f(), 5.0F) * this.rndf(0.7, 1.05))
            .bounce(this.rndf(0.66, 0.8))
            .gravity(15.0F)
            .friction(2.5F)
            .glow()
            .trail();
      }
   }

   private void embers(Vec3d p, Vec3d n, float mul, float sz) {
      boolean fire = this.color.followsTheme();
      int count = Math.round(12.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.8, 1.8, 5.5, this.rnd(1.4, 3.8));
         int c = fire ? Colors.lerp(-34278, -11654, this.random.nextFloat()) : this.col(this.random.nextFloat());
         Debris.spawn(Debris.Kind.ORB)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.012, 0.024) * sz)
            .color(c)
            .life(Math.min(this.lifetime.f(), 3.5F) * this.rndf(0.5, 1.0))
            .bounce(this.rndf(0.3, 0.45))
            .gravity(13.0F)
            .friction(5.0F)
            .glow()
            .trail();
      }

      for (int i = 0; i < Math.round(7.0F * mul); i++) {
         Vec3d v = this.spray(n, 0.8).multiply(this.rnd(0.3, 1.1));
         int c0 = fire ? -788548793 : Colors.withAlpha(this.col(0.3F), 0.8F);
         int c1 = fire ? 14232331 : Colors.withAlpha(this.col(0.8F), 0.0F);
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y + 1.1, v.z)
            .drag(0.92F)
            .gravity(-1.6F)
            .sprite(Sprite.GLOW)
            .size(this.rndf(0.1, 0.17) * sz, 0.02F)
            .life(this.rndf(0.3, 0.55))
            .color(c0, c1)
            .fade(0.1F, 0.6F);
      }
   }

   private void droplets(Vec3d p, Vec3d n, float mul, float sz) {
      int count = Math.round(16.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.65, 1.4, 5.0, this.rnd(0.8, 3.0));
         Debris.spawn(Debris.Kind.DISC)
            .sprite(Sprite.DISC)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.018, 0.05) * sz)
            .color(Colors.withAlpha(this.shade(this.random.nextFloat()), 225))
            .life(this.lifetime.f() * this.rndf(0.7, 1.2))
            .bounce(0.04F)
            .friction(30.0F)
            .spin(0.0F, this.rndf(-4.0, 4.0));
      }

      for (int i = 0; i < Math.round(8.0F * mul); i++) {
         Vec3d v = this.launch(n, 0.5, 2.5, 6.0, 1.0);
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .drag(0.97F)
            .gravity(16.0F)
            .sprite(Sprite.SPARK)
            .size(0.016F * sz)
            .streak(0.1F)
            .life(this.rndf(0.3, 0.6))
            .color(Colors.withAlpha(this.col(this.random.nextFloat()), 0.9F))
            .additive(false)
            .fade(0.0F, 0.4F)
            .collide();
      }
   }

   private void ice(Vec3d p, Vec3d n, float mul, float sz) {
      boolean frost = this.color.followsTheme();
      int count = Math.round(11.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.7, 2.0, 6.0, this.rnd(1.0, 3.0));
         int c = frost
            ? Colors.lerp(-527443713, -252511233, this.random.nextFloat())
            : Colors.withAlpha(Colors.mixWhite(this.col(this.random.nextFloat()), 0.4F), 230);
         Debris.spawn(Debris.Kind.PLATE)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.025, 0.05) * sz)
            .thickness(this.rndf(0.15, 0.3))
            .aspect(this.rndf(1.8, 3.2))
            .color(c)
            .life(this.lifetime.f() * this.rndf(0.7, 1.1))
            .bounce(this.rndf(0.3, 0.45))
            .friction(2.2F)
            .glow();
      }

      for (int i = 0; i < Math.round(9.0F * mul); i++) {
         Vec3d v = this.spray(n, 0.9).multiply(this.rnd(0.5, 1.8));
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y + 0.3, v.z)
            .drag(0.9F)
            .gravity(1.2F)
            .sprite(Sprite.FLAKE)
            .size(this.rndf(0.035, 0.06) * sz, 0.0F)
            .life(this.rndf(0.5, 1.0))
            .color(frost ? -1640705 : Colors.mixWhite(this.col(0.0F), 0.7F))
            .fade(0.0F, 0.5F)
            .spin(this.random.nextFloat() * 6.0F, this.rndf(-3.0, 3.0));
      }

      Shapes.add(new Shapes.Ring(p, n, 0.05F, 0.55F * sz, 0.02F * sz, 0.3F, frost ? -4199937 : this.col(0.5F)));
   }

   private void confetti(Vec3d p, Vec3d n, float mul, float sz) {
      boolean rainbow = this.color.followsTheme();
      int count = Math.round(22.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.85, 1.5, 4.5, this.rnd(2.2, 4.8));
         int c = rainbow ? Colors.hsv(this.random.nextFloat(), 0.75F, 1.0F, 255) : this.shade(this.random.nextFloat());
         Debris.spawn(Debris.Kind.PLATE)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.026, 0.04) * sz)
            .thickness(0.07F)
            .aspect(this.rndf(0.5, 0.8))
            .color(c)
            .life(this.lifetime.f() * this.rndf(0.8, 1.2))
            .bounce(0.1F)
            .gravity(9.0F)
            .airDrag(2.2F)
            .flutter(this.rndf(0.8, 1.6))
            .friction(12.0F)
            .spin(this.rndf(-8.0, 8.0), this.rndf(-16.0, 16.0));
      }
   }

   private void discs(Vec3d p, Vec3d n, float mul, float sz, Sprite sprite, int natural, float flutter, boolean glow) {
      int count = Math.round(8.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.8, 1.2, 3.6, this.rnd(2.0, 4.2));
         int c = this.color.followsTheme() ? Colors.brightness(natural, 0.8F + this.random.nextFloat() * 0.2F) : this.shade(this.random.nextFloat());
         Debris.Piece d = Debris.spawn(Debris.Kind.DISC)
            .sprite(sprite)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.05, 0.075) * sz)
            .color(c)
            .life(this.lifetime.f() * this.rndf(0.75, 1.1));
         if (flutter > 0.0F) {
            d.gravity(6.0F).airDrag(2.4F).flutter(flutter).bounce(0.05F).friction(12.0F).spin(this.rndf(-5.0, 5.0), this.rndf(-9.0, 9.0));
         } else {
            d.gravity(14.0F).bounce(this.rndf(0.5, 0.62)).friction(5.0F).spin(this.rndf(-6.0, 6.0), this.rndf(8.0, 18.0));
         }

         if (glow) {
            d.glow();
         }
      }
   }

   private void sparks(Vec3d p, Vec3d n, float mul, float sz) {
      int count = Math.round(20.0F * mul);

      for (int i = 0; i < count; i++) {
         Vec3d v = this.launch(n, 0.6, 3.5, 10.0, this.rnd(0.5, 2.5));
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .drag(0.965F)
            .gravity(15.0F)
            .sprite(Sprite.SPARK)
            .size(this.rndf(0.012, 0.022) * sz)
            .streak(this.rndf(0.06, 0.13))
            .life(this.rndf(0.35, 0.9))
            .color(Colors.mixWhite(this.col(this.random.nextFloat()), 0.35F), this.col(0.8F))
            .fade(0.0F, 0.5F)
            .collide();
      }

      for (int i = 0; i < Math.round(5.0F * mul); i++) {
         Vec3d v = this.launch(n, 0.7, 2.5, 6.5, this.rnd(1.0, 3.0));
         Debris.spawn(Debris.Kind.ORB)
            .at(p.x, p.y, p.z)
            .vel(v.x, v.y, v.z)
            .size(this.rndf(0.008, 0.014) * sz)
            .color(Colors.mixWhite(this.col(this.random.nextFloat()), 0.3F))
            .life(this.rndf(0.9, 1.8))
            .bounce(this.rndf(0.45, 0.6))
            .gravity(18.0F)
            .friction(6.0F)
            .glow()
            .trail();
      }
   }

   private void impact(Vec3d p, Vec3d n, float sz) {
      Shapes.add(new Shapes.Lines(p, 16, 1.0F * sz, 0.22F, -1));
      Shapes.add(new Shapes.Ring(p, n, 0.06F, 0.85F * sz, 0.035F * sz, 0.32F, Colors.mixWhite(this.col(0.0F), 0.3F)));
      Shapes.later(0.06F, () -> Shapes.add(new Shapes.Ring(p, n, 0.04F, 0.5F * sz, 0.022F * sz, 0.28F, this.col(0.6F))));
      this.cubes(p, n, 0.45F, sz * 0.8F, true);
   }

   private void slash(Vec3d p, Vec3d n, float mul, float sz) {
      Vec3d[] b = Shapes.basis(n);
      int cuts = mul > 1.5F ? 2 : 1;

      for (int i = 0; i < cuts; i++) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         Vec3d u = b[0].multiply(Math.cos(a)).add(b[1].multiply(Math.sin(a)));
         Vec3d v = b[0].multiply(-Math.sin(a)).add(b[1].multiply(Math.cos(a)));
         float r = 0.75F * sz;
         int delay = i;
         Shapes.later(
            delay * 0.07F,
            () -> Shapes.add(new Shapes.Slash(p.subtract(u.multiply(r * 0.2)), u.multiply(-1.0), v, r, 2.3F, 0.05F * sz, 0.34F, this.col(0.2F), -1))
         );
      }

      this.shards(p, n, mul * 0.4F, sz * 0.8F, true);
   }

   private void lightning(Vec3d p, Vec3d n, float mul, float sz) {
      int c = Colors.mixWhite(this.col(0.3F), 0.45F);
      Vec3d top = p.add(this.rnd(-0.6, 0.6), this.rnd(2.2, 3.2), this.rnd(-0.6, 0.6));
      Shapes.add(new Shapes.Bolt(top, p, 0.022F * sz, 0.26F, c, 1));
      int arcs = Math.round(3.0F * mul);

      for (int i = 0; i < arcs; i++) {
         Vec3d end = p.add(this.spray(n, 0.9).multiply(this.rnd(0.5, 1.2) * sz)).add(0.0, -this.rnd(0.2, 0.8), 0.0);
         int k = i;
         Shapes.later(0.03F * k, () -> Shapes.add(new Shapes.Bolt(p, end, 0.012F * sz, 0.2F, c, 0)));
      }

      this.sparks(p, n, mul * 0.5F, sz);
   }

   private void shockwave(Entity target, Vec3d p, Vec3d n, float sz) {
      int c0 = Colors.mixWhite(this.col(0.0F), 0.3F);
      int c1 = this.col(0.6F);
      Shapes.add(new Shapes.Ring(p, n, 0.08F, 1.0F * sz, 0.035F * sz, 0.42F, c0));
      Shapes.later(0.07F, () -> Shapes.add(new Shapes.Ring(p, n, 0.05F, 0.65F * sz, 0.025F * sz, 0.35F, c1)));
      Vec3d ground = new Vec3d(target.getX(), target.getY() + 0.04, target.getZ());
      Shapes.later(0.05F, () -> Shapes.add(new Shapes.Ring(ground, new Vec3d(0.0, 1.0, 0.0), 0.2F, 1.7F * sz, 0.05F * sz, 0.5F, c1)));
      this.orbs(p, n, 0.5F, sz);
   }
}
