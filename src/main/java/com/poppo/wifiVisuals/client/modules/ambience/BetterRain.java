package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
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
import com.poppo.wifiVisuals.client.render.world.WorldUtil;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.util.math.BlockPos.Mutable;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class BetterRain extends Module {
   private static final int MAX = 9000;
   public final ModeSetting style = this.add(
      new ModeSetting(
         "style",
         "glass",
         "glass",
         "heavy",
         "drizzle",
         "storm",
         "neon",
         "gold",
         "rainbow",
         "blood",
         "acid",
         "starlight",
         "ember",
         "void",
         "snow",
         "blizzard",
         "snowflakes",
         "hail",
         "ash",
         "sakura"
      )
   );
   public final BoolSetting onlyWhenRaining = this.add(new BoolSetting("only_when_raining", true));
   public final BoolSetting ignoreCeiling = this.add(new BoolSetting("ignore_ceiling", false));
   public final NumberSetting density = this.add(new NumberSetting("density", 1.0, 0.2, 2.5, 0.05));
   public final NumberSetting length = this.add(new NumberSetting("length", 1.0, 0.4, 2.0, 0.05));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.5, 1.8, 0.05));
   public final NumberSetting wind = this.add(new NumberSetting("wind", 0.35, 0.0, 1.0, 0.05));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 0.75, 0.2, 1.0, 0.05));
   public final ColorSetting color = this.add(new ColorSetting("color", -3153675)).visibleIf(() -> this.ownColor());
   public final BoolSetting splashes = this.add(new BoolSetting("splashes", true).section("wifi.section.details"));
   public final BoolSetting mist = this.add(new BoolSetting("mist", true)).visibleIf(() -> !kind(this.style.get()).flakes());
   public final NumberSetting radius = this.add(new NumberSetting("radius", 18.0, 8.0, 32.0, 1.0));
   private static final int SPLASH_WATER = 0;
   private static final int SPLASH_SPARKLE = 1;
   private static final int SPLASH_EMBER = 2;
   private static final int SPLASH_ACID = 3;
   private static final int SPLASH_HEAVY = 4;
   private static final int SPLASH_NONE = 5;
   private static final int SPLASH_SNOW = 6;
   private static final int SPLASH_HAIL = 7;
   private static final int SPLASH_PETAL = 8;
   private static final int FLAKE_NONE = 0;
   private static final int FLAKE_SOFT = 1;
   private static final int FLAKE_CRYSTAL = 2;
   private static final int FLAKE_ASH = 3;
   private static final int FLAKE_PETAL = 4;
   private float[] x = new float[9000];
   private float[] y = new float[9000];
   private float[] z = new float[9000];
   private float[] spd = new float[9000];
   private float[] len = new float[9000];
   private float[] alpha = new float[9000];
   private int[] floorY = new int[9000];
   private int[] col = new int[9000];
   private int count;
   private double baseX;
   private double baseY;
   private double baseZ;
   private boolean init;
   private String lastStyle = "";
   private final Scene.Local<BetterRain.Saved> saved = Scene.local(BetterRain.Saved::new);
   private BetterRain.Saved loaded;
   private final Random random = new Random();
   private float windAngle;
   private static WorldDraw.Batch batch;
   private static WorldDraw.Batch flakeBatch;
   private static WorldDraw.Batch flakeGlowBatch;
   private double lastDrawn = -10.0;
   private final Mutable scan = new Mutable();

   private static BetterRain.Kind kind(String style) {
      return switch (style) {
         case "heavy" -> new BetterRain.Kind(1.9F, 1.35F, 1.25F, 1.2F, 1.25F, 1.0F, 0, null, false, 4);
         case "drizzle" -> new BetterRain.Kind(0.65F, 0.42F, 0.6F, 0.6F, 0.7F, 0.7F, 0, null, false, 0);
         case "storm" -> new BetterRain.Kind(1.7F, 1.5F, 1.4F, 2.6F, 1.15F, 0.95F, 0, null, false, 4);
         case "neon" -> new BetterRain.Kind(1.0F, 1.1F, 1.0F, 0.8F, 1.1F, 1.0F, 1, new int[]{-13241601, -49701, -5018625, -12714082}, true, 1);
         case "gold" -> new BetterRain.Kind(0.9F, 0.8F, 0.8F, 0.5F, 1.0F, 1.0F, 1, new int[]{-11413, -5720, -20163}, true, 1);
         case "rainbow" -> new BetterRain.Kind(1.0F, 1.0F, 1.0F, 0.8F, 1.1F, 1.0F, 2, null, true, 1);
         case "blood" -> new BetterRain.Kind(1.1F, 1.0F, 1.0F, 0.8F, 1.15F, 0.95F, 1, new int[]{-5042146, -8779244, -2872790}, false, 0);
         case "acid" -> new BetterRain.Kind(1.0F, 0.9F, 0.9F, 0.7F, 1.1F, 1.0F, 1, new int[]{-7536835, -3735731, -12714118}, true, 3);
         case "starlight" -> new BetterRain.Kind(0.45F, 1.7F, 0.42F, 0.4F, 0.9F, 1.0F, 1, new int[]{-1, -3152897, -3644}, true, 1);
         case "ember" -> new BetterRain.Kind(0.7F, 0.7F, 0.5F, 0.9F, 1.0F, 1.0F, 1, new int[]{-34273, -19641, -46574}, true, 2);
         case "void" -> new BetterRain.Kind(1.0F, 1.0F, 0.9F, 0.8F, 1.25F, 0.9F, 1, new int[]{-14020795, -10802535, -15597536}, false, 0);
         case "snow" -> new BetterRain.Kind(1.25F, 1.0F, 0.095F, 1.5F, 1.0F, 1.0F, 1, new int[]{-1, -591361, -1379585}, false, 6, 1, 0.045F, 0.6F, 0.5F, false);
         case "blizzard" -> new BetterRain.Kind(
            2.2F, 0.35F, 0.38F, 4.2F, 0.8F, 0.9F, 1, new int[]{-1, -1379585, -2234118}, false, 6, 1, 0.035F, 1.1F, 0.0F, true
         );
         case "snowflakes" -> new BetterRain.Kind(
            0.6F, 1.0F, 0.08F, 1.2F, 1.0F, 1.0F, 1, new int[]{-1, -1904129, -3151617}, true, 1, 2, 0.12F, 0.7F, 0.6F, false
         );
         case "hail" -> new BetterRain.Kind(0.8F, 0.28F, 1.15F, 0.5F, 1.7F, 1.0F, 1, new int[]{-853761, -2233350, -1}, false, 7);
         case "ash" -> new BetterRain.Kind(
            0.9F, 1.0F, 0.065F, 1.3F, 1.0F, 0.95F, 1, new int[]{-9541018, -7567486, -11909308, -10725292, -30147}, false, 5, 3, 0.04F, 0.8F, 2.5F, false
         );
         case "sakura" -> new BetterRain.Kind(
            0.6F, 1.0F, 0.075F, 1.4F, 1.0F, 1.0F, 1, new int[]{-18475, -13858, -550208, -6930}, false, 8, 4, 0.075F, 1.3F, 3.2F, false
         );
         default -> new BetterRain.Kind(1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0, null, false, 0);
      };
   }

   private boolean ownColor() {
      return kind(this.style.get()).colorFrom == 0;
   }

   private static boolean snowy(String style) {
      return switch (style) {
         case "snow", "blizzard", "snowflakes", "hail", "ash", "sakura" -> true;
         default -> false;
      };
   }

   public static boolean replacesSnow() {
      BetterRain r = Wifi.modules() == null ? null : Wifi.modules().get(BetterRain.class);
      return r != null && r.isEnabled() && snowy(r.style.get());
   }

   private void useScene() {
      BetterRain.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.x = this.x;
            this.loaded.y = this.y;
            this.loaded.z = this.z;
            this.loaded.spd = this.spd;
            this.loaded.len = this.len;
            this.loaded.alpha = this.alpha;
            this.loaded.floorY = this.floorY;
            this.loaded.col = this.col;
            this.loaded.count = this.count;
            this.loaded.baseX = this.baseX;
            this.loaded.baseY = this.baseY;
            this.loaded.baseZ = this.baseZ;
            this.loaded.init = this.init;
            this.loaded.windAngle = this.windAngle;
            this.loaded.lastStyle = this.lastStyle;
         }

         if (s.x == null) {
            s.x = new float[9000];
            s.y = new float[9000];
            s.z = new float[9000];
            s.spd = new float[9000];
            s.len = new float[9000];
            s.alpha = new float[9000];
            s.floorY = new int[9000];
            s.col = new int[9000];
         }

         this.x = s.x;
         this.y = s.y;
         this.z = s.z;
         this.spd = s.spd;
         this.len = s.len;
         this.alpha = s.alpha;
         this.floorY = s.floorY;
         this.col = s.col;
         this.count = s.count;
         this.baseX = s.baseX;
         this.baseY = s.baseY;
         this.baseZ = s.baseZ;
         this.init = s.init;
         this.windAngle = s.windAngle;
         this.lastStyle = s.lastStyle;
         this.loaded = s;
      }
   }

   @Override
   public Play preview() {
      return new Plays.Over(Plays.pose(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.focus(0.0, 1.4, 0.4, 3.8F);
         }

         @Override
         public void frame(Stage s, float partial) {
            super.frame(s, partial);
            WorldDraw.beginFrame();
            BetterRain.this.draw(WorldDraw.camera(), 1.0F);
         }
      };
   }

   public BetterRain() {
      super("better_rain", Category.AMBIENCE, "rain");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void onDisable() {
      this.count = 0;
      this.init = false;
   }

   public static boolean render(Vec3d cam, float intensity) {
      BetterRain r = Wifi.modules() == null ? null : Wifi.modules().get(BetterRain.class);
      if (r != null && r.isEnabled()) {
         r.lastDrawn = Frame.time();
         r.draw(cam, r.onlyWhenRaining.on() ? intensity : 1.0F);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      if (!this.onlyWhenRaining.on() && !(Frame.time() - this.lastDrawn < 0.15)) {
         this.draw(Mc.camPos(), 1.0F);
      }
   }

   private void draw(Vec3d cam, float intensity) {
      MinecraftClient mc = MinecraftClient.getInstance();
      ClientWorld world = mc.world;
      if (world != null) {
         this.useScene();
         BetterRain.Kind kind = kind(this.style.get());
         if (!this.style.get().equals(this.lastStyle)) {
            this.lastStyle = this.style.get();
            this.count = 0;
         }

         float dt = Scene.paused() ? 0.0F : Frame.delta();
         int target = Math.min(9000, Math.round(2600.0F * this.density.f() * kind.count * intensity));
         float rad = this.radius.f();
         if (!this.init) {
            this.baseX = cam.x;
            this.baseY = cam.y;
            this.baseZ = cam.z;
            this.init = true;
         }

         float shiftX = (float)(cam.x - this.baseX);
         float shiftY = (float)(cam.y - this.baseY);
         float shiftZ = (float)(cam.z - this.baseZ);
         this.baseX = cam.x;
         this.baseY = cam.y;
         this.baseZ = cam.z;
         this.windAngle += dt * 0.05F;
         float w = this.wind.f() * kind.wind;
         if (this.style.is("storm")) {
            double t = Frame.time();
            w *= (float)(0.65 + 0.55 * Math.max(0.0, Math.sin(t * 0.7) * Math.sin(t * 0.23 + 1.0)) + 0.15 * Math.sin(t * 3.1));
         }

         float wx = (float)Math.cos(this.windAngle) * w * 3.2F;
         float wz = (float)Math.sin(this.windAngle * 0.7F) * w * 3.2F;

         while (this.count < target) {
            this.spawn(this.count++, world, rad, true, kind);
         }

         if (this.count > target) {
            this.count = Math.max(target, this.count - (int)Math.ceil((this.count - target) * Math.min(1.0F, dt * 2.0F)));
         }

         if (this.count != 0) {
            if (batch == null) {
               batch = new WorldDraw.Batch(WorldPipelines.RAIN_LAYER, 524288);
            }

            VertexConsumer vc = batch.begin();
            boolean flakes = kind.flakes();
            VertexConsumer fvc = null;
            VertexConsumer gvc = null;
            if (flakes) {
               if (flakeBatch == null) {
                  flakeBatch = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 262144);
               }

               fvc = flakeBatch.begin();
               if (kind.glow) {
                  if (flakeGlowBatch == null) {
                     flakeGlowBatch = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 131072);
                  }

                  gvc = flakeGlowBatch.begin();
               }
            }
            Sprite sprite = switch (kind.flake) {
               case 2 -> Sprite.FLAKE;
               case 3 -> Sprite.SQUARE;
               case 4 -> Sprite.PETAL;
               default -> Sprite.DOT;
            };
            float sizeMul = this.length.f() * kind.size;
            float time = (float)(Frame.time() % 10000.0);
            float op = this.opacity.f() * kind.alpha;
            float lenMul = this.length.f() * kind.len;
            float spMul = this.speed.f() * kind.speed;
            float twinkleT = (float)(Frame.time() % 1000.0);

            for (int i = 0; i < this.count; i++) {
               this.x[i] = this.x[i] - shiftX;
               this.y[i] = this.y[i] - shiftY;
               this.z[i] = this.z[i] - shiftZ;
               float s = this.spd[i] * spMul;
               this.y[i] = this.y[i] - s * dt;
               this.x[i] = this.x[i] + wx * dt;
               this.z[i] = this.z[i] + wz * dt;
               if (flakes) {
                  float ph = i * 2.39996F;
                  this.x[i] = this.x[i] + (float)Math.cos(time * (0.9F + i % 7 * 0.08F) + ph) * kind.sway * dt;
                  this.z[i] = this.z[i] + (float)Math.sin(time * (0.7F + i % 5 * 0.09F) + ph * 1.3F) * kind.sway * dt;
               }

               double wy = this.baseY + this.y[i];
               if (!(wy < this.floorY[i]) && !(this.x[i] * this.x[i] + this.z[i] * this.z[i] > rad * rad * 1.1F) && !(this.y[i] < -14.0F)) {
                  float dist = (float)Math.sqrt(this.x[i] * this.x[i] + this.y[i] * this.y[i] + this.z[i] * this.z[i]);
                  if (flakes) {
                     float fa = Math.min(1.0F, this.alpha[i] * 1.3F)
                        * op
                        * Math.min(1.0F, dist / 0.8F)
                        * (1.0F - Math.max(0.0F, dist - rad * 0.8F) / (rad * 0.4F));
                     if (!(fa <= 0.01F)) {
                        int fc = this.col[i];
                        float size = sizeMul * (0.6F + this.len[i] * 0.7F) * Math.max(1.0F, dist * 0.035F);
                        float rot = kind.spin == 0.0F ? 0.0F : i * 1.7F + time * kind.spin * (0.5F + i % 3 * 0.25F);
                        if (kind.flake == 3 && (fc & 16777215) == 16747069) {
                           fa *= 0.75F + 0.25F * (float)Math.sin(time * 7.0F + i);
                           size *= 0.7F;
                        }

                        if (kind.streakToo) {
                           float l = 0.35F * lenMul;
                           float dx = wx / s;
                           float dz = wz / s;
                           streak(
                              vc,
                              this.x[i] + dx * l,
                              this.y[i] + l,
                              this.z[i] + dz * l,
                              this.x[i],
                              this.y[i],
                              this.z[i],
                              size * 0.45F,
                              Colors.fade(fc, fa * 0.35F)
                           );
                        }

                        if (gvc != null) {
                           float tw = 0.6F + 0.4F * (float)Math.sin(time * 5.0F + i * 1.3F);
                           WorldDraw.billboard(
                              gvc,
                              this.x[i],
                              this.y[i],
                              this.z[i],
                              size * 1.8F,
                              0.0F,
                              Sprite.GLOW.u0(),
                              Sprite.GLOW.v0(),
                              Sprite.GLOW.u1(),
                              Sprite.GLOW.v1(),
                              Colors.fade(fc, fa * 0.25F * tw)
                           );
                        }

                        Sprite sp = sprite;
                        float flip = 1.0F;
                        if (kind.flake != 1 && kind.flake != 2) {
                           if (kind.flake == 4) {
                              flip = 0.35F + 0.65F * Math.abs((float)Math.cos(time * (1.1F + i % 5 * 0.2F) + i));
                           }
                        } else {
                           boolean icon = kind.flake == 2 || i % 3 != 0 && !kind.streakToo || kind.streakToo && i % 4 == 0;
                           if (icon) {
                              sp = Sprite.SNOWFLAKES[i * 7 + (i >> 3) & 3];
                              if (kind.flake == 1) {
                                 size *= 1.75F;
                              }

                              flip = 0.45F + 0.55F * Math.abs((float)Math.cos(time * (0.6F + i % 5 * 0.13F) + i * 0.9F));
                              rot = i * 1.7F + time * (0.35F + i % 4 * 0.12F) * ((i & 1) == 0 ? 1.0F : -1.0F);
                           }
                        }

                        flake(fvc, this.x[i], this.y[i], this.z[i], size * flip, size, rot, sp, Colors.fade(fc, fa));
                     }
                  } else {
                     float width = Math.max(0.011F, dist * 0.0016F) * kind.width;
                     float l = this.len[i] * lenMul;
                     float dx = wx / s;
                     float dz = wz / s;
                     float tx = this.x[i] + dx * l;
                     float ty = this.y[i] + l;
                     float tz = this.z[i] + dz * l;
                     float a = this.alpha[i] * op * Math.min(1.0F, dist / 1.5F) * (1.0F - Math.max(0.0F, dist - rad * 0.8F) / (rad * 0.4F));
                     if (kind.glow) {
                        a *= 0.75F + 0.25F * (float)Math.sin(twinkleT * 9.0F + i * 1.7F);
                     }

                     if (!(a <= 0.01F)) {
                        int c = this.col[i];
                        if (kind.glow) {
                           streak(vc, tx, ty, tz, this.x[i], this.y[i], this.z[i], width * 3.6F, Colors.fade(c, a * 0.22F));
                           c = Colors.mixWhite(c, 0.25F);
                        }

                        streak(vc, tx, ty, tz, this.x[i], this.y[i], this.z[i], width, Colors.fade(c, a));
                     }
                  }
               } else {
                  if (wy < this.floorY[i] && this.splashes.on()) {
                     this.splash(
                        this.baseX + this.x[i], this.floorY[i] + 0.02, this.baseZ + this.z[i], this.x[i] * this.x[i] + this.z[i] * this.z[i], this.col[i], kind
                     );
                  }

                  this.spawn(i, world, rad, false, kind);
               }
            }

            batch.draw();
            if (fvc != null) {
               flakeBatch.draw();
            }

            if (gvc != null) {
               flakeGlowBatch.draw();
            }
         }
      }
   }

   private static void streak(VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float width, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float mx = (x0 + x1) * 0.5F;
      float my = (y0 + y1) * 0.5F;
      float mz = (z0 + z1) * 0.5F;
      float sx = dy * -mz - dz * -my;
      float sy = dz * -mx - dx * -mz;
      float sz = dx * -my - dy * -mx;
      float l = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(l < 1.0E-6F)) {
         float k = width / l;
         sx *= k;
         sy *= k;
         sz *= k;
         vc.vertex(x0 - sx, y0 - sy, z0 - sz).texture(-1.0F, 0.0F).color(color);
         vc.vertex(x1 - sx, y1 - sy, z1 - sz).texture(-1.0F, 1.0F).color(color);
         vc.vertex(x1 + sx, y1 + sy, z1 + sz).texture(1.0F, 1.0F).color(color);
         vc.vertex(x0 + sx, y0 + sy, z0 + sz).texture(1.0F, 0.0F).color(color);
      }
   }

   private static void flake(VertexConsumer vc, float x, float y, float z, float w, float h, float rot, Sprite sp, int color) {
      Vector3f r = WorldDraw.right();
      Vector3f u = WorldDraw.up();
      float c = (float)Math.cos(rot);
      float sn = (float)Math.sin(rot);
      float rx = (r.x * c + u.x * sn) * w;
      float ry = (r.y * c + u.y * sn) * w;
      float rz = (r.z * c + u.z * sn) * w;
      float ux = (u.x * c - r.x * sn) * h;
      float uy = (u.y * c - r.y * sn) * h;
      float uz = (u.z * c - r.z * sn) * h;
      vc.vertex(x - rx - ux, y - ry - uy, z - rz - uz).texture(sp.u0(), sp.v1()).color(color);
      vc.vertex(x - rx + ux, y - ry + uy, z - rz + uz).texture(sp.u0(), sp.v0()).color(color);
      vc.vertex(x + rx + ux, y + ry + uy, z + rz + uz).texture(sp.u1(), sp.v0()).color(color);
      vc.vertex(x + rx - ux, y + ry - uy, z + rz - uz).texture(sp.u1(), sp.v1()).color(color);
   }

   private int dropColor(BetterRain.Kind kind) {
      return switch (kind.colorFrom) {
         case 1 -> kind.palette[this.random.nextInt(kind.palette.length)];
         case 2 -> Colors.hsv(this.random.nextFloat(), 0.6F, 1.0F, 255);
         default -> this.color.color(this.random.nextFloat()) | 0xFF000000;
      };
   }

   private void spawn(int i, ClientWorld world, float rad, boolean anywhere, BetterRain.Kind kind) {
      boolean always = !this.onlyWhenRaining.on();
      int tries = 0;

      float px;
      float pz;
      float py;
      int floor;
      while (true) {
         if (tries >= 6) {
            this.x[i] = 0.0F;
            this.z[i] = 0.0F;
            this.y[i] = -100.0F;
            this.floorY[i] = Integer.MIN_VALUE;
            this.spd[i] = 1.0F;
            this.len[i] = 0.0F;
            this.alpha[i] = 0.0F;
            return;
         }

         double ang = this.random.nextDouble() * Math.PI * 2.0;
         double r = Math.sqrt(this.random.nextDouble()) * rad;
         px = (float)(Math.cos(ang) * r);
         pz = (float)(Math.sin(ang) * r);
         py = anywhere ? -6.0F + this.random.nextFloat() * 22.0F : 10.0F + this.random.nextFloat() * 8.0F;
         int bx = MathHelper.floor(this.baseX + px);
         int bz = MathHelper.floor(this.baseZ + pz);
         boolean stage = Scene.preview();
         int top = stage ? (int)Math.floor(Scene.current().floorY) : WorldUtil.surfaceY(world, bx, bz);
         floor = top;
         if (!stage && this.ignoreCeiling.on() && top > this.baseY + 1.0) {
            int f = this.floorUnder(world, bx, MathHelper.floor(this.baseY + 1.5), bz);
            if (f != Integer.MIN_VALUE) {
               floor = f;
            }
         }

         if (!(floor > this.baseY + py)) {
            if (stage || always) {
               break;
            }

            Precipitation p = WorldUtil.precipitation(world, bx, top, bz);
            if (p != Precipitation.field_9384 && (p != Precipitation.field_9383 || kind.flakes() || kind.splash == 7)) {
               break;
            }
         }

         tries++;
      }

      this.x[i] = px;
      this.y[i] = py;
      this.z[i] = pz;
      this.floorY[i] = floor;
      this.spd[i] = 15.0F + this.random.nextFloat() * (kind.flakes() ? 10.0F : 7.0F);
      this.len[i] = 0.55F + this.random.nextFloat() * 0.5F;
      this.alpha[i] = 0.35F + this.random.nextFloat() * 0.55F;
      this.col[i] = this.dropColor(kind);
   }

   private int floorUnder(ClientWorld world, int x, int fromY, int z) {
      this.scan.set(x, fromY, z);
      if (!world.getBlockState(this.scan).getCollisionShape(world, this.scan).isEmpty()) {
         return Integer.MIN_VALUE;
      }

      for (int y = fromY - 1; y >= fromY - 24; y--) {
         this.scan.set(x, y, z);
         BlockState st = world.getBlockState(this.scan);
         if (!st.getCollisionShape(world, this.scan).isEmpty() || !st.getFluidState().isEmpty()) {
            return y + 1;
         }
      }

      return Integer.MIN_VALUE;
   }

   private void splash(double sx, double sy, double sz, float dist2, int dropColor, BetterRain.Kind kind) {
      if (!(dist2 > 196.0F)) {
         int c = Colors.withAlpha(dropColor, 0.55F);
         boolean glow = kind.glow;
         switch (kind.splash) {
            case 5:
               return;
            case 6:
               if (this.random.nextFloat() < 0.05F) {
                  Fx.spawn()
                     .at(sx, sy + 0.05, sz)
                     .vel((this.random.nextFloat() - 0.5F) * 0.3F, 0.08F, (this.random.nextFloat() - 0.5F) * 0.3F)
                     .sprite(Sprite.SMOKE)
                     .size(0.08F, 0.3F)
                     .life(0.7F)
                     .color(Colors.withAlpha(-1, 0.25F))
                     .additive(false)
                     .fade(0.05F, 0.6F)
                     .drag(0.9F);
               }

               return;
            case 7:
               if (this.random.nextFloat() < 0.6F) {
                  Fx.spawn()
                     .at(sx, sy + 0.03, sz)
                     .vel((this.random.nextFloat() - 0.5F) * 1.4F, 1.8F + this.random.nextFloat() * 1.6F, (this.random.nextFloat() - 0.5F) * 1.4F)
                     .gravity(18.0F)
                     .drag(0.99F)
                     .size(0.03F + this.random.nextFloat() * 0.02F)
                     .sprite(Sprite.DOT)
                     .life(0.35F + this.random.nextFloat() * 0.2F)
                     .color(Colors.withAlpha(dropColor, 0.9F))
                     .additive(false)
                     .fade(0.0F, 0.3F);
               }

               return;
            case 8:
               if (this.random.nextFloat() < 0.18F) {
                  Fx.spawn()
                     .at(sx, sy + 0.01 + this.random.nextFloat() * 0.01, sz)
                     .mode(Fx.Mode.FLAT)
                     .sprite(Sprite.PETAL)
                     .size(0.07F + this.random.nextFloat() * 0.03F)
                     .life(1.8F + this.random.nextFloat())
                     .color(dropColor)
                     .additive(false)
                     .spin(this.random.nextFloat() * 6.0F, 0.0F)
                     .fade(0.0F, 0.4F)
                     .drag(1.0F);
               }

               return;
            default:
               Fx.spawn()
                  .at(sx, sy, sz)
                  .mode(Fx.Mode.FLAT)
                  .sprite(Sprite.RING_THIN)
                  .size(0.04F, 0.26F + this.random.nextFloat() * 0.12F)
                  .life(0.32F + this.random.nextFloat() * 0.15F)
                  .color(c)
                  .additive(glow)
                  .drag(1.0F)
                  .fade(0.05F, 0.7F);
               switch (kind.splash) {
                  case 1:
                     if (this.random.nextFloat() < 0.35F) {
                        Fx.spawn()
                           .at(sx, sy + 0.05, sz)
                           .vel(0.0, 0.25 + this.random.nextFloat() * 0.3, 0.0)
                           .sprite(Sprite.STAR)
                           .size(0.05F + this.random.nextFloat() * 0.04F, 0.0F)
                           .life(0.45F + this.random.nextFloat() * 0.3F)
                           .color(Colors.mixWhite(dropColor, 0.3F))
                           .additive(true)
                           .spin(this.random.nextFloat() * 6.0F, 2.0F)
                           .fade(0.0F, 1.0F);
                     }
                     break;
                  case 2:
                     for (int k = 0; k < 2; k++) {
                        Fx.spawn()
                           .at(sx, sy + 0.02, sz)
                           .vel((this.random.nextFloat() - 0.5F) * 1.6F, 0.8F + this.random.nextFloat() * 1.4F, (this.random.nextFloat() - 0.5F) * 1.6F)
                           .gravity(7.0F)
                           .drag(0.97F)
                           .size(0.018F)
                           .streak(0.07F)
                           .sprite(Sprite.SPARK)
                           .life(0.35F + this.random.nextFloat() * 0.3F)
                           .color(dropColor)
                           .additive(true);
                     }
                     break;
                  case 3:
                     if (this.random.nextFloat() < 0.12F) {
                        Fx.spawn()
                           .at(sx, sy + 0.1, sz)
                           .vel(0.0, 0.25, 0.0)
                           .sprite(Sprite.SMOKE)
                           .size(0.15F, 0.55F)
                           .life(1.1F)
                           .color(Colors.withAlpha(dropColor, 0.22F))
                           .additive(true)
                           .fade(0.1F, 0.7F)
                           .spin(this.random.nextFloat() * 6.0F, 0.6F);
                     }
                     break;
                  default:
                     float chance = kind.splash == 4 ? 0.7F : 0.45F;
                     if (this.random.nextFloat() < chance) {
                        for (int k = 0; k < 2; k++) {
                           Fx.spawn()
                              .at(sx, sy + 0.02, sz)
                              .vel((this.random.nextFloat() - 0.5F) * 1.2F, 1.2F + this.random.nextFloat() * 1.3F, (this.random.nextFloat() - 0.5F) * 1.2F)
                              .gravity(12.0F)
                              .drag(0.99F)
                              .size(0.012F)
                              .streak(0.05F)
                              .sprite(Sprite.DOT)
                              .life(0.25F + this.random.nextFloat() * 0.15F)
                              .color(Colors.withAlpha(dropColor, 0.7F))
                              .additive(false);
                        }
                     }
               }

               float mistChance = kind.splash == 4 ? 0.09F : 0.04F;
               if (this.mist.on() && !glow && !kind.flakes() && this.random.nextFloat() < mistChance) {
                  Fx.spawn()
                     .at(sx, sy + 0.25, sz)
                     .vel(0.0, 0.08, 0.0)
                     .sprite(Sprite.SMOKE)
                     .size(0.6F, 1.4F)
                     .life(2.2F)
                     .color(Colors.withAlpha(dropColor, 0.08F))
                     .additive(false)
                     .fade(0.3F, 0.6F)
                     .spin(this.random.nextFloat() * 6.0F, 0.2F);
               }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Kind(
      float count,
      float len,
      float speed,
      float wind,
      float width,
      float alpha,
      int colorFrom,
      int[] palette,
      boolean glow,
      int splash,
      int flake,
      float size,
      float sway,
      float spin,
      boolean streakToo
   ) {
      Kind(float count, float len, float speed, float wind, float width, float alpha, int colorFrom, int[] palette, boolean glow, int splash) {
         this(count, len, speed, wind, width, alpha, colorFrom, palette, glow, splash, 0, 0.0F, 0.0F, 0.0F, false);
      }

      boolean flakes() {
         return this.flake != 0;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      float[] x;
      float[] y;
      float[] z;
      float[] spd;
      float[] len;
      float[] alpha;
      int[] floorY;
      int[] col;
      int count;
      double baseX;
      double baseY;
      double baseZ;
      boolean init;
      float windAngle;
      String lastStyle = "";
   }
}
