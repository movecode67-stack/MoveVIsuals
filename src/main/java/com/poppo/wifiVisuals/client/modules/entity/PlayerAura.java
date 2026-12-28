package com.poppo.wifiVisuals.client.modules.entity;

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
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public final class PlayerAura extends Module {
   private static final String MAGIC = "aura_magic";
   private static final String SHARDS = "aura_shards";
   private static final String RINGS = "aura_rings";
   private static final String CRYSTAL = "aura_crystal";
   private static final String ORB = "aura_orb";
   private static final String SPARK = "aura_spark";
   private static final String STAR = "aura_star";
   private static final String RAINBOW = "aura_rainbow";
   private static final String ECLIPSE = "aura_eclipse";
   private static final String BLOOM = "aura_petal_bloom";
   private static final String PRISM = "aura_prism_court";
   private static final String COMETS = "aura_comet_lanes";
   private static final String[] STYLES = new String[]{
      "aura_magic",
      "aura_shards",
      "aura_rings",
      "aura_crystal",
      "aura_orb",
      "aura_spark",
      "aura_star",
      "aura_rainbow",
      "aura_eclipse",
      "aura_petal_bloom",
      "aura_prism_court",
      "aura_comet_lanes"
   };
   private static final int[] SPECTRUM = new int[]{-47032, -26064, -8118, -11343766, -11887617, -6001665};
   private static final double TAU = Math.PI * 2;
   public final ModeSetting style = this.add(new ModeSetting("style", "aura_crystal", STYLES).section("wifi.section.content"));
   public final ModeSetting secondStyle = this.add(new ModeSetting("second_style", "none", withNone()));
   public final ColorSetting color = this.add(new ColorSetting("color", -9447169).section("wifi.section.colors"));
   public final ColorSetting color2 = this.add(new ColorSetting("color_2", -5210881));
   public final BoolSetting rgb = this.add(new BoolSetting("rgb", false));
   public final NumberSetting count = this.add(new NumberSetting("count", 4.0, 1.0, 10.0, 1.0));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.2, 3.0, 0.05));
   public final NumberSetting radius = this.add(new NumberSetting("radius", 0.8, 0.4, 2.0, 0.05));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.4, 2.5, 0.05));
   public final NumberSetting glow = this.add(new NumberSetting("glow", 1.0, 0.2, 2.0, 0.05));
   public final BoolSetting groundRing = this.add(new BoolSetting("ground_ring", true).section("wifi.section.details"));
   public final BoolSetting trail = this.add(new BoolSetting("trail", true));
   public final NumberSetting trailLength = this.add(new NumberSetting("trail_length", 1.0, 0.2, 3.0, 0.05)).visibleIf(this.trail::on);
   public final BoolSetting hideFirstPerson = this.add(new BoolSetting("hide_first_person", true).section("wifi.section.behavior"));

   public PlayerAura() {
      super("player_aura", Category.ENTITY, "particles");
   }

   private static String[] withNone() {
      String[] options = new String[STYLES.length + 1];
      options[0] = "none";
      System.arraycopy(STYLES, 0, options, 1, STYLES.length);
      return options;
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return Plays.pose(this);
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity player = Stage.self();
      if (player != null && player.isAlive() && !player.isSpectator() && !player.isInvisible()) {
         if (!Stage.firstPerson() || !this.hideFirstPerson.on()) {
            Vec3d feet = player.getLerpedPos(tickDelta);
            float height = player.getHeight();
            Shapes.frame((ctx, age, progress, dt) -> this.draw(ctx, feet, height, ctx.now));
         }
      }
   }

   private void draw(Shapes.Ctx ctx, Vec3d feet, float height, double time) {
      double t = time * this.speed.d();
      double spread = this.radius.d() / 0.8;
      String main = this.style.get();
      String layer = this.secondStyle.get();
      boolean layered = !layer.equals("none") && !layer.equals(main);
      AuraPaint paint = new AuraPaint(ctx, feet, spread, this.glow.f());
      this.drawStyle(paint, main, height, t, time);
      if (layered) {
         this.drawStyle(new AuraPaint(ctx, feet, spread, this.glow.f() * 0.75F), layer, height, t, time);
      }

      if (this.groundRing.on() && !hasOwnRing(main) && (!layered || !hasOwnRing(layer))) {
         this.floorPulse(paint, t, time);
      }
   }

   private void drawStyle(AuraPaint paint, String mode, float height, double t, double time) {
      int n = this.count.i();
      float s = this.size.f();
      switch (mode) {
         case "aura_magic":
            this.magicCircle(paint, height, t, n, time, s);
            break;
         case "aura_shards":
            this.iceShards(paint, height, t, n, time, s);
            break;
         case "aura_rings":
            this.hoops(paint, height, t, n, time, s);
            break;
         case "aura_crystal":
            this.orbiters(paint, height, t, n, time, s, PlayerAura.Kind.CRYSTAL);
            break;
         case "aura_orb":
            this.orbiters(paint, height, t, n, time, s, PlayerAura.Kind.ORB);
            break;
         case "aura_spark":
            this.orbiters(paint, height, t, n, time, s, PlayerAura.Kind.SPARK);
            break;
         case "aura_star":
            this.starCrown(paint, height, t, n, time, s);
            break;
         case "aura_rainbow":
            this.spectrumSpiral(paint, height, t, s);
            break;
         case "aura_eclipse":
            this.eclipse(paint, height, t, time, s);
            break;
         case "aura_petal_bloom":
            this.petalBloom(paint, height, t, time, s);
            break;
         case "aura_prism_court":
            this.prismCourt(paint, height, t, time, s);
            break;
         case "aura_comet_lanes":
            this.comets(paint, height, t, n, time, s);
      }
   }

   private static boolean hasOwnRing(String mode) {
      return mode.equals("aura_magic") || mode.equals("aura_rings") || mode.equals("aura_rainbow");
   }

   private void floorPulse(AuraPaint p, double t, double time) {
      int c = this.col(false, time, 0.0);
      float breath = (float)(0.5 + 0.5 * Math.sin(t * 2.1));
      p.ring(0.035, 0.6 + 0.03 * breath, 0.05F, c, 0.45F + 0.25F * breath);
      double wave = t * 0.55 % 1.0;
      p.ring(0.035, 0.6 + wave * 0.75, 0.05F, c, (float)(0.45 * (1.0 - wave) * (1.0 - wave)));
   }

   private void magicCircle(AuraPaint p, double height, double t, int n, double time, float s) {
      int c1 = this.col(false, time, 0.0);
      int c2 = this.col(true, time, 0.5);
      float beat = (float)(0.78 + 0.22 * Math.sin(t * 1.7));
      double up = 0.03;
      double outer = 0.98 * s;
      double band = 0.86 * s;
      double inner = 0.74 * s;
      double core = 0.3 * s;
      p.ring(up, outer, 0.04F * s, c1, 0.85F * beat);
      p.ring(up, inner, 0.025F * s, c2, 0.7F * beat);
      p.ring(up, core, 0.02F * s, c1, 0.55F * beat);
      int dashes = 24;

      for (int i = 0; i < dashes; i++) {
         double a0 = t * 0.22 + i * (Math.PI * 2) / dashes;
         double len = i % 3 == 0 ? 0.16 : 0.07;
         p.arc(up, band, a0, a0 + len, 0.022F * s, i % 3 == 0 ? c2 : c1, 0.75F * beat);
      }

      Vec3d[] pts = new Vec3d[7];

      for (int i = 0; i < 7; i++) {
         pts[i] = p.at(inner * 0.97, up, t * 0.31 + i * (Math.PI * 2) / 7.0);
      }

      for (int i = 0; i < 7; i++) {
         p.flatLine(pts[i], pts[(i + 3) % 7], 0.018F * s, c1, 0.6F * beat);
      }

      for (int i = 0; i < 7; i++) {
         Vec3d q = p.at(outer, up + 0.005, -t * 0.45 + i * (Math.PI * 2) / 7.0 + 0.2);
         p.flat(Sprite.STAR, q, 0.16F * s, (float)(t * 1.3 + i), Colors.mixWhite(c2, 0.35F), 0.9F * beat);
         p.floorGlow(q, 0.32F * s, c2, 0.4F * beat);
      }

      p.floorGlow(p.at(0.0, up, 0.0), 1.9F * s * (float)p.spread, c1, 0.12F * beat);
      int motes = 6 + n * 3;

      for (int i = 0; i < motes; i++) {
         double life = (t * 0.32 + hash(i, 3)) % 1.0;
         double a = hash(i, 4) * (Math.PI * 2) + life * 0.6;
         double r = (0.75 + 0.25 * hash(i, 5)) * outer;
         Vec3d q = p.at(r * (1.0 - life * 0.25), up + life * height * 0.9, a);
         float fade = (float)Math.sin(life * Math.PI);
         p.glow(q, 0.12F * s, i % 2 == 0 ? c1 : c2, 0.7F * fade);
         p.glow(q, 0.035F * s, -1, 0.9F * fade);
      }
   }

   private void iceShards(AuraPaint p, double height, double t, int n, double time, float s) {
      int shards = 3 + n * 2;

      for (int i = 0; i < shards; i++) {
         double h = hash(i, 11);
         double k = hash(i, 12);
         double a = t * (0.35 + 0.25 * k) * (i % 2 == 0 ? 1 : -1) + i * (Math.PI * 2) / shards;
         double r = (0.62 + 0.22 * h) * s;
         double up = height * (0.2 + 0.7 * k) + 0.06 * Math.sin(t * 1.4 + i * 2.3);
         Vec3d c = p.at(r, up, a);
         int ice = Colors.mixWhite(this.col(i % 3 == 0, time, (double)i / shards), 0.35F);
         float spin = (float)(t * (0.8 + k) + i);
         p.gem(c, (0.045F + 0.03F * (float)h) * s, 3.2F, spin, (float)(0.35 * Math.sin(i * 1.9)), ice, 0.9F);
         p.glow(c, 0.22F * s, ice, 0.22F);
         float glint = (float)Math.max(0.0, Math.sin(t * 2.6 + i * 1.7) - 0.9) * 10.0F;
         if (glint > 0.02F) {
            p.sprite(Sprite.GLINT, c.add(0.0, 0.05 * s, 0.0), 0.2F * s, (float)(t + i), -1, glint);
         }
      }

      int flakes = 6 + n * 2;

      for (int i = 0; i < flakes; i++) {
         double life = (t * 0.18 + hash(i, 13)) % 1.0;
         double a = hash(i, 14) * (Math.PI * 2) + Math.sin(life * 5.0 + i) * 0.3;
         Vec3d q = p.at((0.35 + 0.55 * hash(i, 15)) * s, height * 1.15 * (1.0 - life), a);
         p.sprite(Sprite.SNOWFLAKES[i % 4], q, 0.07F * s, (float)(life * 4.0 + i), -1378561, 0.75F * (float)Math.sin(life * Math.PI));
      }

      p.floorGlow(p.at(0.0, 0.03, 0.0), 1.7F * s * (float)p.spread, Colors.mixWhite(this.col(false, time, 0.0), 0.4F), 0.16F);
   }

   private void hoops(AuraPaint p, double height, double t, int n, double time, float s) {
      int hoops = Math.max(2, Math.min(6, n));
      double cycle = t * 0.38;

      for (int i = 0; i < hoops; i++) {
         double life = (cycle + (double)i / hoops) % 1.0;
         float show = (float)Math.sin(life * Math.PI);
         double up = 0.05 + life * height * 1.05;
         double r = (0.56 + 0.14 * Math.sin(life * Math.PI)) * s;
         int c = this.col(i % 2 == 1, time, (double)i / hoops);
         p.ring(up, r, 0.03F * s, c, 0.85F * show);
         p.ring(up, r, 0.09F * s, c, 0.18F * show);

         for (int j = 0; j < 3; j++) {
            Vec3d q = p.at(r, up, t * 1.6 * (i % 2 == 0 ? 1 : -1) + j * (Math.PI * 2) / 3.0 + i);
            p.glow(q, 0.13F * s, c, 0.7F * show);
            p.glow(q, 0.04F * s, -1, 0.9F * show);
         }
      }

      float flash = (float)Math.pow(1.0 - cycle * hoops % 1.0, 6.0);
      int c = this.col(false, time, 0.0);
      p.ring(0.035, 0.62 * s, 0.045F * s, c, 0.5F + 0.4F * flash);
      p.ring(0.035, (0.62 + (1.0F - flash) * 0.5) * s, 0.035F * s, c, 0.45F * flash);
   }

   private void orbiters(AuraPaint p, double height, double t, int n, double time, float s, PlayerAura.Kind kind) {
      double pace = kind == PlayerAura.Kind.SPARK ? 2.3 : (kind == PlayerAura.Kind.ORB ? 0.8 : 1.0);
      double trailSpan = this.trail.on() ? this.trailLength.d() * (kind == PlayerAura.Kind.SPARK ? 0.45 : 0.8) : 0.0;
      if (kind == PlayerAura.Kind.SPARK) {
         n *= 2;
      }

      for (int i = 0; i < n; i++) {
         float k = n <= 1 ? 0.0F : (float)i / (n - 1);
         int tint = this.rgb.on()
            ? Colors.hsv((float)(time * 0.12 + (double)i / n), 0.65F, 1.0F, 255)
            : Colors.lerp(this.color.color(k), this.color2.color(k), k);
         double dir = i % 2 == 0 ? 1.0 : -1.0;
         double phase = t * pace * (0.85 + 0.4 * hash(i, 21)) * dir;
         if (trailSpan > 0.0) {
            int steps = 14;
            Vec3d[] tail = new Vec3d[steps];

            for (int j = 0; j < steps; j++) {
               tail[j] = orbit(p, height, i, phase - dir * trailSpan * j / (steps - 1), s, kind);
            }

            float w = kind == PlayerAura.Kind.ORB ? 0.07F : (kind == PlayerAura.Kind.SPARK ? 0.03F : 0.045F);
            p.path(tail, w * s, 0.004F * s, tint, kind == PlayerAura.Kind.SPARK ? 0.9F : 0.6F, 0.0F);
         }

         Vec3d at = orbit(p, height, i, phase, s, kind);
         switch (kind) {
            case CRYSTAL:
               p.gem(at, 0.075F * s, 1.6F, (float)(t * 1.4 + i), 0.25F, tint, 0.95F);
               p.glow(at, 0.3F * s, tint, 0.35F);
               break;
            case ORB:
               float breath = (float)(0.8 + 0.2 * Math.sin(t * 2.2 + i * 1.3));
               p.glow(at, 0.42F * s * breath, tint, 0.5F);
               p.glow(at, 0.16F * s, Colors.mixWhite(tint, 0.5F), 0.9F);
               p.sprite(Sprite.CORE, at, 0.07F * s, 0.0F, -1, 0.9F);
               break;
            case SPARK:
               float flick = (float)(0.65 + 0.35 * Math.sin(t * 17.0 + i * 3.1));
               p.sprite(Sprite.SPARK, at, 0.21F * s * flick, (float)(t * 6.0 + i), Colors.mixWhite(tint, 0.3F), 1.0F);
               p.glow(at, 0.26F * s, tint, 0.5F * flick);
         }
      }
   }

   private static Vec3d orbit(AuraPaint p, double height, int i, double phase, float s, PlayerAura.Kind kind) {
      double tilt = (0.2 + 0.45 * hash(i, 22)) * (i % 2 == 0 ? 1 : -1);
      double node = hash(i, 23) * (Math.PI * 2);
      double r = (kind == PlayerAura.Kind.SPARK ? 0.55 + 0.08 * Math.sin(phase * 3.0 + i) : 0.68 + 0.14 * hash(i, 24)) * s;
      double mid = height * (0.35 + 0.3 * hash(i, 25)) + 0.05 * Math.sin(phase * 2.0 + i);
      double ct = Math.cos(tilt);
      double st = Math.sin(tilt);
      double along = Math.cos(phase - node);
      double x = Math.cos(phase) * ct + Math.cos(node) * along * (1.0 - ct);
      double y = Math.sin(node - phase) * st;
      double z = Math.sin(phase) * ct + Math.sin(node) * along * (1.0 - ct);
      return p.offset(x * r, mid + y * r, z * r);
   }

   private void starCrown(AuraPaint p, double height, double t, int n, double time, float s) {
      int stars = Math.max(3, n + 2);
      double up = height + 0.22 * s;
      double r = 0.42 * s;
      int c1 = this.col(false, time, 0.0);
      p.ring(up, r, 0.015F * s, c1, 0.4F);

      for (int i = 0; i < stars; i++) {
         double a = t * 0.7 + i * (Math.PI * 2) / stars;
         float twinkle = (float)(0.7 + 0.3 * Math.sin(t * 3.1 + i * 2.2));
         int c = this.col(i % 2 == 1, time, (double)i / stars);
         Vec3d q = p.at(r, up + 0.05 * Math.sin(t * 1.5 + i), a);
         p.glow(q, 0.26F * s * twinkle, c, 0.45F);
         p.sprite(Sprite.STAR, q, 0.15F * s * twinkle, (float)(t * 1.2 + i), Colors.mixWhite(c, 0.45F), 0.95F);

         for (int j = 0; j < 2; j++) {
            double life = (t * 0.5 + hash(i * 2 + j, 31)) % 1.0;
            Vec3d f = p.at(r * (1.0 + life * 0.15), up - life * height * 0.6, a - 0.15 * life + j * 0.2);
            p.sprite(Sprite.PIXEL_STAR, f, 0.05F * s, 0.0F, c, 0.8F * (float)(1.0 - life));
         }
      }
   }

   private void spectrumSpiral(AuraPaint p, double height, double t, float s) {
      int steps = 44;

      for (int k = 0; k < SPECTRUM.length; k++) {
         Vec3d[] band = new Vec3d[steps];
         double lift = (SPECTRUM.length - 1 - k) * 0.045 * s;

         for (int j = 0; j < steps; j++) {
            double u = (double)j / (steps - 1);
            double a = u * (Math.PI * 2) * 1.6 + t * 0.9;
            band[j] = p.at((0.62 - 0.1 * u) * s, 0.1 + u * height * 0.92 + lift, a);
         }

         for (int j = 0; j + 1 < steps; j++) {
            float f = (float)Math.sin(Math.PI * (j + 0.5) / (steps - 1));
            p.line(band[j], band[j + 1], 0.017F * s, SPECTRUM[k], 0.75F * f);
         }
      }

      float breath = (float)(0.7 + 0.3 * Math.sin(t * 1.8));

      for (int k = 0; k < SPECTRUM.length; k++) {
         p.ring(0.035, (0.58 + k * 0.05) * s, 0.015F * s, SPECTRUM[k], 0.6F * breath);
      }
   }

   private void eclipse(AuraPaint p, double height, double t, double time, float s) {
      double center = height * 0.52;

      for (int i = 0; i < 2; i++) {
         int tint = this.col(i == 1, time, i * 0.42);
         double turn = t * (i == 0 ? 0.6 : -0.52) + i * Math.PI;
         double tilt = i == 0 ? 0.46 : -0.46;
         Vec3d[] orbit = new Vec3d[37];

         for (int j = 0; j < orbit.length; j++) {
            double a = j * (Math.PI * 2) / (orbit.length - 1);
            orbit[j] = p.at((0.64 + 0.16 * i) * s, center + Math.sin(a) * tilt * s, a + turn);
         }

         p.path(orbit, 0.025F * s, 0.025F * s, tint, 0.7F, 0.7F);
         double a = t * 1.8 + i * Math.PI;
         Vec3d satellite = p.at((0.64 + 0.16 * i) * s, center + Math.sin(a) * tilt * s, a + turn);
         p.glow(satellite, 0.24F * s, tint, 0.78F);
         p.glow(satellite, 0.052F * s, -1, 1.0F);
      }
   }

   private void petalBloom(AuraPaint p, double height, double t, double time, float s) {
      int petals = 6;

      for (int i = 0; i < petals; i++) {
         double a = t * 0.55 + i * (Math.PI * 2) / petals;
         double pulse = 0.5 + 0.5 * Math.sin(t * 2.3 + i * 0.9);
         Vec3d[] edge = new Vec3d[23];

         for (int j = 0; j < edge.length; j++) {
            double u = j * (Math.PI * 2) / (edge.length - 1);
            double r = (0.53 + (1.0 - Math.cos(u)) * (0.28 + pulse * 0.07)) * s;
            edge[j] = p.at(r, height * 0.22 + Math.sin(u) * 0.3 * s, a + Math.sin(u * 0.5) * Math.sin(u) * 0.34);
         }

         int tint = this.col(i % 2 == 1, time, (double)i / petals);
         p.path(edge, 0.032F * s, 0.032F * s, tint, 0.85F, 0.85F);
         p.glow(edge[edge.length / 2], 0.19F * s, tint, 0.72F);
      }
   }

   private void prismCourt(AuraPaint p, double height, double t, double time, float s) {
      int poles = 5;

      for (int i = 0; i < poles; i++) {
         double a = i * (Math.PI * 2) / poles - t * 0.45;
         double lift = (0.43 + 0.18 * Math.sin(t * 2.2 + i * 1.4)) * height;
         Vec3d low = p.at(0.72 * s, 0.1, a);
         Vec3d high = p.at(0.88 * s, lift + 0.37 * s, a + 0.12);
         int tint = this.col(i % 2 == 1, time, (double)i / poles);
         Vec3d point = low.lerp(high, 0.68);
         p.path(new Vec3d[]{high, point, low}, 0.031F * s, 0.01F * s, tint, 0.72F, 0.28F);
         p.gem(high, 0.085F * s, 1.4F, (float)(t + a), 0.27F, tint, 0.88F);
         p.glow(high, 0.33F * s, tint, 0.56F);
         p.glow(low, 0.15F * s, tint, 0.48F);
      }
   }

   private void comets(AuraPaint p, double height, double t, int count, double time, float s) {
      int lanes = Math.min(6, count + 1);

      for (int i = 0; i < lanes; i++) {
         double phase = i * (Math.PI * 2) / lanes;
         double flow = t * (1.25 + 0.27 * (i % 3));
         int tint = this.col(i % 2 == 1, time, (double)i / lanes);
         Vec3d[] path = new Vec3d[20];
         double length = this.trail.on() ? Math.min(1.65, this.trailLength.d()) : 0.28;

         for (int j = 0; j < path.length; j++) {
            double a = flow + phase - j * length / (path.length - 1);
            path[j] = p.at((0.78 + 0.14 * Math.cos(a * 2.0)) * s, height * (0.48 + 0.38 * Math.sin(a + phase)), a);
         }

         p.path(path, 0.068F * s, 0.004F * s, tint, 0.9F, 0.08F);
         p.glow(path[0], 0.25F * s, tint, 0.86F);
         p.glow(path[0], 0.07F * s, -1, 0.95F);
      }
   }

   private int col(boolean second, double time, double offset) {
      if (this.rgb.on()) {
         return Colors.hsv((float)(time * 0.1 + offset), 0.55F, 1.0F, 255);
      } else {
         return second ? this.color2.color() : this.color.color();
      }
   }

   private static double hash(int i, int salt) {
      long x = i * -7046029254386353131L + salt * -4417276706812531889L;
      x ^= x >>> 31;
      x *= -4658895280553007687L;
      x ^= x >>> 29;
      return (x >>> 11) / 9.007199E15F;
   }

   @Environment(EnvType.CLIENT)
   private enum Kind {
      CRYSTAL,
      ORB,
      SPARK;
   }
}
