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
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.ArrayList;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.math.MathHelper;
import net.minecraft.fluid.FluidState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.Direction.Axis;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class AmbientParticles extends Module {
   public final ModeSetting type = this.add(
      new ModeSetting(
         "type",
         "fireflies",
         "fireflies",
         "dust",
         "snow",
         "sakura",
         "leaves",
         "embers",
         "spores",
         "sparkles",
         "butterflies",
         "bubbles",
         "hearts",
         "lanterns",
         "wisps",
         "bokeh",
         "grid",
         "hexagons",
         "stars",
         "constellations",
         "shooting_stars",
         "nebula",
         "will_o_wisps",
         "spirits",
         "runes",
         "code",
         "glitch",
         "notes",
         "dandelions",
         "jellies",
         "snowflakes",
         "crystals",
         "plasma",
         "soul_flames",
         "galaxies",
         "fairies",
         "confetti",
         "fireworks",
         "bats",
         "ghosts",
         "balloons",
         "dragonflies",
         "prism_drops",
         "ginkgo_leaves",
         "paper_cranes",
         "pearl_rings"
      )
   );
   public final ModeSetting when = this.add(new ModeSetting("when", "always", "always", "night", "day", "rain"));
   public final NumberSetting amount = this.add(new NumberSetting("amount", 1.0, 0.2, 3.0, 0.05));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.4, 2.5, 0.05));
   public final NumberSetting radius = this.add(new NumberSetting("radius", 18.0, 6.0, 40.0, 1.0));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.2, 3.0, 0.05));
   public final NumberSetting wind = this.add(new NumberSetting("wind", 0.35, 0.0, 1.5, 0.05));
   public final NumberSetting glow = this.add(new NumberSetting("glow", 1.0, 0.2, 2.5, 0.05).section("wifi.section.colors"));
   public final BoolSetting customColor = this.add(new BoolSetting("custom_color", false));
   public final ColorSetting color = this.add(new ColorSetting("color", -11654, true)).visibleIf(this.customColor::on);
   public final BoolSetting hideVanillaSnow = this.add(new BoolSetting("hide_vanilla_snow", true).section("wifi.section.details"))
      .visibleIf(() -> this.type.is("snow"));
   private static final int FIREFLIES = 0;
   private static final int DUST = 1;
   private static final int SNOW = 2;
   private static final int SAKURA = 3;
   private static final int LEAVES = 4;
   private static final int EMBERS = 5;
   private static final int SPORES = 6;
   private static final int SPARKLES = 7;
   private static final int BUTTERFLIES = 8;
   private static final int BUBBLES = 9;
   private static final int HEARTS = 10;
   private static final int LANTERNS = 11;
   private static final int WISPS = 12;
   private static final int BOKEH = 13;
   private static final int GRID = 14;
   private static final int HEXAGONS = 15;
   private static final int STARS = 16;
   private static final int CONSTELLATIONS = 17;
   private static final int SHOOTING_STARS = 18;
   private static final int NEBULA = 19;
   private static final int WILL_O_WISPS = 20;
   private static final int SPIRITS = 21;
   private static final int RUNES = 22;
   private static final int CODE = 23;
   private static final int GLITCH = 24;
   private static final int NOTES = 25;
   private static final int DANDELIONS = 26;
   private static final int JELLIES = 27;
   private static final int SNOWFLAKES = 28;
   private static final int CRYSTALS = 29;
   private static final int PLASMA = 30;
   private static final int SOUL_FLAMES = 31;
   private static final int GALAXIES = 32;
   private static final int FAIRIES = 33;
   private static final int CONFETTI = 34;
   private static final int FIREWORKS = 35;
   private static final int BATS = 36;
   private static final int GHOSTS = 37;
   private static final int BALLOONS = 38;
   private static final int DRAGONFLIES = 39;
   private static final int PRISM_DROPS = 40;
   private static final int GINKGO_LEAVES = 41;
   private static final int PAPER_CRANES = 42;
   private static final int PEARL_RINGS = 43;
   private static final int ORB = 0;
   private static final int FLAKE = 1;
   private static final int PETAL = 2;
   private static final int LEAF = 3;
   private static final int STAR = 4;
   private static final int STREAK = 5;
   private static final int MOTE = 6;
   private static final int WING = 7;
   private static final int BUBBLE = 8;
   private static final int HEART = 9;
   private static final int LANTERN = 10;
   private static final int TRAIL = 11;
   private static final int BOKEH_DISC = 12;
   private static final int TILE = 13;
   private static final int HEXF = 14;
   private static final int STAR5 = 15;
   private static final int FLAME = 16;
   private static final int GLYPH = 17;
   private static final int RUNE = 18;
   private static final int NOTE = 19;
   private static final int GLITCH_BLOCK = 20;
   private static final int DANDELION = 21;
   private static final int JELLY = 22;
   private static final int SNOW_CRYSTAL = 23;
   private static final int NEBULA_PUFF = 24;
   private static final int LINE = 25;
   private static final int CRYSTAL = 26;
   private static final int PLASMA_BALL = 27;
   private static final int SPIRAL = 28;
   private static final int FAIRY = 29;
   private static final int CONFETTI_PIECE = 30;
   private static final int BAT = 31;
   private static final int GHOST = 32;
   private static final int BALLOON = 33;
   private static final int DRAGONFLY = 34;
   private static final int PRISM_DROP = 35;
   private static final int GINKGO = 36;
   private static final int CRANE = 37;
   private static final int PEARL_RING = 38;
   private static final int[] BASE_COUNT = new int[]{
      70,
      260,
      750,
      170,
      110,
      160,
      280,
      120,
      26,
      70,
      45,
      40,
      190,
      45,
      55,
      60,
      110,
      90,
      5,
      75,
      28,
      26,
      30,
      70,
      40,
      40,
      60,
      18,
      160,
      45,
      22,
      70,
      30,
      24,
      260,
      6,
      22,
      14,
      30,
      34,
      130,
      110,
      26,
      54
   };
   private static final int MAX_PARTICLES = 2400;
   private static final int[] LEAF_COLORS = new int[]{-1542613, -2537444, -871110, -4692964, -6082534, -2057684};
   private static final int[] BUTTERFLY_COLORS = new int[]{-12607233, -30177, -724504, -24624, -8118, -5210881};
   private static final int[] HEART_COLORS = new int[]{-45702, -34136, -53675, -24376};
   private static final int[] BOKEH_COLORS = new int[]{-15253, -28751, -7351297, -4873729, -5712};
   private static final int[] GRID_COLORS = new int[]{-10495745, -9459457, -6584577, -10293018};
   private static final int[] HEX_COLORS = new int[]{-11534384, -10499841, -14249, -7536774};
   private static final int[] STAR_COLORS = new int[]{-2872, -8054, -3875585, -14108, -1};
   private static final int[] NEBULA_COLORS = new int[]{-7709441, -41816, -11559681, -10682399, -3908353};
   private static final int[] WILL_COLORS = new int[]{-10685697, -9699400, -8610561, -6225936};
   private static final int[] SPIRIT_COLORS = new int[]{-1641217, -4331265, -2504449, -3604496};
   private static final int[] RUNE_COLORS = new int[]{-4883201, -8599297, -18325, -8585272};
   private static final int[] GLITCH_COLORS = new int[]{-45096, -11540225, -1, -4784305};
   private static final int[] NOTE_COLORS = new int[]{-28744, -11413, -7347201, -4743937, -7340108, -22385};
   private static final int[] JELLY_COLORS = new int[]{-34088, -5210881, -9709313, -8585248};
   private static final int[] CRYSTAL_COLORS = new int[]{-8394497, -4616961, -29479, -7536700, -8052};
   private static final int[] PLASMA_COLORS = new int[]{-9455361, -5215233, -37928, -9699344};
   private static final int[] GALAXY_COLORS = new int[]{-5256961, -19488, -3561217, -6295297};
   private static final int[] FAIRY_COLORS = new int[]{-7558, -24608, -6297345, -4653153};
   private static final int[] CONFETTI_COLORS = new int[]{-45715, -15299, -12722945, -8585380, -4690945, -30147, -1};
   private static final int[] FIREWORK_COLORS = new int[]{-45730, -11699, -11680769, -7536789, -2069505, -24755};
   private static final int[] GHOST_COLORS = new int[]{-854273, -2690305, -1647361};
   private static final int[] BALLOON_COLORS = new int[]{-45715, -15299, -12736257, -9706645, -4690945, -30000};
   private static final float LINK = 3.6F;
   private static final int TAIL = 9;
   private ArrayList<AmbientParticles.P> particles = new ArrayList();
   private final Random random = new Random();
   private final Mutable mut = new Mutable();
   private String lastType = "";
   private float activity;
   private float windX;
   private float windZ;
   private double moveX;
   private double moveZ;
   private double centreX;
   private double centreZ;
   private final Scene.Local<AmbientParticles.Saved> saved = Scene.local(AmbientParticles.Saved::new);
   private AmbientParticles.Saved loaded;

   private void useScene() {
      AmbientParticles.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.particles = this.particles;
            this.loaded.lastType = this.lastType;
            this.loaded.activity = this.activity;
            this.loaded.windX = this.windX;
            this.loaded.windZ = this.windZ;
            this.loaded.moveX = this.moveX;
            this.loaded.moveZ = this.moveZ;
            this.loaded.centreX = this.centreX;
            this.loaded.centreZ = this.centreZ;
         }

         if (s.particles == null) {
            s.particles = new ArrayList();
         }

         this.particles = s.particles;
         this.lastType = s.lastType;
         this.activity = s.activity;
         this.windX = s.windX;
         this.windZ = s.windZ;
         this.moveX = s.moveX;
         this.moveZ = s.moveZ;
         this.centreX = s.centreX;
         this.centreZ = s.centreZ;
         this.loaded = s;
      }
   }

   @Override
   public Play preview() {
      return new Plays.Over(Plays.pose(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.focus(0.0, 1.4, 0.4, 5.2F);
         }
      };
   }

   private static boolean onStage() {
      return Scene.preview();
   }

   private static double stageFloor() {
      return Scene.current().floorY;
   }

   private float reach() {
      return onStage() ? Math.min(this.radius.f(), 7.0F) : this.radius.f();
   }

   public AmbientParticles() {
      super("particles", Category.AMBIENCE, "particles");
   }

   @Override
   public String suffix() {
      return this.type.modeName(this.type.get());
   }

   @Override
   public void onDisable() {
      this.useScene();
      this.particles.clear();
      this.activity = 0.0F;
   }

   @Override
   public void onProfileChanged() {
      this.useScene();
      this.particles.clear();
      this.activity = this.activityTarget();
      this.lastType = this.type.get();
   }

   public static boolean hidesVanillaSnow() {
      AmbientParticles p = Wifi.modules() == null ? null : Wifi.modules().get(AmbientParticles.class);
      return p != null && p.isEnabled() && p.type.is("snow") && p.hideVanillaSnow.on();
   }

   private int kind() {
      return Math.max(0, this.type.index());
   }

   private static boolean falls(int kind) {
      return kind == 2 || kind == 3 || kind == 4 || kind == 28 || kind == 34 || kind == 40 || kind == 41;
   }

   private static boolean emissive(int kind) {
      return kind == 0
         || kind == 5
         || kind == 6
         || kind == 7
         || kind == 10
         || kind == 11
         || kind == 12
         || kind == 13
         || kind == 43
         || kind >= 14 && kind < 39 && kind != 26 && kind != 28 && kind != 34 && kind != 36 && kind != 38;
   }

   public boolean additive() {
      int k = this.kind();
      return k != 2 && k != 3 && k != 4 && k != 8 && k != 9 && k != 10 && k != 26 && k != 28 && k != 34 && k != 36 && k != 37 && k != 38 && (k < 39 || k == 43);
   }

   public boolean hasParticles() {
      this.useScene();
      return this.type.get().equals(this.lastType) && !this.particles.isEmpty();
   }

   private float activityTarget() {
      if (onStage()) {
         return 1.0F;
      }

      return switch ((String)this.when.get()) {
         case "night" -> SkyState.night();
         case "day" -> 1.0F - SkyState.night();
         case "rain" -> mc.world == null ? 0.0F : mc.world.getRainGradient(1.0F);
         default -> 1.0F;
      };
   }

   @Override
   public void onTick() {
      this.useScene();
      ClientWorld world = mc.world;
      if (world != null && mc.player != null && mc.gameRenderer != null) {
         boolean stage = onStage();
         PlayerEntity me = (PlayerEntity)(stage ? Stage.self() : mc.player);
         if (me != null) {
            if (!this.type.get().equals(this.lastType)) {
               this.particles.clear();
               this.lastType = this.type.get();
            }

            int kind = this.kind();
            float act = this.activityTarget();
            this.activity = this.activity + (act - this.activity) * 0.06F;
            Vec3d cam = stage ? WorldDraw.camera() : Mc.camPos();
            float r = this.reach();
            Vec3d vel = me.getVehicle() != null ? me.getVehicle().getVelocity() : me.getVelocity();
            this.moveX = this.moveX + (vel.x * 20.0 - this.moveX) * 0.3;
            this.moveZ = this.moveZ + (vel.z * 20.0 - this.moveZ) * 0.3;
            double speed = Math.sqrt(this.moveX * this.moveX + this.moveZ * this.moveZ);
            double lead = kind == 13 ? 0.0 : Math.min(speed * 1.4, r * 0.75);
            this.centreX = cam.x + (speed > 0.01 ? this.moveX / speed * lead : 0.0);
            this.centreZ = cam.z + (speed > 0.01 ? this.moveZ / speed * lead : 0.0);
            boolean high = kind == 11 || kind == 18 || kind == 35 || kind == 38;
            double fadeDy = high ? 70.0 : 24.0;
            double killDy = high ? 90.0 : 48.0;

            for (int i = this.particles.size() - 1; i >= 0; i--) {
               AmbientParticles.P p = (AmbientParticles.P)this.particles.get(i);
               double dx = p.x - this.centreX;
               double dz = p.z - this.centreZ;
               double dy = p.y - cam.y;
               double h2 = dx * dx + dz * dz;
               if (!(h2 > r * r * 4.0) && !(Math.abs(dy) > killDy)) {
                  if (h2 > r * r * 1.6 || Math.abs(dy) > fadeDy) {
                     p.life = Math.min(p.life, p.age + 0.8F);
                  }

                  this.mut.set(p.x, p.y, p.z);
                  if (!emissive(kind)) {
                     p.lightTarget = this.lightAt(world, this.mut);
                  }

                  if (falls(kind)) {
                     if (!p.landed) {
                        this.land(world, p);
                        if (kind == 40 && p.landed) {
                           p.landedAt = p.age;
                           p.life = p.age + 0.65F;
                        }
                     }
                  } else if (stage ? p.y < stageFloor() : !world.getBlockState(this.mut).getCollisionShape(world, this.mut).isEmpty()) {
                     p.life = Math.min(p.life, p.age + (kind == 9 ? 0.15F : 0.3F));
                  }
               } else {
                  this.removeAt(i);
               }
            }

            float area = stage ? Math.max(0.4F, r * r / (this.radius.f() * this.radius.f())) : 1.0F;
            int target = Math.min(2400, Math.round(BASE_COUNT[kind] * this.amount.f() * this.activity * area));
            boolean prefill = this.particles.size() < target / 2;
            int budget = (prefill ? 90 : 20) + (int)Math.min(60.0, speed * 4.0);
            if (kind != 18 && kind != 35) {
               for (int i = 0; i < budget && this.particles.size() < target; i++) {
                  this.spawn(world, cam, kind, prefill);
               }
            } else {
               float chance = kind == 35 ? 0.06F : 0.045F;
               if (this.particles.size() < target && this.random.nextFloat() < chance * this.amount.f() * this.activity) {
                  this.spawn(world, cam, kind, false);
               }
            }

            if (this.particles.size() > target + 8) {
               int extra = this.particles.size() - target;

               for (int i = 0; i < this.particles.size() && extra > 0; i++) {
                  AmbientParticles.P p = (AmbientParticles.P)this.particles.get(i);
                  if (p.life - p.age > 1.2F) {
                     p.life = p.age + 1.2F;
                     extra--;
                  }
               }
            }
         }
      }
   }

   private void removeAt(int i) {
      int last = this.particles.size() - 1;
      this.particles.set(i, (AmbientParticles.P)this.particles.get(last));
      this.particles.remove(last);
   }

   private float lightAt(ClientWorld world, BlockPos pos) {
      if (onStage()) {
         return 0.85F;
      }

      float sky = world.getLightLevel(LightType.field_9284, pos) / 15.0F;
      float block = world.getLightLevel(LightType.field_9282, pos) / 15.0F;
      float day = 1.0F - SkyState.night() * 0.84F;
      float weather = 1.0F - SkyState.rainGradient * 0.35F;
      return Math.max(0.05F, Math.max(sky * day * weather, block * 0.95F));
   }

   private void land(ClientWorld world, AmbientParticles.P p) {
      if (onStage()) {
         double top = stageFloor();
         if (!(p.y > top + 0.05)) {
            p.y = top + 0.012;
            p.landed = true;
            p.vx = p.vy = p.vz = 0.0F;
            p.life = p.age + (p.size < 0.09F ? 1.4F : 3.2F);
         }
      } else {
         this.mut.set(p.x, p.y, p.z);
         BlockState state = world.getBlockState(this.mut);
         FluidState fluid = state.getFluidState();
         double top = Double.NaN;
         if (!fluid.isEmpty()) {
            top = this.mut.getY() + fluid.getHeight(world, this.mut);
         } else {
            VoxelShape shape = state.getCollisionShape(world, this.mut);
            if (!shape.isEmpty()) {
               top = this.mut.getY() + shape.getMax(Axis.field_11052);
            }
         }

         if (!Double.isNaN(top) && !(p.y > top + 0.05)) {
            p.y = top + 0.012;
            p.landed = true;
            p.vx = p.vy = p.vz = 0.0F;
            p.life = p.age + (p.size < 0.09F ? 1.4F : 3.2F);
         }
      }
   }

   private boolean free(ClientWorld world, double x, double y, double z) {
      if (onStage()) {
         return y > stageFloor();
      }

      this.mut.set(x, y, z);
      BlockState s = world.getBlockState(this.mut);
      return s.getCollisionShape(world, this.mut).isEmpty() && s.getFluidState().isEmpty();
   }

   private double groundAt(ClientWorld world, double x, double camY, double z) {
      if (onStage()) {
         return stageFloor();
      }

      int top = MathHelper.floor(camY) + 4;

      for (int y = top; y > top - 16; y--) {
         this.mut.set(x, y, z);
         BlockState s = world.getBlockState(this.mut);
         if (s.getCollisionShape(world, this.mut).isEmpty() && s.getFluidState().isEmpty()) {
            this.mut.set(x, y - 1, z);
            BlockState below = world.getBlockState(this.mut);
            if (!below.getCollisionShape(world, this.mut).isEmpty()) {
               return y;
            }
         }
      }

      return Double.NaN;
   }

   private void spawn(ClientWorld world, Vec3d cam, int kind, boolean prefill) {
      float r = this.reach();
      double speed = Math.sqrt(this.moveX * this.moveX + this.moveZ * this.moveZ);
      double ang = this.random.nextDouble() * Math.PI * 2.0;
      if (speed > 2.0 && this.random.nextFloat() < 0.65F) {
         ang = Math.atan2(this.moveZ, this.moveX) + (this.random.nextDouble() - 0.5) * 2.4;
      }

      double ox = kind == 13 ? cam.x : this.centreX;
      double oz = kind == 13 ? cam.z : this.centreZ;
      double dist = Math.sqrt(this.random.nextDouble());
      AmbientParticles.P p = new AmbientParticles.P();
      p.seed = this.random.nextFloat() * 1000.0F;
      double x;
      double y;
      double z;
      switch (kind) {
         case 0:
         case 5:
         case 8:
         case 9:
         case 11:
         case 20:
         case 31:
         case 33:
         case 38:
         case 39:
            double spread = kind == 9 ? 0.6 : 1.0;
            x = ox + Math.cos(ang) * dist * r * spread;
            z = oz + Math.sin(ang) * dist * r * spread;
            double ground = this.groundAt(world, x, cam.y, z);
            if (Double.isNaN(ground)) {
               return;
            }
            y = switch (kind) {
               case 0 -> ground + 0.3 + this.random.nextDouble() * 2.0;
               case 8 -> ground + 0.4 + this.random.nextDouble() * 1.8;
               case 9 -> ground + 0.2 + this.random.nextDouble() * (prefill ? 3.5 : 1.2);
               case 11 -> ground + 0.3 + this.random.nextDouble() * (prefill ? 28.0 : 1.0);
               case 20 -> ground + 0.35 + this.random.nextDouble() * 1.4;
               case 31 -> ground + 0.05 + this.random.nextDouble() * (prefill ? 3.5 : 0.5);
               case 33 -> ground + 0.6 + this.random.nextDouble() * 2.2;
               case 38 -> ground + 0.3 + this.random.nextDouble() * (prefill ? 22.0 : 1.0);
               case 39 -> ground + 0.55 + this.random.nextDouble() * 1.5;
               default -> ground + 0.05 + this.random.nextDouble() * (prefill ? 6.0 : 1.2);
            };
            p.homeY = (float)y;
            if (kind == 11 || kind == 38) {
               this.mut.set(x, y, z);
               if (!onStage() && !world.isSkyVisible(this.mut)) {
                  return;
               }
            }
            break;
         case 1:
            x = ox + Math.cos(ang) * dist * r * 0.5;
            z = oz + Math.sin(ang) * dist * r * 0.5;
            y = cam.y - 2.5 + this.random.nextDouble() * 5.5;
            break;
         case 2:
         case 3:
         case 4:
         case 28:
         case 34:
         default:
            x = ox + Math.cos(ang) * dist * r - this.windX * 3.0;
            z = oz + Math.sin(ang) * dist * r - this.windZ * 3.0;
            y = prefill ? cam.y - 4.0 + this.random.nextDouble() * 18.0 : cam.y + 9.0 + this.random.nextDouble() * 6.0;
            this.mut.set(x, y, z);
            if (!onStage() && !world.isSkyVisible(this.mut)) {
               return;
            }
            break;
         case 6:
            x = ox + Math.cos(ang) * dist * r;
            z = oz + Math.sin(ang) * dist * r;
            y = cam.y - 4.0 + this.random.nextDouble() * 9.0;
            break;
         case 7:
            x = ox + Math.cos(ang) * dist * r * 0.7;
            z = oz + Math.sin(ang) * dist * r * 0.7;
            y = cam.y - 2.0 + this.random.nextDouble() * 5.0;
            break;
         case 10:
            x = ox + Math.cos(ang) * dist * r * 0.6;
            z = oz + Math.sin(ang) * dist * r * 0.6;
            y = cam.y - 1.5 + this.random.nextDouble() * 3.5;
            break;
         case 12:
            x = ox + Math.cos(ang) * dist * r * 0.85;
            z = oz + Math.sin(ang) * dist * r * 0.85;
            y = cam.y - 2.5 + this.random.nextDouble() * 7.0;
            break;
         case 13:
            double d = 2.0 + this.random.nextDouble() * 6.0;
            x = ox + Math.cos(ang) * d;
            z = oz + Math.sin(ang) * d;
            y = cam.y - 1.5 + this.random.nextDouble() * 3.0;
            break;
         case 14:
         case 15:
         case 24:
            x = ox + Math.cos(ang) * dist * r * 0.75;
            z = oz + Math.sin(ang) * dist * r * 0.75;
            y = cam.y - 1.8 + this.random.nextDouble() * 5.5;
            break;
         case 16:
         case 21:
         case 29:
         case 30:
         case 32:
         case 37:
            x = ox + Math.cos(ang) * dist * r * 0.9;
            z = oz + Math.sin(ang) * dist * r * 0.9;
            y = cam.y - 1.5 + this.random.nextDouble() * 7.0;
            break;
         case 17:
            x = ox + Math.cos(ang) * dist * r * 0.65;
            z = oz + Math.sin(ang) * dist * r * 0.65;
            y = cam.y - 1.5 + this.random.nextDouble() * 6.0;
            break;
         case 18:
            boolean stagex = onStage();
            x = cam.x + (this.random.nextDouble() - 0.5) * r * (stagex ? 1.6 : 3.0);
            z = cam.z + (this.random.nextDouble() - 0.5) * r * (stagex ? 1.6 : 3.0);
            y = stagex ? cam.y + 2.0 + this.random.nextDouble() * 2.5 : cam.y + 16.0 + this.random.nextDouble() * 18.0;
            this.mut.set(x, y, z);
            if (!onStage() && !world.isSkyVisible(this.mut)) {
               return;
            }
            break;
         case 19:
            x = ox + Math.cos(ang) * dist * r;
            z = oz + Math.sin(ang) * dist * r;
            y = cam.y - 1.5 + this.random.nextDouble() * 11.0;
            break;
         case 22:
         case 25:
            x = ox + Math.cos(ang) * dist * r * 0.65;
            z = oz + Math.sin(ang) * dist * r * 0.65;
            y = cam.y - 1.5 + this.random.nextDouble() * 4.5;
            break;
         case 23:
            x = ox + Math.cos(ang) * dist * r * 0.7;
            z = oz + Math.sin(ang) * dist * r * 0.7;
            y = prefill ? cam.y - 2.0 + this.random.nextDouble() * 9.0 : cam.y + 3.0 + this.random.nextDouble() * 4.5;
            break;
         case 26:
            x = ox + Math.cos(ang) * dist * r - this.windX * 2.0;
            z = oz + Math.sin(ang) * dist * r - this.windZ * 2.0;
            y = cam.y - 1.5 + this.random.nextDouble() * (prefill ? 7.0 : 5.0);
            break;
         case 27:
            x = ox + Math.cos(ang) * dist * r * 0.8;
            z = oz + Math.sin(ang) * dist * r * 0.8;
            y = cam.y - 1.0 + this.random.nextDouble() * 6.0;
            break;
         case 35:
            boolean stage = onStage();
            x = cam.x + (this.random.nextDouble() - 0.5) * r * (stage ? 1.4 : 2.6);
            z = cam.z + (this.random.nextDouble() - 0.5) * r * (stage ? 1.4 : 2.6);
            y = stage ? cam.y + 1.6 + this.random.nextDouble() * 1.8 : cam.y + 12.0 + this.random.nextDouble() * 10.0;
            this.mut.set(x, y, z);
            if (!onStage() && !world.isSkyVisible(this.mut)) {
               return;
            }
            break;
         case 36:
            x = ox + Math.cos(ang) * dist * r * 0.85;
            z = oz + Math.sin(ang) * dist * r * 0.85;
            y = cam.y + 0.5 + this.random.nextDouble() * 6.0;
            p.homeY = (float)y;
            break;
         case 40:
         case 41:
            x = ox + Math.cos(ang) * dist * r - this.windX * 2.0;
            z = oz + Math.sin(ang) * dist * r - this.windZ * 2.0;
            y = prefill ? cam.y - 1.0 + this.random.nextDouble() * 8.0 : cam.y + 4.5 + this.random.nextDouble() * 4.0;
            this.mut.set(x, y, z);
            if (!onStage() && !world.isSkyVisible(this.mut)) {
               return;
            }
            break;
         case 42:
         case 43:
            x = ox + Math.cos(ang) * dist * r * 0.78;
            z = oz + Math.sin(ang) * dist * r * 0.78;
            y = cam.y - 1.2 + this.random.nextDouble() * 5.5;
            p.homeY = (float)y;
      }

      if (this.free(world, x, y, z)) {
         p.x = x;
         p.y = y;
         p.z = z;
         float s = this.size.f();
         switch (kind) {
            case 0:
               p.life = 10.0F + this.random.nextFloat() * 12.0F;
               p.size = (0.3F + this.random.nextFloat() * 0.12F) * s;
               p.color = Colors.lerp(-3539121, -8090, this.random.nextFloat());
               break;
            case 1:
               p.life = 6.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.022F + this.random.nextFloat() * 0.024F) * s;
               p.color = -3622;
               p.vx = (this.random.nextFloat() - 0.5F) * 0.1F;
               p.vz = (this.random.nextFloat() - 0.5F) * 0.1F;
               break;
            case 2:
               p.life = 40.0F;
               p.size = (0.035F + this.random.nextFloat() * 0.05F) * s;
               p.color = -657153;
               p.fall = -(0.75F + this.random.nextFloat() * 0.5F);
               break;
            case 3:
               p.life = 40.0F;
               p.size = (0.075F + this.random.nextFloat() * 0.035F) * s;
               p.color = Colors.lerp(-14626, -27966, this.random.nextFloat());
               p.fall = -(0.42F + this.random.nextFloat() * 0.28F);
               this.tumble(p, 1.0F);
               break;
            case 4:
               p.life = 40.0F;
               p.size = (0.11F + this.random.nextFloat() * 0.06F) * s;
               p.color = LEAF_COLORS[this.random.nextInt(LEAF_COLORS.length)];
               p.fall = -(0.55F + this.random.nextFloat() * 0.4F);
               this.tumble(p, 0.7F);
               break;
            case 5:
               p.life = 2.2F + this.random.nextFloat() * 2.3F;
               p.size = (0.035F + this.random.nextFloat() * 0.025F) * s;
               p.color = -19641;
               p.vy = 0.7F + this.random.nextFloat() * 0.8F;
               p.vx = (this.random.nextFloat() - 0.5F) * 0.5F;
               p.vz = (this.random.nextFloat() - 0.5F) * 0.5F;
               break;
            case 6:
               p.life = 8.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.06F + this.random.nextFloat() * 0.06F) * s;
               p.color = Colors.lerp(-11538216, -7947777, this.random.nextFloat());
               p.vy = 0.04F + this.random.nextFloat() * 0.1F;
               break;
            case 7:
            default:
               p.life = 0.7F + this.random.nextFloat() * 0.9F;
               p.size = (0.14F + this.random.nextFloat() * 0.12F) * s;
               p.color = Theme.accent(this.random.nextFloat());
               p.spin = this.random.nextFloat() * 6.28F;
               p.dSpin = (this.random.nextFloat() - 0.5F) * 2.5F;
               break;
            case 8:
               p.life = 25.0F + this.random.nextFloat() * 20.0F;
               p.size = (0.13F + this.random.nextFloat() * 0.06F) * s;
               p.color = BUTTERFLY_COLORS[this.random.nextInt(BUTTERFLY_COLORS.length)];
               p.yaw = this.random.nextFloat() * 6.28F;
               p.dSpin = 16.0F + this.random.nextFloat() * 6.0F;
               break;
            case 9:
               p.life = 7.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.08F + this.random.nextFloat() * 0.12F) * s;
               p.color = -1;
               p.fall = 0.12F + this.random.nextFloat() * 0.18F;
               break;
            case 10:
               p.life = 4.0F + this.random.nextFloat() * 3.0F;
               p.size = (0.09F + this.random.nextFloat() * 0.07F) * s;
               p.color = HEART_COLORS[this.random.nextInt(HEART_COLORS.length)];
               p.fall = 0.25F + this.random.nextFloat() * 0.25F;
               break;
            case 11:
               p.life = 40.0F + this.random.nextFloat() * 20.0F;
               p.size = (0.16F + this.random.nextFloat() * 0.06F) * s;
               p.color = Colors.lerp(-19364, -30150, this.random.nextFloat());
               p.fall = 0.35F + this.random.nextFloat() * 0.25F;
               break;
            case 12: {
               p.life = 6.0F + this.random.nextFloat() * 6.0F;
               float big = this.random.nextFloat() < 0.12F ? 1.7F : 1.0F;
               p.size = (0.02F + this.random.nextFloat() * 0.022F) * big * s;
               p.color = Colors.lerp(-263425, -3554049, this.random.nextFloat() * 0.75F);
               p.vy = 0.02F + this.random.nextFloat() * 0.04F;
               break;
            }
            case 13:
               p.life = 5.0F + this.random.nextFloat() * 5.0F;
               p.size = (0.18F + this.random.nextFloat() * 0.32F) * s;
               p.color = BOKEH_COLORS[this.random.nextInt(BOKEH_COLORS.length)];
               break;
            case 14:
               p.life = 6.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.14F + this.random.nextFloat() * 0.16F) * s;
               p.color = GRID_COLORS[this.random.nextInt(GRID_COLORS.length)];
               p.yaw = this.random.nextFloat() * 6.28F;
               p.pitch = (this.random.nextFloat() - 0.5F) * 1.6F;
               p.dYaw = (this.random.nextFloat() - 0.5F) * 0.9F;
               p.dPitch = (this.random.nextFloat() - 0.5F) * 0.6F;
               p.variant = this.random.nextInt(64);
               break;
            case 15:
               p.life = 6.0F + this.random.nextFloat() * 5.0F;
               p.size = (0.12F + this.random.nextFloat() * 0.14F) * s;
               p.color = HEX_COLORS[this.random.nextInt(HEX_COLORS.length)];
               p.spin = this.random.nextFloat() * 6.28F;
               p.dSpin = (this.random.nextFloat() - 0.5F) * 0.8F;
               p.variant = this.random.nextInt(64);
               break;
            case 16: {
               p.life = 6.0F + this.random.nextFloat() * 7.0F;
               float big = this.random.nextFloat() < 0.15F ? 1.8F : 1.0F;
               p.size = (0.05F + this.random.nextFloat() * 0.06F) * big * s;
               p.color = STAR_COLORS[this.random.nextInt(STAR_COLORS.length)];
               p.spin = this.random.nextFloat() * 6.28F;
               p.dSpin = (this.random.nextFloat() - 0.5F) * 0.7F;
               break;
            }
            case 17:
               p.life = 10.0F + this.random.nextFloat() * 10.0F;
               p.size = (0.035F + this.random.nextFloat() * 0.03F) * s;
               p.color = Colors.lerp(-2234113, -6303489, this.random.nextFloat());
               break;
            case 18:
               p.life = 0.7F + this.random.nextFloat() * 0.7F;
               p.size = (0.05F + this.random.nextFloat() * 0.03F) * s;
               p.color = Colors.lerp(-1, this.random.nextBoolean() ? -4204033 : -7512, this.random.nextFloat());
               double dir = this.random.nextDouble() * Math.PI * 2.0;
               float v = (18.0F + this.random.nextFloat() * 14.0F) * (onStage() ? 0.3F : 1.0F);
               p.vx = (float)Math.cos(dir) * v;
               p.vz = (float)Math.sin(dir) * v;
               p.vy = -v * (0.22F + this.random.nextFloat() * 0.2F);
               break;
            case 19:
               p.sub = this.random.nextFloat() < 0.25F ? 1 : 0;
               if (p.sub == 1) {
                  p.life = 12.0F + this.random.nextFloat() * 10.0F;
                  p.size = (1.3F + this.random.nextFloat() * 1.9F) * s;
                  p.color = NEBULA_COLORS[this.random.nextInt(NEBULA_COLORS.length)];
                  p.variant = this.random.nextInt(200);
                  p.spin = this.random.nextFloat() * 6.28F;
               } else {
                  p.life = 6.0F + this.random.nextFloat() * 8.0F;
                  p.size = (0.018F + this.random.nextFloat() * 0.022F) * s;
                  p.color = Colors.lerp(-1, NEBULA_COLORS[this.random.nextInt(NEBULA_COLORS.length)], 0.25F);
               }
               break;
            case 20:
               p.life = 9.0F + this.random.nextFloat() * 9.0F;
               p.size = (0.16F + this.random.nextFloat() * 0.1F) * s;
               p.color = WILL_COLORS[this.random.nextInt(WILL_COLORS.length)];
               p.variant = this.random.nextInt(100);
               break;
            case 21:
               p.life = 8.0F + this.random.nextFloat() * 8.0F;
               p.size = (0.045F + this.random.nextFloat() * 0.03F) * s;
               p.color = SPIRIT_COLORS[this.random.nextInt(SPIRIT_COLORS.length)];
               p.tail = new float[27];

               for (int i = 0; i < 9; i++) {
                  p.tail[i * 3] = (float)x;
                  p.tail[i * 3 + 1] = (float)y;
                  p.tail[i * 3 + 2] = (float)z;
               }
               break;
            case 22:
               p.life = 6.0F + this.random.nextFloat() * 5.0F;
               p.size = (0.13F + this.random.nextFloat() * 0.1F) * s;
               p.color = RUNE_COLORS[this.random.nextInt(RUNE_COLORS.length)];
               p.variant = this.random.nextInt(250);
               p.spin = this.random.nextFloat() * 6.28F;
               p.dSpin = (this.random.nextFloat() - 0.5F) * 0.5F;
               p.fall = 0.05F + this.random.nextFloat() * 0.07F;
               break;
            case 23:
               p.life = 3.5F + this.random.nextFloat() * 3.0F;
               p.size = (0.05F + this.random.nextFloat() * 0.025F) * s;
               p.color = Colors.lerp(-12845202, -7536720, this.random.nextFloat() * 0.5F);
               p.fall = 1.4F + this.random.nextFloat() * 1.8F;
               p.variant = this.random.nextInt(1000);
               p.homeY = 5 + this.random.nextInt(6);
               break;
            case 24:
               p.life = 2.5F + this.random.nextFloat() * 4.0F;
               p.size = (0.06F + this.random.nextFloat() * 0.08F) * s;
               p.color = GLITCH_COLORS[this.random.nextInt(GLITCH_COLORS.length)];
               p.variant = this.random.nextInt(64);
               p.homeY = 1.5F + this.random.nextFloat() * 3.0F;
               p.spin = 0.1F + this.random.nextFloat() * 0.5F;
               break;
            case 25:
               p.life = 4.0F + this.random.nextFloat() * 3.0F;
               p.size = (0.09F + this.random.nextFloat() * 0.07F) * s;
               p.color = NOTE_COLORS[this.random.nextInt(NOTE_COLORS.length)];
               p.variant = this.random.nextInt(2);
               p.fall = 0.25F + this.random.nextFloat() * 0.25F;
               break;
            case 26:
               p.life = 14.0F + this.random.nextFloat() * 10.0F;
               p.size = (0.08F + this.random.nextFloat() * 0.05F) * s;
               p.color = -329488;
               p.fall = -(0.06F + this.random.nextFloat() * 0.1F);
               p.spin = this.random.nextFloat() * 6.28F;
               break;
            case 27:
               p.life = 12.0F + this.random.nextFloat() * 10.0F;
               p.size = (0.24F + this.random.nextFloat() * 0.2F) * s;
               p.color = JELLY_COLORS[this.random.nextInt(JELLY_COLORS.length)];
               p.variant = this.random.nextInt(100);
               break;
            case 28:
               p.life = 40.0F;
               p.size = (0.08F + this.random.nextFloat() * 0.07F) * s;
               p.color = Colors.lerp(-1, -2691841, this.random.nextFloat());
               p.fall = -(0.32F + this.random.nextFloat() * 0.3F);
               p.variant = this.random.nextInt(100);
               this.tumble(p, 0.45F);
               break;
            case 29:
               p.life = 8.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.09F + this.random.nextFloat() * 0.07F) * s;
               p.color = CRYSTAL_COLORS[this.random.nextInt(CRYSTAL_COLORS.length)];
               p.yaw = this.random.nextFloat() * 6.28F;
               p.dYaw = (0.6F + this.random.nextFloat() * 0.9F) * (this.random.nextBoolean() ? 1.0F : -1.0F);
               p.variant = this.random.nextInt(100);
               break;
            case 30:
               p.life = 6.0F + this.random.nextFloat() * 4.0F;
               p.size = (0.14F + this.random.nextFloat() * 0.08F) * s;
               p.color = PLASMA_COLORS[this.random.nextInt(PLASMA_COLORS.length)];
               p.variant = this.random.nextInt(100);
               break;
            case 31:
               p.life = 3.0F + this.random.nextFloat() * 2.0F;
               p.size = (0.07F + this.random.nextFloat() * 0.05F) * s;
               p.color = Colors.lerp(-11540225, -8734465, this.random.nextFloat());
               p.fall = 0.35F + this.random.nextFloat() * 0.25F;
               p.variant = this.random.nextInt(100);
               break;
            case 32:
               p.life = 10.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.18F + this.random.nextFloat() * 0.14F) * s;
               p.color = GALAXY_COLORS[this.random.nextInt(GALAXY_COLORS.length)];
               p.yaw = this.random.nextFloat() * 6.28F;
               p.pitch = (this.random.nextFloat() - 0.5F) * 2.4F;
               p.dYaw = (this.random.nextFloat() - 0.5F) * 0.4F;
               p.variant = this.random.nextInt(100);
               break;
            case 33:
               p.life = 12.0F + this.random.nextFloat() * 8.0F;
               p.size = (0.05F + this.random.nextFloat() * 0.02F) * s;
               p.color = FAIRY_COLORS[this.random.nextInt(FAIRY_COLORS.length)];
               p.variant = this.random.nextInt(100);
               p.tail = new float[27];

               for (int i = 0; i < 9; i++) {
                  p.tail[i * 3] = (float)x;
                  p.tail[i * 3 + 1] = (float)y;
                  p.tail[i * 3 + 2] = (float)z;
               }
               break;
            case 34:
               p.life = 40.0F;
               p.size = (0.04F + this.random.nextFloat() * 0.03F) * s;
               p.color = CONFETTI_COLORS[this.random.nextInt(CONFETTI_COLORS.length)];
               p.fall = -(0.5F + this.random.nextFloat() * 0.4F);
               p.variant = this.random.nextInt(100);
               this.tumble(p, 1.8F);
               break;
            case 35:
               p.homeY = 0.55F + this.random.nextFloat() * 0.25F;
               p.life = p.homeY + 1.8F + this.random.nextFloat() * 0.6F;
               p.fall = onStage() ? 1.6F : 7.0F + this.random.nextFloat() * 3.0F;
               p.size = 0.05F * (onStage() ? 0.6F : 1.0F) * s;
               p.color = FIREWORK_COLORS[this.random.nextInt(FIREWORK_COLORS.length)];
               p.sub = this.random.nextFloat() < 0.5F ? FIREWORK_COLORS[this.random.nextInt(FIREWORK_COLORS.length)] : 0;
               p.variant = this.random.nextInt(10000);
               break;
            case 36:
               p.life = 10.0F + this.random.nextFloat() * 8.0F;
               p.size = (0.12F + this.random.nextFloat() * 0.06F) * s;
               p.color = -14015952;
               p.variant = this.random.nextInt(100);
               break;
            case 37:
               p.life = 10.0F + this.random.nextFloat() * 6.0F;
               p.size = (0.22F + this.random.nextFloat() * 0.1F) * s;
               p.color = GHOST_COLORS[this.random.nextInt(GHOST_COLORS.length)];
               p.variant = this.random.nextInt(100);
               p.homeY = (float)y;
               break;
            case 38:
               p.life = 30.0F + this.random.nextFloat() * 20.0F;
               p.size = (0.18F + this.random.nextFloat() * 0.08F) * s;
               p.color = BALLOON_COLORS[this.random.nextInt(BALLOON_COLORS.length)];
               p.fall = 0.5F + this.random.nextFloat() * 0.4F;
               p.variant = this.random.nextInt(100);
               break;
            case 39:
               p.life = 10.0F + this.random.nextFloat() * 7.0F;
               p.size = (0.19F + this.random.nextFloat() * 0.09F) * s;
               p.color = Colors.lerp(-11803482, -12998675, this.random.nextFloat());
               p.variant = this.random.nextInt(100);
               break;
            case 40:
               p.life = 10.0F + this.random.nextFloat() * 4.0F;
               p.size = (0.055F + this.random.nextFloat() * 0.035F) * s;
               p.color = Colors.lerp(-9246473, -3822337, this.random.nextFloat());
               p.fall = -(1.5F + this.random.nextFloat() * 1.5F);
               p.variant = this.random.nextInt(100);
               break;
            case 41:
               p.life = 26.0F;
               p.size = (0.13F + this.random.nextFloat() * 0.085F) * s;
               p.color = Colors.lerp(-602296, -2388191, this.random.nextFloat());
               p.fall = -(0.38F + this.random.nextFloat() * 0.45F);
               this.tumble(p, 0.72F);
               break;
            case 42:
               p.life = 13.0F + this.random.nextFloat() * 9.0F;
               p.size = (0.25F + this.random.nextFloat() * 0.09F) * s;
               p.color = Colors.lerp(-7221, -3545862, this.random.nextFloat());
               p.variant = this.random.nextInt(100);
               break;
            case 43:
               p.life = 5.0F + this.random.nextFloat() * 5.0F;
               p.size = (0.13F + this.random.nextFloat() * 0.1F) * s;
               p.color = Colors.lerp(-8197904, -20512, this.random.nextFloat());
               p.variant = this.random.nextInt(100);
               this.tumble(p, 0.25F);
         }

         if (this.customColor.on() && kind != 9) {
            int c = this.color.color(this.random.nextFloat());
            p.color = Colors.brightness(c | 0xFF000000, 0.88F + this.random.nextFloat() * 0.24F);
         }

         if (!emissive(kind)) {
            this.mut.set(x, y, z);
            p.light = p.lightTarget = this.lightAt(world, this.mut);
         }

         this.particles.add(p);
      }
   }

   private void tumble(AmbientParticles.P p, float k) {
      p.yaw = this.random.nextFloat() * 6.28F;
      p.pitch = this.random.nextFloat() * 6.28F;
      p.roll = this.random.nextFloat() * 6.28F;
      p.dYaw = (this.random.nextFloat() - 0.5F) * 3.0F * k;
      p.dPitch = (1.5F + this.random.nextFloat() * 2.5F) * (this.random.nextBoolean() ? 1.0F : -1.0F) * k;
      p.dRoll = (this.random.nextFloat() - 0.5F) * 4.0F * k;
   }

   public void emit(BufferBuilder bb) {
      if (mc.world != null && mc.gameRenderer != null) {
         this.useScene();
         int kind = this.kind();
         float dt = Scene.paused() ? 0.0F : Frame.delta();
         float sim = dt * this.speed.f();
         double now = Frame.time();
         float t = (float)(now % 3600.0);
         float w = this.wind.f();
         double wa = 0.7 + Math.sin(now * 0.031) * 0.6;
         float gust = (float)(0.65 + 0.35 * Math.sin(now * 0.41) * Math.sin(now * 0.173 + 1.3));
         this.windX = (float)Math.cos(wa) * w * gust * 2.0F;
         this.windZ = (float)Math.sin(wa) * w * gust * 2.0F;
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         Vector3f right = WorldDraw.right();
         Vector3f up = WorldDraw.up();
         float lightK = 1.0F - (float)Math.exp(-6.0F * dt);

         for (int i = this.particles.size() - 1; i >= 0; i--) {
            AmbientParticles.P p = (AmbientParticles.P)this.particles.get(i);
            p.age += dt;
            if (p.age >= p.life) {
               this.removeAt(i);
            } else {
               p.light = p.light + (p.lightTarget - p.light) * lightK;
               if (!p.landed) {
                  this.move(p, kind, sim, t);
               }

               double dx = p.x - cam.x;
               double dy = p.y - cam.y;
               double dz = p.z - cam.z;
               p.dist2 = (float)(dx * dx + dy * dy + dz * dz);
            }
         }

         if (!this.additive()) {
            this.particles.sort((axx, b) -> Float.compare(b.dist2, axx.dist2));
         }

         float gl = this.glow.f();
         float act = Math.min(1.0F, this.activity * 1.15F);

         for (AmbientParticles.P p : this.particles) {
            float x = (float)(p.x - cam.x);
            float y = (float)(p.y - cam.y);
            float z = (float)(p.z - cam.z);

            float fadeIn = switch (kind) {
               case 0, 11, 13, 17, 27 -> 1.6F;
               default -> 1.2F;
               case 2, 3, 4, 9, 10, 25, 28 -> 0.6F;
               case 5, 23 -> 0.25F;
               case 14, 15, 21 -> 0.8F;
               case 18, 24 -> 0.08F;
               case 19 -> 3.0F;
               case 29, 30, 32, 33, 36, 37, 38 -> 1.2F;
               case 31 -> 0.5F;
               case 34 -> 0.4F;
               case 35 -> 0.01F;
            };
            float fadeOut = kind == 18 ? 0.3F : (kind == 24 ? 0.15F : (kind == 35 ? 0.01F : (p.landed ? 1.0F : 0.9F)));
            float life = clamp01(Math.min(p.age / fadeIn, (p.life - p.age) / fadeOut)) * act;
            p.alpha = life;
            if (!(life <= 0.004F)) {
               float cr = Colors.red(p.color) / 255.0F;
               float cg = Colors.green(p.color) / 255.0F;
               float cb = Colors.blue(p.color) / 255.0F;
               switch (kind) {
                  case 0: {
                     float pulse = 0.5F + 0.5F * (float)Math.sin(t * (1.1F + p.seed % 1.0F * 0.9F) + p.seed * 3.0F);
                     pulse = pulse * pulse * pulse;
                     float a = life * (0.16F + 0.84F * pulse) * gl;
                     billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 0, pack(a, cr, cg, cb));
                     break;
                  }
                  case 1: {
                     float sun = clamp01((p.light - 0.7F) / 0.3F);
                     float glint = (float)Math.pow(0.5 + 0.5 * Math.sin(t * 2.7 + p.seed * 7.0), 14.0) * sun * 1.6F;
                     float a = life * (0.18F + 0.82F * p.light) * (0.35F + glint) * gl * 0.85F;
                     float k = 0.3F + 0.7F * p.light;
                     float sz = p.size * (1.0F + glint * 0.6F);
                     billboard(bb, x, y, z, sz, sz, 0.0F, right, up, 6, pack(a, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 2: {
                     float k = 0.28F + 0.72F * p.light;
                     float a = life * (0.45F + 0.55F * p.light);
                     billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 1, pack(a, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 3:
                  case 4:
                  default:
                     oriented(bb, p, x, y, z, kind == 3 ? 2 : 3, 0, 0.78F, life, cr, cg, cb);
                     break;
                  case 5: {
                     float heat = clamp01(1.0F - p.age / p.life);
                     int c = heat > 0.5F ? Colors.lerp(-34273, -9846, (heat - 0.5F) * 2.0F) : Colors.lerp(-5757940, -34273, heat * 2.0F);
                     if (this.customColor.on()) {
                        c = Colors.lerp(p.color, -1, heat * 0.35F);
                     }

                     float flicker = 0.72F + 0.28F * (float)Math.sin(t * 23.0F + p.seed * 9.0F);
                     float a = life * flicker * gl;
                     streak(bb, x, y, z, p.vx, p.vy, p.vz, p.size, pack(a, Colors.red(c) / 255.0F, Colors.green(c) / 255.0F, Colors.blue(c) / 255.0F));
                     break;
                  }
                  case 6: {
                     float pulse = 0.6F + 0.4F * (float)Math.sin(t * 1.7F + p.seed * 3.0F);
                     billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 0, pack(life * pulse * gl * 0.75F, cr, cg, cb));
                     break;
                  }
                  case 7: {
                     float env = (float)Math.sin(Math.PI * p.age / p.life);
                     env *= env;
                     float rot = p.spin + p.dSpin * p.age;
                     float sz = p.size * (0.55F + 0.45F * env);
                     billboard(bb, x, y, z, sz, sz, rot, right, up, 4, pack(env * act * gl, cr, cg, cb));
                     break;
                  }
                  case 8:
                     butterfly(bb, p, x, y, z, life, cr, cg, cb, t);
                     break;
                  case 9: {
                     float wob = (float)Math.sin(t * 5.2F + p.seed) * 0.07F;
                     float pop = clamp01((p.age - (p.life - 0.18F)) / 0.18F);
                     float sz = p.size * (1.0F + pop * 0.45F);
                     float k = 0.45F + 0.55F * p.light;
                     float a = life * (1.0F - pop) * 0.95F;
                     billboard(bb, x, y, z, sz * (1.0F + wob), sz * (1.0F - wob), 0.0F, right, up, 8, pack(a, k, k, k));
                     break;
                  }
                  case 10: {
                     float ph = fract(t * 1.1F + p.seed);
                     float beat = (float)(Math.exp(-sq((ph - 0.1F) / 0.05F)) + 0.6 * Math.exp(-sq((ph - 0.28F) / 0.05F)));
                     float sz = p.size * (1.0F + 0.2F * beat);
                     float rot = (float)Math.sin(t * 1.4F + p.seed) * 0.25F;
                     billboard(bb, x, y, z, sz, sz, rot, right, up, 9, pack(life * Math.min(1.0F, gl), cr, cg, cb));
                     break;
                  }
                  case 11:
                     lantern(bb, p, x, y, z, life * gl, cr, cg, cb, t, right);
                     break;
                  case 12: {
                     float rate = 0.55F + fract(p.seed) * 0.5F;
                     float breath = 0.45F + 0.35F * (float)Math.sin(t * rate + p.seed * 2.0F);
                     float glint = (float)Math.pow(0.5 + 0.5 * Math.sin(t * 1.9F + p.seed * 5.1F), 24.0);
                     float a = life * gl * (breath * 0.8F + glint * 0.9F);
                     billboard(bb, x, y, z, p.size * 6.0F, p.size * 6.0F, 0.0F, right, up, 0, pack(a * 0.2F, cr, cg, cb));
                     float core = p.size * (1.0F + glint * 0.8F);
                     billboard(bb, x, y, z, core, core, 0.0F, right, up, 6, pack(Math.min(1.0F, a * 1.1F), cr, cg, cb));
                     break;
                  }
                  case 13: {
                     float tw = 0.7F + 0.3F * (float)Math.sin(t * 0.9F + p.seed);
                     billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 12, pack(life * tw * gl * 0.55F, cr, cg, cb));
                     break;
                  }
                  case 14: {
                     float flick = (float)Math.sin(t * 29.0F + p.seed * 7.0F) > 0.96F ? 0.25F : 1.0F;
                     float a = life * gl * flick * (0.75F + 0.25F * (float)Math.sin(t * 1.3F + p.seed));
                     plane(bb, x, y, z, p.size, p.yaw, p.pitch, 13, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 15: {
                     float a = life * gl * (0.7F + 0.3F * (float)Math.sin(t * 0.9F + p.seed * 2.0F));
                     billboard(bb, x, y, z, p.size, p.size, p.spin + p.dSpin * p.age, right, up, 14, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 16: {
                     float rate = 0.8F + fract(p.seed * 0.37F) * 1.4F;
                     float tw = 0.55F + 0.45F * (float)Math.sin(t * rate + p.seed * 3.0F);
                     float glint = (float)Math.pow(0.5 + 0.5 * Math.sin(t * 1.3F + p.seed * 5.7F), 30.0);
                     float a = life * gl * tw;
                     float rot = p.spin + p.dSpin * p.age;
                     billboard(bb, x, y, z, p.size, p.size, rot, right, up, 15, 0, pack(a, cr, cg, cb));
                     if (glint > 0.02F) {
                        float g = p.size * (1.6F + glint * 1.4F);
                        billboard(bb, x, y, z, g, g, rot * 0.5F, right, up, 4, 0, pack(life * gl * glint, cr, cg, cb));
                     }
                     break;
                  }
                  case 17: {
                     float tw = 0.75F + 0.25F * (float)Math.sin(t * 1.5F + p.seed * 3.0F);
                     float a = life * gl * tw;
                     billboard(bb, x, y, z, p.size * 4.0F, p.size * 4.0F, 0.0F, right, up, 0, 0, pack(a * 0.25F, cr, cg, cb));
                     billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 6, 0, pack(Math.min(1.0F, a * 1.2F), cr, cg, cb));
                     break;
                  }
                  case 18:
                     float speedNow = (float)Math.sqrt(p.vx * p.vx + p.vy * p.vy + p.vz * p.vz);
                     if (!(speedNow < 0.001F)) {
                        float len = Math.min(6.0F, speedNow * 0.2F);
                        float dx = p.vx / speedNow;
                        float dy = p.vy / speedNow;
                        float dz = p.vz / speedNow;
                        float ax = life * gl;
                        line(bb, x - dx * len, y - dy * len, z - dz * len, x, y, z, p.size, 5, pack(ax * 0.9F, cr, cg, cb));
                        billboard(bb, x, y, z, p.size * 5.0F, p.size * 5.0F, t * 2.0F, right, up, 4, 0, pack(ax, cr, cg, cb));
                        billboard(bb, x, y, z, p.size * 7.0F, p.size * 7.0F, 0.0F, right, up, 0, 0, pack(ax * 0.35F, cr, cg, cb));
                     }
                     break;
                  case 19:
                     if (p.sub == 1) {
                        float ax = life * gl * 0.55F;
                        billboard(bb, x, y, z, p.size, p.size, p.spin + t * 0.01F, right, up, 24, p.variant, pack(ax, cr, cg, cb));
                     } else {
                        float twx = (float)Math.pow(0.5 + 0.5 * Math.sin(t * (1.5F + fract(p.seed) * 2.0F) + p.seed * 4.0F), 3.0);
                        float ax = life * gl * (0.25F + 0.75F * twx);
                        billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 6, 0, pack(ax, cr, cg, cb));
                     }
                     break;
                  case 20: {
                     float flick = 0.8F + 0.2F * (float)(Math.sin(t * 11.0 + p.seed * 5.0) * Math.sin(t * 7.0 + p.seed));
                     float a = life * gl * flick;
                     upright(bb, x, y - p.size * 0.6F, z, p.size * 3.2F, p.size * 2.2F, right, 0, 0, pack(a * 0.22F, cr, cg, cb));
                     upright(bb, x, y, z, p.size * 0.75F, p.size, right, 16, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 21:
                     spirit(bb, p, x, y, z, cam, life * gl, cr, cg, cb, right, up);
                     break;
                  case 22: {
                     float pulse = 0.7F + 0.3F * (float)Math.sin(t * 1.6F + p.seed * 2.0F);
                     float a = life * gl * pulse;
                     billboard(bb, x, y, z, p.size * 2.2F, p.size * 2.2F, 0.0F, right, up, 0, 0, pack(a * 0.18F, cr, cg, cb));
                     billboard(bb, x, y, z, p.size, p.size, p.spin + p.dSpin * p.age, right, up, 18, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 23:
                     code(bb, p, x, y, z, life * gl, cr, cg, cb, t, right);
                     break;
                  case 24: {
                     float a = life * gl;
                     billboard(bb, x, y, z, p.size * p.homeY, p.size, 0.0F, right, up, 20, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 25: {
                     float rot = (float)Math.sin(t * 1.3F + p.seed) * 0.3F;
                     float sz = p.size * (1.0F + 0.08F * (float)Math.sin(t * 4.0F + p.seed));
                     billboard(bb, x, y, z, sz, sz, rot, right, up, 19, p.variant, pack(life * gl, cr, cg, cb));
                     break;
                  }
                  case 26: {
                     float k = 0.35F + 0.65F * p.light;
                     float rot = (float)Math.sin(t * 0.8F + p.seed) * 0.35F;
                     float a = life * (0.55F + 0.45F * p.light) * 0.95F;
                     billboard(bb, x, y, z, p.size, p.size, rot, right, up, 21, 0, pack(a, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 27: {
                     float rot = (float)Math.sin(t * 0.5F + p.seed) * 0.18F;
                     billboard(bb, x, y, z, p.size, p.size, rot, right, up, 22, p.variant, pack(life * gl * 0.9F, cr, cg, cb));
                     break;
                  }
                  case 28:
                     oriented(bb, p, x, y, z, 23, p.variant, 1.0F, life, cr, cg, cb);
                     break;
                  case 29: {
                     float a = life * gl * (0.8F + 0.2F * (float)Math.sin(t * 1.4F + p.seed));
                     float cw = p.size * 0.6F * (0.35F + 0.65F * Math.abs((float)Math.cos(p.yaw)));
                     billboard(bb, x, y, z, p.size * 2.4F, p.size * 2.4F, 0.0F, right, up, 0, 0, pack(a * 0.18F, cr, cg, cb));
                     upright(bb, x, y, z, cw, p.size, right, 26, p.variant, pack(a, cr, cg, cb));
                     float glint = (float)Math.pow(0.5 + 0.5 * Math.sin(t * 1.1F + p.seed * 3.0F), 40.0);
                     if (glint > 0.02F) {
                        billboard(bb, x, y + p.size * 0.5F, z, p.size * 1.3F, p.size * 1.3F, t, right, up, 4, 0, pack(life * gl * glint, 1.0F, 1.0F, 1.0F));
                     }
                     break;
                  }
                  case 30: {
                     float a = life * gl * (0.85F + 0.15F * (float)Math.sin(t * 17.0F + p.seed));
                     billboard(bb, x, y, z, p.size * 3.0F, p.size * 3.0F, 0.0F, right, up, 0, 0, pack(a * 0.22F, cr, cg, cb));
                     billboard(bb, x, y, z, p.size, p.size, t * 0.5F + p.seed, right, up, 27, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 31: {
                     float flick = 0.8F + 0.2F * (float)(Math.sin(t * 13.0 + p.seed * 5.0) * Math.sin(t * 9.0 + p.seed));
                     float a = life * gl * flick;
                     upright(bb, x, y - p.size * 0.4F, z, p.size * 2.6F, p.size * 1.8F, right, 0, 0, pack(a * 0.25F, cr, cg, cb));
                     upright(bb, x, y, z, p.size * 0.7F, p.size, right, 16, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 32: {
                     float a = life * gl * 0.9F;
                     billboard(bb, x, y, z, p.size * 0.5F, p.size * 0.5F, 0.0F, right, up, 0, 0, pack(a * 0.3F, cr, cg, cb));
                     plane(bb, x, y, z, p.size, p.yaw, p.pitch, 28, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 33:
                     fairy(bb, p, x, y, z, cam, life * gl, cr, cg, cb, t, right, up);
                     break;
                  case 34:
                     oriented(bb, p, x, y, z, 30, p.variant, 0.55F, life, cr, cg, cb);
                     break;
                  case 35:
                     this.firework(bb, p, x, y, z, gl * act, t, right, up);
                     break;
                  case 36: {
                     float k = 0.55F + 0.45F * p.light;
                     float a = life * 0.95F;
                     billboard(
                        bb,
                        x,
                        y,
                        z,
                        p.size * 1.6F,
                        p.size,
                        (float)Math.sin(t * 2.0F + p.seed) * 0.2F,
                        right,
                        up,
                        31,
                        p.variant,
                        pack(a, cr * k, cg * k, cb * k)
                     );
                     break;
                  }
                  case 37: {
                     float a = life * Math.min(1.0F, gl) * (0.7F + 0.15F * (float)Math.sin(t * 0.9F + p.seed));
                     float rot = (float)Math.sin(t * 0.8F + p.seed) * 0.15F;
                     billboard(bb, x, y, z, p.size, p.size, rot, right, up, 32, p.variant, pack(a, cr, cg, cb));
                     break;
                  }
                  case 38: {
                     float k = 0.55F + 0.45F * p.light;
                     upright(bb, x, y, z, p.size, p.size * 1.9F, right, 33, p.variant, pack(life, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 39: {
                     float tilt = p.vx * 0.19F + (float)Math.sin(t * 2.4F + p.seed) * 0.16F;
                     float k = 0.42F + 0.58F * p.light;
                     billboard(bb, x, y, z, p.size * 1.25F, p.size, tilt, right, up, 34, p.variant, pack(life, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 40: {
                     float k = 0.45F + 0.55F * p.light;
                     if (p.landed) {
                        float impact = clamp01((p.age - p.landedAt) / 0.65F);
                        float spread = p.size * (1.0F + 3.3F * impact);
                        quad(
                           bb,
                           x,
                           y,
                           z,
                           spread,
                           0.0F,
                           0.0F,
                           0.0F,
                           0.0F,
                           spread,
                           38,
                           p.variant + 100,
                           pack(act * (1.0F - impact) * 0.65F, cr * k, cg * k, cb * k)
                        );
                     } else {
                        upright(bb, x, y, z, p.size, p.size * 2.65F, right, 35, p.variant, pack(life * Math.min(1.2F, gl), cr * k, cg * k, cb * k));
                     }
                     break;
                  }
                  case 41:
                     oriented(bb, p, x, y, z, 36, 0, 1.07F, life, cr, cg, cb);
                     break;
                  case 42: {
                     float tilt = (float)Math.sin(t * 1.15F + p.seed) * 0.23F;
                     float k = 0.48F + p.light * 0.52F;
                     billboard(bb, x, y, z, p.size * 1.35F, p.size, tilt, right, up, 37, p.variant, pack(life, cr * k, cg * k, cb * k));
                     break;
                  }
                  case 43: {
                     float pulse = 0.5F + 0.5F * (float)Math.sin(t * 1.8F + p.seed);
                     float width = p.size * (0.83F + 0.3F * pulse);
                     plane(bb, x, y, z, width, p.yaw, p.pitch, 38, p.variant, pack(life * gl * (0.37F + 0.36F * pulse), cr, cg, cb));
                  }
               }
            }
         }

         if (kind == 17) {
            this.constellationLines(bb, cam, gl);
         }
      }
   }

   private void move(AmbientParticles.P p, int kind, float dt, float t) {
      float s = p.seed;
      switch (kind) {
         case 0: {
            float tx = (float)(Math.sin(t * 0.9 + s) * 0.5 + Math.sin(t * 0.37 + s * 2.1) * 0.25);
            float ty = (float)(Math.sin(t * 1.1 + s * 1.7) * 0.18) + (p.homeY - (float)p.y) * 0.25F;
            float tz = (float)(Math.cos(t * 0.8 + s * 1.3) * 0.5 + Math.cos(t * 0.29 + s) * 0.25);
            approach(p, tx, ty, tz, dt * 1.2F);
            break;
         }
         case 1:
            approach(
               p,
               (float)Math.sin(t * 0.3 + s) * 0.06F + this.windX * 0.08F,
               (float)Math.sin(t * 0.23 + s * 1.3) * 0.035F - 0.008F,
               (float)Math.cos(t * 0.27 + s * 0.7) * 0.06F + this.windZ * 0.08F,
               dt * 0.8F
            );
            break;
         case 2:
            p.vx = this.windX + (float)Math.sin(t * 1.3 + s) * 0.28F;
            p.vz = this.windZ + (float)Math.cos(t * 1.1 + s * 1.7) * 0.28F;
            p.vy = p.fall;
            break;
         case 3: {
            float sway = (float)Math.sin(t * 1.6 + s);
            p.vx = this.windX * 1.1F + sway * 0.55F * (float)Math.cos(s);
            p.vz = this.windZ * 1.1F + sway * 0.55F * (float)Math.sin(s);
            p.vy = p.fall * (0.7F + 0.3F * Math.abs((float)Math.cos(t * 1.6 + s)));
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt;
            p.roll = p.roll + p.dRoll * dt;
            break;
         }
         case 4:
            float phase = t * 2.2F + s;
            float swing = (float)Math.cos(phase);
            p.vx = this.windX * 1.2F + swing * 0.85F * (float)Math.cos(s);
            p.vz = this.windZ * 1.2F + swing * 0.85F * (float)Math.sin(s);
            p.vy = p.fall * (0.55F + 0.6F * Math.abs((float)Math.sin(phase)));
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt * 0.6F;
            p.roll = (float)Math.sin(phase) * 1.1F + p.dRoll;
            break;
         case 5: {
            float tx = (float)Math.sin(t * 3.1 + s * 5.0) * 0.55F + this.windX * 0.5F;
            float tz = (float)Math.cos(t * 2.7 + s * 3.0) * 0.55F + this.windZ * 0.5F;
            p.vx = p.vx + (tx - p.vx) * Math.min(1.0F, dt * 2.0F);
            p.vz = p.vz + (tz - p.vz) * Math.min(1.0F, dt * 2.0F);
            p.vy = p.vy + (0.25F - p.vy) * Math.min(1.0F, dt * 0.35F);
            break;
         }
         case 6:
            approach(
               p,
               (float)Math.sin(t * 0.4 + s) * 0.12F + this.windX * 0.1F,
               0.05F + (float)Math.sin(t * 0.5 + s) * 0.05F,
               (float)Math.cos(t * 0.35 + s) * 0.12F + this.windZ * 0.1F,
               dt
            );
            break;
         case 7:
            approach(p, (float)Math.sin(t + s) * 0.04F, 0.03F, (float)Math.cos(t + s) * 0.04F, dt);
            break;
         case 8: {
            float tx = (float)(Math.sin(t * 0.7 + s) * 0.9 + Math.sin(t * 2.3 + s * 1.7) * 0.35);
            float tz = (float)(Math.cos(t * 0.6 + s * 1.3) * 0.9 + Math.cos(t * 2.1 + s * 0.7) * 0.35);
            float ty = (float)Math.sin(t * 3.1 + s) * 0.35F + (p.homeY - (float)p.y) * 0.4F;
            approach(p, tx + this.windX * 0.2F, ty, tz + this.windZ * 0.2F, dt * 2.5F);
            float heading = (float)Math.atan2(p.vz, p.vx);
            float diff = MathHelper.wrapDegrees((float)Math.toDegrees(heading - p.yaw)) * (float) (Math.PI / 180.0);
            p.yaw = p.yaw + diff * Math.min(1.0F, dt * 5.0F);
            p.spin = p.spin + p.dSpin * dt;
            break;
         }
         case 9:
            approach(
               p,
               this.windX * 0.35F + (float)Math.sin(t * 0.8 + s) * 0.08F,
               p.fall + (float)Math.sin(t * 1.3 + s) * 0.05F,
               this.windZ * 0.35F + (float)Math.cos(t * 0.7 + s) * 0.08F,
               dt * 1.5F
            );
            break;
         case 10:
            p.vx = (float)Math.sin(t * 1.4 + s) * 0.25F + this.windX * 0.2F;
            p.vz = (float)Math.cos(t * 1.2 + s) * 0.15F + this.windZ * 0.2F;
            p.vy = p.fall;
            break;
         case 11:
            p.vx = this.windX * 0.5F + (float)Math.sin(t * 0.4 + s) * 0.12F;
            p.vz = this.windZ * 0.5F + (float)Math.cos(t * 0.35 + s) * 0.12F;
            p.vy = p.fall * (0.9F + 0.1F * (float)Math.sin(t * 0.7 + s));
            break;
         case 12: {
            float tx = (float)(Math.sin(t * 0.47 + s) * 0.34 + Math.sin(t * 1.13 + s * 2.3) * 0.16) + this.windX * 0.12F;
            float ty = 0.07F + (float)(Math.sin(t * 0.61 + s * 1.7) * 0.16 + Math.sin(t * 1.37 + s * 0.4) * 0.06);
            float tz = (float)(Math.cos(t * 0.53 + s * 1.3) * 0.34 + Math.cos(t * 1.07 + s * 0.7) * 0.16) + this.windZ * 0.12F;
            approach(p, tx, ty, tz, dt * 1.1F);
            break;
         }
         case 13:
            approach(p, (float)Math.sin(t * 0.2 + s) * 0.06F, (float)Math.sin(t * 0.17 + s) * 0.04F, (float)Math.cos(t * 0.19 + s) * 0.06F, dt);
            break;
         case 14:
            approach(
               p,
               (float)Math.sin(t * 0.25 + s) * 0.06F + this.windX * 0.04F,
               (float)Math.sin(t * 0.4 + s * 1.3) * 0.05F,
               (float)Math.cos(t * 0.22 + s) * 0.06F + this.windZ * 0.04F,
               dt
            );
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt;
            if (Math.abs(p.pitch) > 0.9F) {
               p.dPitch = -Math.abs(p.dPitch) * Math.signum(p.pitch);
            }
            break;
         case 15:
            approach(
               p,
               (float)Math.sin(t * 0.3 + s) * 0.07F + this.windX * 0.05F,
               0.035F + (float)Math.sin(t * 0.5 + s) * 0.03F,
               (float)Math.cos(t * 0.27 + s) * 0.07F + this.windZ * 0.05F,
               dt
            );
            break;
         case 16:
            approach(p, (float)Math.sin(t * 0.2 + s) * 0.05F, (float)Math.sin(t * 0.3 + s * 1.7) * 0.03F, (float)Math.cos(t * 0.18 + s) * 0.05F, dt);
            break;
         case 17:
            approach(p, (float)Math.sin(t * 0.15 + s) * 0.07F, (float)Math.sin(t * 0.21 + s * 1.3) * 0.04F, (float)Math.cos(t * 0.13 + s) * 0.07F, dt * 0.6F);
         case 18:
         default:
            break;
         case 19:
            approach(
               p,
               (float)Math.sin(t * 0.07 + s) * 0.05F + this.windX * 0.03F,
               (float)Math.sin(t * 0.09 + s) * 0.02F,
               (float)Math.cos(t * 0.06 + s) * 0.05F + this.windZ * 0.03F,
               dt * 0.5F
            );
            break;
         case 20: {
            boolean dart = Math.sin(t * 0.33 + s * 2.0) > 0.93;
            float k = dart ? 1.6F : 0.35F;
            float tx = (float)(Math.sin(t * 0.5 + s) * 0.6 + Math.sin(t * 1.3 + s * 1.7) * 0.25) * k;
            float tz = (float)(Math.cos(t * 0.45 + s * 1.3) * 0.6 + Math.cos(t * 1.1 + s) * 0.25) * k;
            float ty = (float)Math.sin(t * 1.2 + s) * 0.12F + (p.homeY - (float)p.y) * 0.4F;
            approach(p, tx, ty, tz, dt * (dart ? 2.5F : 1.2F));
            break;
         }
         case 21: {
            float tx = (float)(Math.sin(t * 0.8 + s) * 0.95 + Math.sin(t * 2.2 + s * 2.3) * 0.4) + this.windX * 0.15F;
            float ty = 0.04F + (float)(Math.sin(t * 0.7 + s * 1.7) * 0.45 + Math.sin(t * 1.9 + s * 0.4) * 0.15);
            float tz = (float)(Math.cos(t * 0.85 + s * 1.3) * 0.95 + Math.cos(t * 2.0 + s * 0.7) * 0.4) + this.windZ * 0.15F;
            approach(p, tx, ty, tz, dt * 1.8F);
            break;
         }
         case 22:
            approach(p, (float)Math.sin(t * 0.3 + s) * 0.05F, p.fall + (float)Math.sin(t * 0.6 + s) * 0.03F, (float)Math.cos(t * 0.28 + s) * 0.05F, dt);
            break;
         case 23:
            p.vx = 0.0F;
            p.vz = 0.0F;
            p.vy = -p.fall;
            break;
         case 24:
            p.vx = p.vy = p.vz = 0.0F;
            p.spin -= dt;
            if (p.spin <= 0.0F) {
               p.spin = 0.08F + this.random.nextFloat() * 0.6F;
               float j = 0.15F + this.random.nextFloat() * 0.45F;
               p.x = p.x + (this.random.nextFloat() - 0.5F) * j;
               p.y = p.y + (this.random.nextFloat() - 0.5F) * j * 0.6F;
               p.z = p.z + (this.random.nextFloat() - 0.5F) * j;
               p.variant = this.random.nextInt(64);
               p.homeY = 1.2F + this.random.nextFloat() * 3.2F;
            }
            break;
         case 25:
            p.vx = (float)Math.sin(t * 1.2 + s) * 0.22F + this.windX * 0.15F;
            p.vz = (float)Math.cos(t * 1.0 + s) * 0.14F + this.windZ * 0.15F;
            p.vy = p.fall;
            break;
         case 26:
            p.vx = this.windX * 0.9F + (float)Math.sin(t * 0.7 + s) * 0.14F;
            p.vz = this.windZ * 0.9F + (float)Math.cos(t * 0.6 + s * 1.3) * 0.14F;
            p.vy = p.fall + (float)(Math.sin(t * 0.45 + s) * 0.1 + Math.sin(t * 1.3 + s * 2.0) * 0.05);
            break;
         case 27:
            float push = (float)Math.max(0.0, Math.sin(t * 1.7 + p.variant * 0.73));
            approach(
               p,
               (float)Math.sin(t * 0.2 + s) * 0.06F + this.windX * 0.03F,
               -0.04F + push * push * 0.32F,
               (float)Math.cos(t * 0.18 + s) * 0.06F + this.windZ * 0.03F,
               dt * 2.0F
            );
            break;
         case 28:
         case 41: {
            double rate = kind == 41 ? 1.8 : 1.1;
            float sway = (float)Math.sin(t * rate + s);
            p.vx = this.windX * 0.8F + sway * 0.3F * (float)Math.cos(s);
            p.vz = this.windZ * 0.8F + sway * 0.3F * (float)Math.sin(s);
            p.vy = p.fall * (0.8F + 0.2F * Math.abs((float)Math.cos(t * rate + s)));
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt;
            p.roll = p.roll + p.dRoll * dt;
            break;
         }
         case 29:
            approach(p, (float)Math.sin(t * 0.25 + s) * 0.05F, (float)Math.sin(t * 0.8 + s) * 0.08F, (float)Math.cos(t * 0.22 + s) * 0.05F, dt);
            p.yaw = p.yaw + p.dYaw * dt;
            break;
         case 30:
            approach(
               p,
               (float)(Math.sin(t * 0.5 + s) * 0.15 + Math.sin(t * 3.1 + s * 2.0) * 0.05),
               (float)Math.sin(t * 0.6 + s * 1.4) * 0.08F,
               (float)(Math.cos(t * 0.45 + s) * 0.15 + Math.cos(t * 2.9 + s) * 0.05),
               dt
            );
            break;
         case 31:
            approach(p, (float)Math.sin(t * 1.7 + s) * 0.08F + this.windX * 0.12F, p.fall, (float)Math.cos(t * 1.5 + s) * 0.08F + this.windZ * 0.12F, dt * 2.0F);
            break;
         case 32:
            approach(p, (float)Math.sin(t * 0.12 + s) * 0.05F, (float)Math.sin(t * 0.17 + s) * 0.03F, (float)Math.cos(t * 0.1 + s) * 0.05F, dt * 0.6F);
            p.yaw = p.yaw + p.dYaw * dt;
            break;
         case 33: {
            float tx = (float)(Math.sin(t * 0.9 + s) * 0.7 + Math.sin(t * 2.6 + s * 2.3) * 0.35) + this.windX * 0.1F;
            float ty = (float)Math.sin(t * 1.3 + s) * 0.3F + (p.homeY - (float)p.y) * 0.5F;
            float tz = (float)(Math.cos(t * 0.85 + s * 1.3) * 0.7 + Math.cos(t * 2.4 + s * 0.7) * 0.35) + this.windZ * 0.1F;
            approach(p, tx, ty, tz, dt * 2.0F);
            break;
         }
         case 34: {
            float sway = (float)Math.sin(t * 2.4 + s);
            p.vx = this.windX + sway * 0.35F * (float)Math.cos(s);
            p.vz = this.windZ + sway * 0.35F * (float)Math.sin(s);
            p.vy = p.fall * (0.75F + 0.25F * Math.abs((float)Math.cos(t * 2.4 + s)));
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt;
            p.roll = p.roll + p.dRoll * dt;
            break;
         }
         case 35:
            p.vx = p.vy = p.vz = 0.0F;
            break;
         case 36: {
            float tx = (float)(Math.sin(t * 1.3 + s) * 1.6 + Math.sin(t * 3.7 + s * 2.0) * 0.8);
            float tz = (float)(Math.cos(t * 1.1 + s * 1.3) * 1.6 + Math.cos(t * 3.3 + s) * 0.8);
            float ty = (float)Math.sin(t * 2.1 + s) * 0.6F + (p.homeY - (float)p.y) * 0.3F;
            approach(p, tx, ty, tz, dt * 3.0F);
            break;
         }
         case 37:
            approach(
               p,
               (float)Math.sin(t * 0.3 + s) * 0.25F + this.windX * 0.05F,
               (p.homeY + (float)Math.sin(t * 1.2 + s) * 0.25F - (float)p.y) * 0.8F,
               (float)Math.cos(t * 0.27 + s) * 0.25F + this.windZ * 0.05F,
               dt
            );
            break;
         case 38:
            p.vx = this.windX * 0.6F + (float)Math.sin(t * 0.5 + s) * 0.1F;
            p.vz = this.windZ * 0.6F + (float)Math.cos(t * 0.45 + s) * 0.1F;
            p.vy = p.fall;
            break;
         case 39: {
            float burst = 0.24F + 1.45F * (float)Math.pow(0.5 + 0.5 * Math.sin(t * 1.8 + s), 4.0);
            float tx = burst * (float)Math.sin(t * 0.79 + s);
            float tz = burst * (float)Math.cos(t * 0.81 + s);
            float ty = (float)Math.sin(t * 3.3 + s) * 0.3F + (p.homeY - (float)p.y) * 0.8F;
            approach(p, tx, ty, tz, dt * 5.0F);
            break;
         }
         case 40:
            p.vx = this.windX * 0.38F;
            p.vz = this.windZ * 0.38F;
            p.vy = p.fall;
            break;
         case 42:
            approach(
               p,
               (float)Math.cos(s) * 0.72F + this.windX * 0.43F,
               (p.homeY + (float)Math.sin(t * 1.4F + s) * 0.42F - (float)p.y) * 0.66F,
               (float)Math.sin(s) * 0.72F + this.windZ * 0.43F,
               dt * 1.8F
            );
            break;
         case 43:
            p.vx = this.windX * 0.3F + (float)Math.cos(t * 0.8F + s) * 0.36F;
            p.vy = 0.13F + (float)Math.sin(t * 1.15F + s) * 0.23F;
            p.vz = this.windZ * 0.3F + (float)Math.sin(t * 0.8F + s) * 0.36F;
            p.yaw = p.yaw + p.dYaw * dt;
            p.pitch = p.pitch + p.dPitch * dt;
      }

      p.x = p.x + p.vx * dt;
      p.y = p.y + p.vy * dt;
      p.z = p.z + p.vz * dt;
      if (p.tail != null) {
         p.tailTimer -= dt;
         if (p.tailTimer <= 0.0F) {
            p.tailTimer = 0.075F;
            System.arraycopy(p.tail, 0, p.tail, 3, p.tail.length - 3);
         }

         p.tail[0] = (float)p.x;
         p.tail[1] = (float)p.y;
         p.tail[2] = (float)p.z;
      }
   }

   private static void approach(AmbientParticles.P p, float tx, float ty, float tz, float k) {
      k = Math.min(1.0F, k);
      p.vx = p.vx + (tx - p.vx) * k;
      p.vy = p.vy + (ty - p.vy) * k;
      p.vz = p.vz + (tz - p.vz) * k;
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float fract(float v) {
      return v - (float)Math.floor(v);
   }

   private static float sq(float v) {
      return v * v;
   }

   private static int pack(float a, float r, float g, float b) {
      return Colors.argb(clamp01(a), clamp01(r), clamp01(g), clamp01(b));
   }

   private static void quad(BufferBuilder bb, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int shape, int color) {
      quad(bb, x, y, z, ax, ay, az, bx, by, bz, shape, 0, color);
   }

   private static void quad(
      BufferBuilder bb, float x, float y, float z, float ax, float ay, float az, float bx, float by, float bz, int shape, int variant, int color
   ) {
      float u0 = shape * 2.0F;
      float u1 = shape * 2.0F + 1.0F;
      float v0 = variant * 2.0F;
      float v1 = variant * 2.0F + 1.0F;
      bb.vertex(x - ax - bx, y - ay - by, z - az - bz).texture(u0, v0).color(color);
      bb.vertex(x - ax + bx, y - ay + by, z - az + bz).texture(u0, v1).color(color);
      bb.vertex(x + ax + bx, y + ay + by, z + az + bz).texture(u1, v1).color(color);
      bb.vertex(x + ax - bx, y + ay - by, z + az - bz).texture(u1, v0).color(color);
   }

   private static void billboard(BufferBuilder bb, float x, float y, float z, float sx, float sy, float rot, Vector3f right, Vector3f up, int shape, int color) {
      billboard(bb, x, y, z, sx, sy, rot, right, up, shape, 0, color);
   }

   private static void billboard(
      BufferBuilder bb, float x, float y, float z, float sx, float sy, float rot, Vector3f right, Vector3f up, int shape, int variant, int color
   ) {
      float c = (float)Math.cos(rot);
      float s = (float)Math.sin(rot);
      float ax = (right.x * c + up.x * s) * sx;
      float ay = (right.y * c + up.y * s) * sx;
      float az = (right.z * c + up.z * s) * sx;
      float bx = (up.x * c - right.x * s) * sy;
      float by = (up.y * c - right.y * s) * sy;
      float bz = (up.z * c - right.z * s) * sy;
      quad(bb, x, y, z, ax, ay, az, bx, by, bz, shape, variant, color);
   }

   private static void upright(BufferBuilder bb, float x, float y, float z, float sx, float sy, Vector3f right, int shape, int variant, int color) {
      float rx = right.x;
      float rz = right.z;
      float rl = (float)Math.sqrt(rx * rx + rz * rz);
      if (rl < 1.0E-4F) {
         rx = 1.0F;
         rz = 0.0F;
         rl = 1.0F;
      }

      quad(bb, x, y, z, rx / rl * sx, 0.0F, rz / rl * sx, 0.0F, sy, 0.0F, shape, variant, color);
   }

   private static void plane(BufferBuilder bb, float x, float y, float z, float size, float yaw, float pitch, int shape, int variant, int color) {
      float cy = (float)Math.cos(yaw);
      float sy = (float)Math.sin(yaw);
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      quad(bb, x, y, z, cy * size, 0.0F, -sy * size, sp * sy * size, cp * size, sp * cy * size, shape, variant, color);
   }

   private static void line(BufferBuilder bb, float x0, float y0, float z0, float x1, float y1, float z1, float width, int shape, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float mx = (x0 + x1) * 0.5F;
      float my = (y0 + y1) * 0.5F;
      float mz = (z0 + z1) * 0.5F;
      float sx = dy * mz - dz * my;
      float sy = dz * mx - dx * mz;
      float sz = dx * my - dy * mx;
      float sl = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(sl < 1.0E-6F)) {
         sx *= width / sl;
         sy *= width / sl;
         sz *= width / sl;
         quad(bb, mx, my, mz, sx, sy, sz, dx * 0.5F, dy * 0.5F, dz * 0.5F, shape, color);
      }
   }

   private void constellationLines(BufferBuilder bb, Vec3d cam, float gl) {
      int n = this.particles.size();
      float link2 = 12.959999F * this.size.f() * this.size.f();
      float link = (float)Math.sqrt(link2);

      for (int i = 0; i < n; i++) {
         AmbientParticles.P a = (AmbientParticles.P)this.particles.get(i);
         if (!(a.alpha <= 0.01F)) {
            float ax = (float)(a.x - cam.x);
            float ay = (float)(a.y - cam.y);
            float az = (float)(a.z - cam.z);

            for (int j = i + 1; j < n; j++) {
               AmbientParticles.P b = (AmbientParticles.P)this.particles.get(j);
               if (!(b.alpha <= 0.01F)) {
                  float bx = (float)(b.x - cam.x);
                  float by = (float)(b.y - cam.y);
                  float bz = (float)(b.z - cam.z);
                  float dx = bx - ax;
                  float dy = by - ay;
                  float dz = bz - az;
                  float d2 = dx * dx + dy * dy + dz * dz;
                  if (!(d2 > link2) && !(d2 < 1.0E-4F)) {
                     float k = 1.0F - (float)Math.sqrt(d2) / link;
                     float alpha = k * k * Math.min(a.alpha, b.alpha) * gl * 0.5F;
                     if (!(alpha < 0.01F)) {
                        int c = Colors.lerp(a.color, b.color, 0.5F);
                        line(
                           bb,
                           ax,
                           ay,
                           az,
                           bx,
                           by,
                           bz,
                           0.012F * this.size.f(),
                           25,
                           pack(alpha, Colors.red(c) / 255.0F, Colors.green(c) / 255.0F, Colors.blue(c) / 255.0F)
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static void spirit(
      BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, Vec3d cam, float alpha, float cr, float cg, float cb, Vector3f right, Vector3f up
   ) {
      billboard(bb, x, y, z, p.size * 5.0F, p.size * 5.0F, 0.0F, right, up, 0, 0, pack(alpha * 0.3F, cr, cg, cb));
      billboard(bb, x, y, z, p.size, p.size, 0.0F, right, up, 6, 0, pack(Math.min(1.0F, alpha * 1.2F), cr, cg, cb));
      if (p.tail != null) {
         float px = x;
         float py = y;
         float pz = z;

         for (int i = 1; i < 9; i++) {
            float tx = (float)(p.tail[i * 3] - cam.x);
            float ty = (float)(p.tail[i * 3 + 1] - cam.y);
            float tz = (float)(p.tail[i * 3 + 2] - cam.z);
            float k = 1.0F - i / 9.0F;
            line(bb, tx, ty, tz, px, py, pz, p.size * (0.25F + 0.75F * k), 25, pack(alpha * k * 0.8F, cr, cg, cb));
            px = tx;
            py = ty;
            pz = tz;
         }
      }
   }

   private static void fairy(
      BufferBuilder bb,
      AmbientParticles.P p,
      float x,
      float y,
      float z,
      Vec3d cam,
      float alpha,
      float cr,
      float cg,
      float cb,
      float t,
      Vector3f right,
      Vector3f up
   ) {
      billboard(bb, x, y, z, p.size * 4.5F, p.size * 4.5F, 0.0F, right, up, 0, 0, pack(alpha * 0.3F, cr, cg, cb));
      billboard(bb, x, y, z, p.size * 1.8F, p.size * 1.8F, 0.0F, right, up, 29, p.variant, pack(Math.min(1.0F, alpha * 1.1F), cr, cg, cb));
      if (p.tail != null) {
         float px = x;
         float py = y;
         float pz = z;

         for (int i = 1; i < 9; i++) {
            float tx = (float)(p.tail[i * 3] - cam.x);
            float ty = (float)(p.tail[i * 3 + 1] - cam.y);
            float tz = (float)(p.tail[i * 3 + 2] - cam.z);
            float k = 1.0F - i / 9.0F;
            line(bb, tx, ty, tz, px, py, pz, p.size * 0.18F * (0.3F + 0.7F * k), 25, pack(alpha * k * 0.5F, cr, cg, cb));
            float tw = 0.5F + 0.5F * (float)Math.sin(t * 9.0F + i * 1.7F + p.seed);
            if (i % 2 == 0) {
               billboard(
                  bb,
                  tx,
                  ty,
                  tz,
                  p.size * 0.5F * k,
                  p.size * 0.5F * k,
                  0.0F,
                  right,
                  up,
                  6,
                  0,
                  pack(alpha * k * tw, 1.0F - (1.0F - cr) * 0.5F, 1.0F - (1.0F - cg) * 0.5F, 1.0F - (1.0F - cb) * 0.5F)
               );
            }

            px = tx;
            py = ty;
            pz = tz;
         }
      }
   }

   private static float hash(int a, int b) {
      double v = Math.sin(a * 12.9898 + b * 78.233) * 43758.547F;
      return (float)(v - Math.floor(v));
   }

   private void firework(BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, float alpha, float t, Vector3f right, Vector3f up) {
      float sc = onStage() ? 0.32F : 1.0F;
      float burst = p.homeY;
      if (p.age < burst) {
         float k = p.age / burst;
         float ry = y - p.fall * (1.0F - k * (2.0F - k));
         line(bb, x, ry - 0.9F * sc, z, x, ry, z, p.size * 0.6F, 5, pack(alpha * 0.9F, 1.0F, 0.85F, 0.6F));
         billboard(bb, x, ry, z, p.size * 1.4F, p.size * 1.4F, 0.0F, right, up, 6, 0, pack(alpha, 1.0F, 0.93F, 0.78F));
      } else {
         float tb = p.age - burst;
         float dur = Math.max(0.1F, p.life - burst);
         float fade = (float)Math.pow(clamp01(1.0F - tb / dur), 1.4);
         float cr = Colors.red(p.color) / 255.0F;
         float cg = Colors.green(p.color) / 255.0F;
         float cb = Colors.blue(p.color) / 255.0F;
         float flash = (float)Math.exp(-tb * 7.0F);
         if (flash > 0.02F) {
            billboard(bb, x, y, z, 2.2F * sc, 2.2F * sc, 0.0F, right, up, 0, 0, pack(flash * alpha * 0.6F, cr, cg, cb));
         }

         int n = 46;
         float v = (5.5F + p.variant % 7 * 0.35F) * sc;
         float drag = 2.0F;
         float grav = 1.1F * sc;
         float tp = Math.max(0.0F, tb - 0.09F);
         float spread = (1.0F - (float)Math.exp(-tb * drag)) / drag;
         float spreadPrev = (1.0F - (float)Math.exp(-tp * drag)) / drag;

         for (int i = 0; i < n; i++) {
            float h1 = hash(p.variant, i);
            float h2 = hash(p.variant + 17, i);
            float cz = 1.0F - 2.0F * (i + 0.5F) / n;
            float rr = (float)Math.sqrt(Math.max(0.0F, 1.0F - cz * cz));
            float th = i * 2.39996F + h1 * 0.4F + p.variant;
            float sp = v * (0.85F + 0.3F * h2);
            float dx = (float)Math.cos(th) * rr * sp;
            float dy = cz * sp;
            float dz = (float)Math.sin(th) * rr * sp;
            float px = x + dx * spread;
            float py = y + dy * spread - grav * tb * tb;
            float pz = z + dz * spread;
            float qx = x + dx * spreadPrev;
            float qy = y + dy * spreadPrev - grav * tp * tp;
            float qz = z + dz * spreadPrev;
            int c = i % 3 == 0 && p.sub != 0 ? p.sub : p.color;
            float crackle = tb > dur * 0.6F ? (Math.sin(t * 38.0F + i * 2.1F) > 0.0 ? 1.0F : 0.15F) : 1.0F;
            float a = fade * crackle * alpha;
            if (!(a < 0.01F)) {
               float r = Colors.red(c) / 255.0F;
               float g = Colors.green(c) / 255.0F;
               float b = Colors.blue(c) / 255.0F;
               line(bb, qx, qy, qz, px, py, pz, p.size * 0.5F, 5, pack(a * 0.8F, r, g, b));
               billboard(bb, px, py, pz, p.size, p.size, 0.0F, right, up, 6, 0, pack(a, r + (1.0F - r) * 0.3F, g + (1.0F - g) * 0.3F, b + (1.0F - b) * 0.3F));
            }
         }
      }
   }

   private static void code(BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, float alpha, float cr, float cg, float cb, float t, Vector3f right) {
      int n = (int)p.homeY;
      float w = p.size * 0.72F;
      float h = p.size;
      float step = p.size * 2.25F;

      for (int j = 0; j < n; j++) {
         float k = 1.0F - (float)j / n;
         float a = alpha * (float)Math.pow(k, 1.3);
         if (!(a < 0.01F)) {
            int g = p.variant + j * 37 + (int)Math.floor(t * (2.5F + j % 3) + p.seed + j * 0.7F) * 101;
            float white = j == 0 ? 0.75F : 0.0F;
            upright(
               bb,
               x,
               y + j * step,
               z,
               w,
               h,
               right,
               17,
               Math.floorMod(g, 997),
               pack(a, cr + (1.0F - cr) * white, cg + (1.0F - cg) * white, cb + (1.0F - cb) * white)
            );
         }
      }
   }

   private static void streak(BufferBuilder bb, float x, float y, float z, float vx, float vy, float vz, float width, int color) {
      float speed = (float)Math.sqrt(vx * vx + vy * vy + vz * vz);
      if (!(speed < 1.0E-4F)) {
         float len = Math.max(0.05F, Math.min(0.32F, speed * 0.09F)) + width;
         float dx = vx / speed;
         float dy = vy / speed;
         float dz = vz / speed;
         float sx = dy * z - dz * y;
         float sy = dz * x - dx * z;
         float sz = dx * y - dy * x;
         float sl = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (!(sl < 1.0E-5F)) {
            sx *= width / sl;
            sy *= width / sl;
            sz *= width / sl;
            float h = len * 0.5F;
            quad(bb, x - dx * h * 0.8F, y - dy * h * 0.8F, z - dz * h * 0.8F, sx, sy, sz, dx * h, dy * h, dz * h, 5, color);
         }
      }
   }

   private static void oriented(
      BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, int shape, int variant, float aspect, float alpha, float cr, float cg, float cb
   ) {
      float w = p.size * aspect;
      float h = p.size;
      float cy = (float)Math.cos(p.yaw);
      float sy = (float)Math.sin(p.yaw);
      float ax;
      float ay;
      float az;
      float bx;
      float by;
      float bz;
      if (p.landed) {
         ax = cy * w;
         ay = 0.0F;
         az = sy * w;
         bx = -sy * h;
         by = 0.0F;
         bz = cy * h;
      } else {
         float cp = (float)Math.cos(p.pitch);
         float sp = (float)Math.sin(p.pitch);
         float crr = (float)Math.cos(p.roll);
         float srr = (float)Math.sin(p.roll);
         float a1x = crr;
         float a1y = srr;
         float b1x = -srr;
         float b1y = crr;
         float a2y = a1y * cp;
         float a2z = a1y * sp;
         float b2y = b1y * cp;
         float b2z = b1y * sp;
         ax = (a1x * cy + a2z * sy) * w;
         ay = a2y * w;
         az = (-a1x * sy + a2z * cy) * w;
         bx = (b1x * cy + b2z * sy) * h;
         by = b2y * h;
         bz = (-b1x * sy + b2z * cy) * h;
      }

      float nx = ay * bz - az * by;
      float ny = az * bx - ax * bz;
      float nz = ax * by - ay * bx;
      float nl = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      float facing = nl > 1.0E-6F ? Math.abs(ny / nl) : 1.0F;
      float k = p.light * (0.62F + 0.38F * facing);
      quad(bb, x, y, z, ax, ay, az, bx, by, bz, shape, variant, pack(alpha, cr * k, cg * k, cb * k));
   }

   private static void butterfly(BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, float alpha, float cr, float cg, float cb, float t) {
      float hx = (float)Math.cos(p.yaw);
      float hz = (float)Math.sin(p.yaw);
      float sideX = -hz;
      float sideZ = hx;
      boolean glide = Math.sin(t * 0.35 + p.seed) > 0.72;
      float flap = glide ? 0.35F + 0.12F * (float)Math.sin(p.spin * 0.4F) : 0.25F + 0.95F * (float)Math.sin(p.spin);
      float c = (float)Math.cos(flap);
      float s = (float)Math.sin(flap);
      float span = p.size;
      float chord = p.size * 0.9F;
      float k = p.light * (0.7F + 0.3F * c);
      int wingColor = pack(alpha, cr * k, cg * k, cb * k);
      int bodyColor = pack(alpha, 0.16F * p.light, 0.13F * p.light, 0.1F * p.light);
      quad(bb, x, y, z, sideX * span * 0.07F, 0.0F, sideZ * span * 0.07F, hx * span * 0.38F, 0.0F, hz * span * 0.38F, 3, bodyColor);

      for (int side = -1; side <= 1; side += 2) {
         float wx = sideX * c * side;
         float wy = s;
         float wz = sideZ * c * side;
         float ax = wx * span * 0.5F;
         float ay = wy * span * 0.5F;
         float az = wz * span * 0.5F;
         quad(bb, x + ax, y + ay, z + az, ax, ay, az, hx * chord * 0.5F, 0.0F, hz * chord * 0.5F, 7, wingColor);
      }
   }

   private static void lantern(
      BufferBuilder bb, AmbientParticles.P p, float x, float y, float z, float alpha, float cr, float cg, float cb, float t, Vector3f right
   ) {
      float rx = right.x;
      float rz = right.z;
      float rl = (float)Math.sqrt(rx * rx + rz * rz);
      if (rl < 1.0E-4F) {
         rx = 1.0F;
         rz = 0.0F;
         rl = 1.0F;
      }

      rx /= rl;
      rz /= rl;
      float flicker = 0.82F + 0.18F * (float)(Math.sin(t * 9.0 + p.seed * 7.0) * Math.sin(t * 13.0 + p.seed));
      float w = p.size;
      float h = p.size * 1.35F;
      int halo = pack(alpha * 0.22F * flicker, cr, cg * 0.85F, cb * 0.7F);
      quad(bb, x, y, z, rx * w * 3.2F, 0.0F, rz * w * 3.2F, 0.0F, h * 2.6F, 0.0F, 0, halo);
      quad(bb, x, y, z, rx * w, 0.0F, rz * w, 0.0F, h, 0.0F, 10, pack(alpha * flicker, cr, cg, cb));
   }

   @Environment(EnvType.CLIENT)
   private static final class P {
      double x;
      double y;
      double z;
      float vx;
      float vy;
      float vz;
      float fall;
      float age;
      float life;
      float landedAt;
      float size;
      float seed;
      float homeY;
      float spin;
      float dSpin;
      float yaw;
      float pitch;
      float roll;
      float dYaw;
      float dPitch;
      float dRoll;
      int color;
      float light = 1.0F;
      float lightTarget = 1.0F;
      boolean landed;
      float dist2;
      int variant;
      int sub;
      float alpha;
      float[] tail;
      float tailTimer;
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      ArrayList<AmbientParticles.P> particles;
      String lastType = "";
      float activity;
      float windX;
      float windZ;
      double moveX;
      double moveZ;
      double centreX;
      double centreZ;
   }
}
