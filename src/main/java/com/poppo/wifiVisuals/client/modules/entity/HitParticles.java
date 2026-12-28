package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.BlockPos.Mutable;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class HitParticles extends Module {
   public final ModeSetting shape = this.add(
      new ModeSetting(
         "shape",
         "stars",
         "stars",
         "hearts",
         "dots",
         "sparks",
         "mix",
         "dreamy",
         "winter",
         "spooky",
         "garden",
         "cosmos",
         "treasure",
         "all_shapes",
         "butterflies",
         "feathers",
         "little_flames",
         "petals",
         "leaves",
         "snowflakes",
         "bubbles",
         "flowers",
         "clovers",
         "cherries",
         "mushrooms",
         "skulls",
         "ghosts",
         "bats",
         "pumpkins",
         "notes",
         "coins",
         "gems",
         "crowns",
         "bolts",
         "moons",
         "planets",
         "paws",
         "swords",
         "shuriken",
         "gifts",
         "baubles",
         "candy",
         "big_stars",
         "pixel_hearts",
         "pluses",
         "cubes"
      )
   );
   public final ModeSetting motion = this.add(
      new ModeSetting("motion", "auto", "auto", "burst", "ring", "explosion", "fountain", "spiral", "orbit", "float_up", "rain", "to_you")
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting count = this.add(new NumberSetting("count", 14.0, 2.0, 40.0, 1.0));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.3, 2.5, 0.05));
   public final NumberSetting life = this.add(new NumberSetting("lifetime", 1.4, 0.3, 4.0, 0.1).unit("s"));
   public final NumberSetting velocity = this.add(new NumberSetting("force", 1.0, 0.2, 3.0, 0.05));
   public final BoolSetting physics = this.add(new BoolSetting("physics", true));
   public final BoolSetting glow = this.add(new BoolSetting("glow", true));
   public final BoolSetting throughWalls = this.add(new BoolSetting("through_walls", false));
   private static final HitParticles.Picture[] PICTURES = HitParticles.Picture.values();
   private static final HitParticles.Picture[] WINTER = new HitParticles.Picture[]{
      HitParticles.Picture.SNOWFLAKE,
      HitParticles.Picture.SNOWFLAKE,
      HitParticles.Picture.CANDY,
      HitParticles.Picture.GIFT,
      HitParticles.Picture.BAUBLE,
      HitParticles.Picture.BIG_STAR
   };
   private static final HitParticles.Picture[] SPOOKY = new HitParticles.Picture[]{
      HitParticles.Picture.SKULL,
      HitParticles.Picture.GHOST,
      HitParticles.Picture.BAT,
      HitParticles.Picture.BAT,
      HitParticles.Picture.PUMPKIN,
      HitParticles.Picture.MOON
   };
   private static final HitParticles.Picture[] GARDEN = new HitParticles.Picture[]{
      HitParticles.Picture.BUTTERFLY,
      HitParticles.Picture.BUTTERFLY,
      HitParticles.Picture.FLOWER,
      HitParticles.Picture.PETAL,
      HitParticles.Picture.LEAF,
      HitParticles.Picture.CLOVER
   };
   private static final HitParticles.Picture[] COSMOS = new HitParticles.Picture[]{
      HitParticles.Picture.PLANET, HitParticles.Picture.MOON, HitParticles.Picture.BIG_STAR, HitParticles.Picture.BIG_STAR, HitParticles.Picture.PLUS
   };
   private static final HitParticles.Picture[] TREASURE = new HitParticles.Picture[]{
      HitParticles.Picture.COIN,
      HitParticles.Picture.COIN,
      HitParticles.Picture.COIN,
      HitParticles.Picture.GEM,
      HitParticles.Picture.GEM,
      HitParticles.Picture.CROWN,
      HitParticles.Picture.SWORD
   };
   private static final int[] BRIGHT = new int[]{-43928, -10893569, -12210, -8658822, -3765249, -25904};
   private static final int STAR = 0;
   private static final int HEART = 1;
   private static final int DOT = 2;
   private static final int SPARK = 3;
   private static final int PICTURE = 10;
   private static final Sprite[] SPRITES = new Sprite[]{Sprite.STAR, Sprite.HEART, Sprite.GLOW, Sprite.SPARK};
   private final Scene.Local<List<HitParticles.Particle>> particleLists = Scene.local(ArrayList::new);
   private final Random random = new Random();
   private final Mutable mut = new Mutable();
   private static WorldDraw.Batch add;
   private static WorldDraw.Batch alpha;
   private static WorldDraw.Batch addXray;
   private static WorldDraw.Batch alphaXray;
   private static WorldDraw.Batch pictures;
   private static WorldDraw.Batch picturesXray;
   private static final Identifier ATLAS = WifiVisualsClient.id("textures/fx/hit_particles.png");

   public HitParticles() {
      super("hit_particles", Category.ENTITY, "particles");
   }

   @Override
   public String suffix() {
      return this.shape.modeName(this.shape.get());
   }

   private List<HitParticles.Particle> particles() {
      return this.particleLists.get();
   }

   @Override
   public void onProfileChanged() {
      this.particles().clear();
   }

   @Override
   public void onDisable() {
      this.particles().clear();
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   @Override
   public void onAttack(Entity target) {
      if (target instanceof LivingEntity) {
         Box b = target.getBoundingBox();
         List<HitParticles.Particle> particles = this.particles();
         int n = this.count.i();

         for (int i = 0; i < n; i++) {
            HitParticles.Particle p = new HitParticles.Particle();
            p.x = b.minX + (b.maxX - b.minX) * (0.2 + this.random.nextDouble() * 0.6);
            p.y = b.minY + (b.maxY - b.minY) * (0.3 + this.random.nextDouble() * 0.6);
            p.z = b.minZ + (b.maxZ - b.minZ) * (0.2 + this.random.nextDouble() * 0.6);
            p.px = p.x;
            p.py = p.y;
            p.pz = p.z;
            double ang = this.random.nextDouble() * Math.PI * 2.0;
            double sp = (0.06 + this.random.nextDouble() * 0.14) * this.velocity.d();
            p.vx = Math.cos(ang) * sp;
            p.vz = Math.sin(ang) * sp;
            p.vy = (0.05 + this.random.nextDouble() * 0.16) * this.velocity.d();
            p.max = (float)(this.life.d() * (0.7 + this.random.nextDouble() * 0.6));
            p.size = (float)((0.08 + this.random.nextDouble() * 0.07) * this.size.d());
            p.rot = this.random.nextFloat() * 6.28F;
            p.spin = (this.random.nextFloat() - 0.5F) * 6.0F;
            p.color = this.color.color(this.random.nextFloat());
            p.seed = this.random.nextFloat() * 6.28F;
            switch ((String)this.shape.get()) {
               case "dreamy":
                  this.dreamy(p);
                  break;
               case "stars":
                  p.kind = 0;
                  break;
               case "hearts":
                  p.kind = 1;
                  break;
               case "dots":
                  p.kind = 2;
                  break;
               case "sparks":
                  p.kind = 3;
                  break;
               case "mix":
                  p.kind = this.random.nextInt(4);
                  break;
               case "winter":
                  this.picture(p, WINTER, true);
                  break;
               case "spooky":
                  this.picture(p, SPOOKY, true);
                  break;
               case "garden":
                  this.picture(p, GARDEN, true);
                  break;
               case "cosmos":
                  this.picture(p, COSMOS, false);
                  break;
               case "treasure":
                  this.picture(p, TREASURE, true);
                  break;
               case "all_shapes":
                  this.picture(p, PICTURES, true);
                  break;
               default:
                  this.picture(p, new HitParticles.Picture[]{single(this.shape.get())}, false);
            }

            this.launch(p, target, b, i, n);
            particles.add(p);
         }

         while (particles.size() > 600) {
            particles.remove(0);
         }
      }
   }

   private static HitParticles.Picture single(String shape) {
      return switch (shape) {
         case "butterflies" -> HitParticles.Picture.BUTTERFLY;
         case "little_flames" -> HitParticles.Picture.FLAME;
         case "leaves" -> HitParticles.Picture.LEAF;
         case "cherries" -> HitParticles.Picture.CHERRY;
         case "pluses" -> HitParticles.Picture.PLUS;
         case "shuriken" -> HitParticles.Picture.SHURIKEN;
         case "candy" -> HitParticles.Picture.CANDY;
         default -> HitParticles.Picture.valueOf(shape.substring(0, shape.length() - 1).toUpperCase(Locale.ROOT));
      };
   }

   private void picture(HitParticles.Particle p, HitParticles.Picture[] from, boolean bright) {
      HitParticles.Picture is = from[this.random.nextInt(from.length)];
      p.kind = 10 + is.ordinal();
      p.size = p.size
         * (
            is != HitParticles.Picture.SWORD && is != HitParticles.Picture.PLANET && is != HitParticles.Picture.BAT
               ? (is != HitParticles.Picture.PLUS && is != HitParticles.Picture.PIXEL_HEART ? 1.55F : 1.35F)
               : 1.75F
         );
      if (!is.tinted) {
         p.color = -1;
      } else if (bright) {
         p.color = BRIGHT[this.random.nextInt(BRIGHT.length)];
      } else {
         p.color = Colors.withAlpha(Colors.mixWhite(p.color, 0.12F), 255);
      }

      if (is.upright()) {
         p.rot = (this.random.nextFloat() - 0.5F) * 0.5F;
         p.spin = 0.0F;
      } else if (is == HitParticles.Picture.SHURIKEN) {
         p.spin = this.random.nextBoolean() ? 22.0F : -22.0F;
      } else if (is == HitParticles.Picture.COIN) {
         p.spin *= 0.4F;
      }
   }

   private void launch(HitParticles.Particle p, Entity target, Box b, int i, int n) {
      double force = this.velocity.d();
      double wide = Math.max(b.maxX - b.minX, b.maxZ - b.minZ);
      double tall = b.maxY - b.minY;
      double cx = (b.minX + b.maxX) / 2.0;
      double cy = (b.minY + b.maxY) / 2.0;
      double cz = (b.minZ + b.maxZ) / 2.0;
      p.motion = this.motion.get();
      double a = (Math.PI * 2) * (i + this.random.nextDouble() * 0.6) / n;
      switch (p.motion) {
         case "ring":
            p.x = cx + Math.cos(a) * wide * 0.4;
            p.y = cy + (this.random.nextDouble() - 0.5) * 0.08;
            p.z = cz + Math.sin(a) * wide * 0.4;
            p.vx = Math.cos(a) * 0.4 * force;
            p.vz = Math.sin(a) * 0.4 * force;
            p.vy = 0.012;
            break;
         case "explosion": {
            double up = this.random.nextDouble() * 2.0 - 1.0;
            double flat = Math.sqrt(1.0 - up * up);
            double v = (0.34 + 0.22 * this.random.nextDouble()) * force;
            p.x = cx;
            p.y = cy;
            p.z = cz;
            p.vx = Math.cos(a * 7.0) * flat * v;
            p.vy = up * v + 0.05;
            p.vz = Math.sin(a * 7.0) * flat * v;
            break;
         }
         case "fountain": {
            p.x = cx + (this.random.nextDouble() - 0.5) * wide * 0.3;
            p.y = b.maxY;
            p.z = cz + (this.random.nextDouble() - 0.5) * wide * 0.3;
            double v = (0.03 + 0.07 * this.random.nextDouble()) * force;
            p.vx = Math.cos(a) * v;
            p.vz = Math.sin(a) * v;
            p.vy = (0.3 + 0.16 * this.random.nextDouble()) * force;
            break;
         }
         case "spiral":
         case "orbit":
            p.round = target;
            p.angle = p.motion.equals("spiral") ? (Math.PI * 2) * (i % 3) / 3.0 + i * 0.32 : a;
            p.radius = wide * 0.5 + (p.motion.equals("spiral") ? 0.3 : 0.45);
            p.height = p.motion.equals("spiral") ? tall * ((double)i / n) * 0.85 : tall * (0.35 + 0.35 * this.random.nextDouble());
            circle(p);
            break;
         case "float_up":
            p.vx *= 0.35;
            p.vz *= 0.35;
            p.vy = (0.035 + 0.05 * this.random.nextDouble()) * force;
            break;
         case "rain":
            double r = Math.sqrt(this.random.nextDouble()) * (wide * 0.5 + 0.7);
            p.x = cx + Math.cos(a * 5.0) * r;
            p.y = b.maxY + 0.5 + this.random.nextDouble() * 0.9;
            p.z = cz + Math.sin(a * 5.0) * r;
            p.vx = p.vz = 0.0;
            p.vy = -0.02 * force;
      }

      p.px = p.x;
      p.py = p.y;
      p.pz = p.z;
   }

   private static void circle(HitParticles.Particle p) {
      p.x = p.round.getX() + Math.cos(p.angle) * p.radius;
      p.y = p.round.getY() + p.height;
      p.z = p.round.getZ() + Math.sin(p.angle) * p.radius;
   }

   private void dreamy(HitParticles.Particle p) {
      float r = this.random.nextFloat();
      if (r < 0.4F) {
         p.kind = 1;
         p.color = this.random.nextBoolean() ? -571808513 : -573708545;
         p.size *= 1.4F;
      } else if (r < 0.75F) {
         p.kind = 0;
         p.color = -36913;
      } else {
         p.kind = 0;
         p.color = this.random.nextBoolean() ? -5766 : -2820865;
         p.size *= 0.9F;
      }
   }

   private boolean solid(double x, double y, double z) {
      if (Scene.preview()) {
         return !Double.isNaN(Scene.floorTop(y));
      }

      if (mc.world == null) {
         return false;
      }

      this.mut.set(Math.floor(x), Math.floor(y), Math.floor(z));
      BlockState st = mc.world.getBlockState(this.mut);
      return !st.isAir() && !st.getCollisionShape(mc.world, this.mut).isEmpty();
   }

   private void step(HitParticles.Particle p) {
      p.px = p.x;
      p.py = p.y;
      p.pz = p.z;
      p.steps++;
      double gravity = 0.035;
      double drag = 0.96;
      HitParticles.Picture is = p.picture();
      if (is != null && p.motion.equals("auto")) {
         double sway = p.steps * 0.32 + p.seed;
         if (is.light()) {
            gravity = 0.01;
            drag = 0.9;
            p.vy *= 0.94;
            p.vx = p.vx + Math.cos(sway) * 0.006;
            p.vz = p.vz + Math.sin(sway * 0.8) * 0.006;
            p.rot = p.rot + (float)Math.cos(sway) * 0.05F;
         } else if (is.winged()) {
            gravity = 0.0;
            drag = 0.9;
            p.vy = p.vy * 0.86 + 0.012 * Math.sin(sway * 1.7) + 0.006;
            p.vx = p.vx + Math.cos(sway * 0.9 + p.seed) * 0.014;
            p.vz = p.vz + Math.sin(sway * 0.7) * 0.014;
         } else if (is.rising()) {
            gravity = -0.0045;
            drag = 0.88;
            p.vy *= 0.9;
            p.vx = p.vx + Math.cos(sway) * 0.003;
            p.vz = p.vz + Math.sin(sway) * 0.003;
         }
      }

      switch (p.motion) {
         case "ring":
            gravity = p.steps < 8 ? 0.0 : 0.026;
            drag = p.steps < 8 ? 0.9 : 0.95;
            break;
         case "explosion":
            gravity = 0.01;
            drag = 0.84;
            p.vy *= 0.86;
            break;
         case "fountain":
            gravity = 0.03;
            drag = 0.985;
            break;
         case "spiral":
         case "orbit":
            boolean up = p.motion.equals("spiral");
            p.angle += up ? 0.42 : 0.3;
            float done = p.age / p.max;
            if (up) {
               p.height = p.height + 0.055 * this.velocity.d();
            } else {
               p.height = p.height + Math.sin(p.steps * 0.35 + p.seed) * 0.012;
            }

            if (up || done > 0.7F) {
               p.radius += up ? 0.012 : 0.09;
            }

            circle(p);
            return;
         case "float_up":
            p.x = p.x + (p.vx + Math.cos(p.steps * 0.25 + p.seed) * 0.012);
            p.y = p.y + p.vy;
            p.z = p.z + (p.vz + Math.sin(p.steps * 0.21 + p.seed) * 0.012);
            p.vx *= 0.92;
            p.vz *= 0.92;
            return;
         case "rain":
            gravity = is != null && is.light() ? 0.006 : 0.018;
            break;
         case "to_you":
            Entity me = Stage.self();
            if (me != null && p.steps > 5) {
               double dx = me.getX() - p.x;
               double dy = me.getY() + me.getHeight() * 0.6 - p.y;
               double dz = me.getZ() - p.z;
               double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (d < 0.45) {
                  p.age = p.max;
                  return;
               }

               double pull = Math.min(0.75, 0.07 * (p.steps - 5)) / Math.max(0.4, d);
               p.vx = p.vx * 0.72 + dx * pull * 0.28;
               p.vy = p.vy * 0.72 + dy * pull * 0.28;
               p.vz = p.vz * 0.72 + dz * pull * 0.28;
               p.max = Math.max(p.max, p.age + 0.2F);
               if (p.age > 4.0F) {
                  p.age = p.max;
               }
            } else {
               p.vy *= 0.9;
               p.vx *= 0.9;
               p.vz *= 0.9;
            }

            p.x = p.x + p.vx;
            p.y = p.y + p.vy;
            p.z = p.z + p.vz;
            return;
      }

      if (this.physics.on()) {
         p.vy -= gravity;
         p.vx *= drag;
         p.vz *= drag;
         p.vy *= 0.98;
         double nx = p.x + p.vx;
         if (this.solid(nx, p.y, p.z)) {
            p.vx = -p.vx * 0.5;
            nx = p.x;
         }

         double ny = p.y + p.vy;
         if (this.solid(p.x, ny, p.z)) {
            p.vy = -p.vy * 0.45;
            p.vx *= 0.8;
            p.vz *= 0.8;
            ny = p.y;
         }

         double nz = p.z + p.vz;
         if (this.solid(p.x, p.y, nz)) {
            p.vz = -p.vz * 0.5;
            nz = p.z;
         }

         p.x = nx;
         p.y = ny;
         p.z = nz;
      } else {
         p.vx *= 0.9;
         p.vy *= 0.9;
         p.vz *= 0.9;
         p.x = p.x + p.vx;
         p.y = p.y + p.vy;
         p.z = p.z + p.vz;
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      float dt = Scene.paused() ? 0.0F : Math.min(0.1F, Frame.delta());
      List<HitParticles.Particle> particles = this.particles();
      if (!particles.isEmpty()) {
         Iterator<HitParticles.Particle> it = particles.iterator();

         while (it.hasNext()) {
            HitParticles.Particle p = (HitParticles.Particle)it.next();
            float before = p.age;
            p.age += dt;
            int steps = (int)(p.age * 20.0F) - (int)(before * 20.0F);

            for (int s = 0; s < Math.min(steps, 4); s++) {
               this.step(p);
            }

            p.rot = p.rot + p.spin * dt;
            if (p.age >= p.max) {
               it.remove();
            }
         }

         if (!particles.isEmpty()) {
            boolean xray = this.throughWalls.on();
            if (add == null) {
               add = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 16384);
               alpha = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 16384);
               addXray = new WorldDraw.Batch(WorldPipelines.FX_ADD_XRAY_LAYER, 16384);
               alphaXray = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_XRAY_LAYER, 16384);
               pictures = new WorldDraw.Batch(WorldPipelines.skinLayer(ATLAS, false), 32768);
               picturesXray = new WorldDraw.Batch(WorldPipelines.skinLayer(ATLAS, true), 32768);
            }

            WorldDraw.Batch pictureBatch = xray ? picturesXray : pictures;
            WorldDraw.Batch glowBatch = xray ? addXray : add;
            WorldDraw.Batch flatBatch = xray ? alphaXray : alpha;
            WorldDraw.beginFrame();
            Vec3d cam = WorldDraw.camera();
            VertexConsumer vg = null;
            VertexConsumer va = null;
            VertexConsumer vp = null;

            for (HitParticles.Particle p : particles) {
               float frac = p.age * 20.0F % 1.0F;
               float x = (float)(p.px + (p.x - p.px) * frac - cam.x);
               float y = (float)(p.py + (p.y - p.py) * frac - cam.y);
               float z = (float)(p.pz + (p.z - p.pz) * frac - cam.z);
               float lifeT = p.age / p.max;
               float fadeIn = Math.min(1.0F, p.age * 12.0F);
               float fadeOut = lifeT > 0.6F ? 1.0F - (lifeT - 0.6F) / 0.4F : 1.0F;
               float a = Math.max(0.0F, fadeIn * fadeOut);
               float s = p.size * (p.kind == 2 ? 0.8F : 1.0F) * (0.6F + 0.4F * fadeIn);
               int c = Colors.withAlpha(p.color, a * Colors.alpha(p.color) / 255.0F);
               HitParticles.Picture is = p.picture();
               if (is != null) {
                  if (vp == null) {
                     vp = pictureBatch.begin();
                  }

                  float turn = p.age * 11.0F + p.seed;
                  float flat = is.winged()
                     ? 0.35F + 0.65F * Math.abs((float)Math.cos(p.age * 17.0F + p.seed))
                     : (
                        is == HitParticles.Picture.COIN
                           ? (float)Math.cos(turn)
                           : (is.light() && is != HitParticles.Picture.SNOWFLAKE ? 0.55F + 0.45F * (float)Math.cos(p.age * 3.2F + p.seed) : 1.0F)
                     );
                  picture(vp, x, y, z, s, flat, p.rot, is.ordinal(), c);
                  if (this.glow.on()) {
                     if (vg == null) {
                        vg = glowBatch.begin();
                     }

                     WorldDraw.billboard(
                        vg,
                        x,
                        y,
                        z,
                        s * 1.5F,
                        0.0F,
                        Sprite.GLOW.u0(),
                        Sprite.GLOW.v0(),
                        Sprite.GLOW.u1(),
                        Sprite.GLOW.v1(),
                        Colors.withAlpha(is.tinted ? p.color : glowOf(is), 0.22F * a)
                     );
                  }
               } else {
                  Sprite sp = SPRITES[p.kind];
                  float rot = p.kind == 2 ? 0.0F : p.rot;
                  boolean additive = this.glow.on() && p.kind != 1;
                  VertexConsumer vc;
                  if (additive) {
                     if (vg == null) {
                        vg = glowBatch.begin();
                     }

                     vc = vg;
                  } else {
                     if (va == null) {
                        va = flatBatch.begin();
                     }

                     vc = va;
                  }

                  WorldDraw.billboard(vc, x, y, z, s, rot, sp.u0(), sp.v0(), sp.u1(), sp.v1(), c);
                  if (p.kind == 2 && this.glow.on()) {
                     WorldDraw.billboard(
                        vc, x, y, z, s * 0.4F, 0.0F, Sprite.CORE.u0(), Sprite.CORE.v0(), Sprite.CORE.u1(), Sprite.CORE.v1(), Colors.mixWhite(c, 0.5F)
                     );
                  }

                  if (p.kind == 1 && this.glow.on()) {
                     if (vg == null) {
                        vg = glowBatch.begin();
                     }

                     WorldDraw.billboard(
                        vg,
                        x,
                        y,
                        z,
                        s * 1.6F,
                        0.0F,
                        Sprite.GLOW.u0(),
                        Sprite.GLOW.v0(),
                        Sprite.GLOW.u1(),
                        Sprite.GLOW.v1(),
                        Colors.withAlpha(p.color, 0.3F * a)
                     );
                  }
               }
            }

            if (va != null) {
               flatBatch.draw();
            }

            if (vp != null) {
               pictureBatch.draw();
            }

            if (vg != null) {
               glowBatch.draw();
            }
         }
      }
   }

   private static int glowOf(HitParticles.Picture is) {
      return switch (is) {
         case FLAME, LEAF, PUMPKIN -> -27596;
         case PETAL, CANDY, CHERRY, MUSHROOM, GIFT -> -32856;
         default -> -4201729;
         case BAT, PLANET -> -4945665;
         case COIN, CROWN, MOON -> -11170;
         case CLOVER -> -8395926;
      };
   }

   private static void picture(VertexConsumer vc, float x, float y, float z, float size, float flat, float rot, int index, int color) {
      Vector3f r = WorldDraw.right();
      Vector3f t = WorldDraw.up();
      float c = (float)Math.cos(rot) * size;
      float s = (float)Math.sin(rot) * size;
      float rx = (r.x * c + t.x * s) * flat;
      float ry = (r.y * c + t.y * s) * flat;
      float rz = (r.z * c + t.z * s) * flat;
      float ux = t.x * c - r.x * s;
      float uy = t.y * c - r.y * s;
      float uz = t.z * c - r.z * s;
      float u0 = index % 8 / 8.0F;
      float v0 = index / 8 / 4.0F;
      float u1 = u0 + 0.125F;
      float v1 = v0 + 0.25F;
      vc.vertex(x - rx - ux, y - ry - uy, z - rz - uz).texture(u0, v1).color(color);
      vc.vertex(x - rx + ux, y - ry + uy, z - rz + uz).texture(u0, v0).color(color);
      vc.vertex(x + rx + ux, y + ry + uy, z + rz + uz).texture(u1, v0).color(color);
      vc.vertex(x + rx - ux, y + ry - uy, z + rz - uz).texture(u1, v1).color(color);
   }

   @Environment(EnvType.CLIENT)
   private static final class Particle {
      double x;
      double y;
      double z;
      double px;
      double py;
      double pz;
      double vx;
      double vy;
      double vz;
      float age;
      float max;
      float size;
      float rot;
      float spin;
      int color;
      int kind;
      String motion;
      int steps;
      Entity round;
      double angle;
      double radius;
      double height;
      float seed;

      HitParticles.Picture picture() {
         return this.kind >= 10 ? HitParticles.PICTURES[this.kind - 10] : null;
      }
   }

   @Environment(EnvType.CLIENT)
   private enum Picture {
      BUTTERFLY(true),
      FEATHER(true),
      FLAME(false),
      PETAL(false),
      LEAF(false),
      SNOWFLAKE(false),
      SKULL(false),
      GHOST(false),
      BAT(false),
      NOTE(true),
      COIN(false),
      GEM(true),
      CROWN(false),
      BOLT(true),
      MOON(false),
      PLANET(false),
      BUBBLE(false),
      PAW(true),
      CLOVER(false),
      CANDY(false),
      CHERRY(false),
      MUSHROOM(false),
      SWORD(false),
      SHURIKEN(false),
      GIFT(false),
      BAUBLE(true),
      PUMPKIN(false),
      BIG_STAR(true),
      PIXEL_HEART(true),
      FLOWER(true),
      CUBE(true),
      PLUS(true);

      final boolean tinted;

      Picture(boolean tinted) {
         this.tinted = tinted;
      }

      boolean light() {
         return this == FEATHER || this == PETAL || this == LEAF || this == SNOWFLAKE;
      }

      boolean winged() {
         return this == BUTTERFLY || this == BAT;
      }

      boolean rising() {
         return this == BUBBLE || this == GHOST || this == FLAME;
      }

      boolean upright() {
         return this.winged() || this.rising() || this == SKULL || this == CROWN || this == NOTE || this == GIFT || this == PUMPKIN || this == MUSHROOM;
      }
   }
}
