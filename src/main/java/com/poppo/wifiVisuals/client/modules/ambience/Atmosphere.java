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
import com.poppo.wifiVisuals.client.render.post.UboWriter;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.block.enums.CameraSubmersionType;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public class Atmosphere extends Module {
   public final ModeSetting mode = this.add(new ModeSetting("mode", "auto", "auto", "dawn", "dusk", "golden", "moonlit", "theme"));
   public final NumberSetting density = this.add(new NumberSetting("density", 0.4, 0.05, 1.0, 0.01));
   public final NumberSetting height = this.add(new NumberSetting("height", 18.0, 4.0, 60.0, 1.0));
   public final NumberSetting drift = this.add(new NumberSetting("drift", 0.65, 0.0, 1.0, 0.01));
   public final NumberSetting rays = this.add(new NumberSetting("god_rays", 0.75, 0.0, 1.0, 0.01).section("wifi.section.light"));
   public final NumberSetting flare = this.add(new NumberSetting("sun_flare", 0.6, 0.0, 1.0, 0.01));
   public final BoolSetting rainbow = this.add(new BoolSetting("rainbow", true));
   public final NumberSetting rainbowStrength = this.add(new NumberSetting("rainbow_strength", 0.55, 0.1, 1.0, 0.01)).visibleIf(this.rainbow::on);
   public final NumberSetting rainbowSize = this.add(new NumberSetting("rainbow_size", 42.0, 30.0, 60.0, 0.5)).visibleIf(this.rainbow::on);
   public final NumberSetting sky = this.add(new NumberSetting("sky", 0.65, 0.0, 1.0, 0.01).section("wifi.section.colors"));
   public final ColorSetting sunColor = this.add(new ColorSetting("sun_color", -20356, false)).visibleIf(() -> this.mode.is("dawn") || this.mode.is("golden"));
   public final NumberSetting softness = this.add(new NumberSetting("softness", 0.55, 0.0, 1.0, 0.01).section("wifi.section.details"));
   public final BoolSetting hideVanilla = this.add(new BoolSetting("hide_vanilla_fog", true));
   private static final float[] DAY = new float[]{
      0.3F, 0.48F, 0.84F, 0.98F, 0.92F, 0.82F, 0.7F, 0.79F, 0.92F, 0.93F, 0.92F, 0.9F, 0.7F, 0.77F, 0.89F, 1.0F, 0.95F, 0.84F
   };
   private static final float[] DAWN = new float[]{
      0.19F, 0.23F, 0.44F, 1.0F, 0.62F, 0.42F, 0.6F, 0.64F, 0.83F, 0.99F, 0.71F, 0.66F, 0.58F, 0.64F, 0.81F, 1.0F, 0.8F, 0.6F
   };
   private static final float[] DUSK = new float[]{
      0.11F, 0.1F, 0.27F, 0.94F, 0.46F, 0.53F, 0.41F, 0.37F, 0.62F, 0.83F, 0.53F, 0.69F, 0.44F, 0.41F, 0.66F, 0.98F, 0.63F, 0.71F
   };
   private static final float[] GOLDEN = new float[]{
      0.28F, 0.4F, 0.68F, 1.0F, 0.74F, 0.38F, 0.79F, 0.77F, 0.73F, 1.0F, 0.83F, 0.57F, 0.7F, 0.72F, 0.79F, 1.0F, 0.87F, 0.56F
   };
   private static final float[] NIGHT = new float[]{
      0.02F, 0.03F, 0.08F, 0.3F, 0.36F, 0.58F, 0.12F, 0.15F, 0.29F, 0.42F, 0.49F, 0.72F, 0.17F, 0.21F, 0.36F, 0.72F, 0.8F, 1.0F
   };
   private final float[] palette = new float[18];
   private final float[] sun = new float[3];
   private float strength = 1.0F;
   private float lowSun;
   private float nightAmount;
   private float layerBottom = Float.NaN;
   private float previewBottom = Float.NaN;

   @Override
   public Play preview() {
      return new Plays.Over(Plays.pose(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.focus(0.0, 1.6, 0.4, 7.0F);
         }
      };
   }

   public Atmosphere() {
      super("atmosphere", Category.AMBIENCE, "sun");
   }

   @Override
   public String suffix() {
      return this.mode.modeName(this.mode.get());
   }

   private static Atmosphere get() {
      return Wifi.modules() == null ? null : Wifi.modules().get(Atmosphere.class);
   }

   public static boolean hidesVanillaFog() {
      Atmosphere a = get();
      if (a != null && a.isEnabled() && a.hideVanilla.on()) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client == null || client.gameRenderer == null || client.world == null) {
            return false;
         }

         if (!client.world.getDimension().comp_642()) {
            return false;
         }

         Camera camera = client.gameRenderer.getCamera();
         return camera != null && camera.getSubmersionType() == CameraSubmersionType.field_27888;
      } else {
         return false;
      }
   }

   public boolean shouldRender() {
      if (!this.isEnabled() || mc.world == null || mc.gameRenderer == null) {
         return false;
      } else {
         return !mc.world.getDimension().comp_642() ? false : mc.gameRenderer.getCamera().getSubmersionType() == CameraSubmersionType.field_27888;
      }
   }

   public void update() {
      if (mc.world != null && mc.gameRenderer != null) {
         float dt = Frame.delta();
         if (Scene.preview()) {
            PlayerEntity me = Stage.self();
            this.previewBottom = (me != null ? (float)me.getY() : (float)WorldDraw.camera().y - 1.62F) - 5.0F;
         } else {
            Vec3d pos = Mc.camPos();
            float skyLight = mc.world.getLightLevel(LightType.field_9284, BlockPos.ofFloored(pos)) / 15.0F;
            float target = smooth(skyLight);
            this.strength = this.strength + (target - this.strength) * (1.0F - (float)Math.exp(-1.4F * dt));
            float feet = mc.player != null ? (float)mc.player.getY() : (float)pos.y - 1.62F;
            float bottom = Math.min(mc.world.getSeaLevel() + 3.0F, feet) - 5.0F;
            if (!Float.isNaN(this.layerBottom) && !(Math.abs(bottom - this.layerBottom) > 32.0F)) {
               this.layerBottom = this.layerBottom + (bottom - this.layerBottom) * (1.0F - (float)Math.exp(-0.3F * dt));
            } else {
               this.layerBottom = bottom;
            }
         }

         long tod = mc.world.getTimeOfDay();
         double ang = tod % 24000L / 24000.0 * Math.PI * 2.0;
         float sx = (float)Math.cos(ang);
         float sy = (float)Math.sin(ang);
         boolean morning = tod % 24000L >= 18000L || tod % 24000L < 6000L;
         float rain = SkyState.rainGradient;
         String m = this.mode.get();
         float dim = 1.0F;
         float elevation;
         float azX;
         switch (m) {
            case "auto":
               if (sy >= 0.4F) {
                  this.copy(DAY);
               } else if (sy >= 0.08F) {
                  this.blend(morning ? DAWN : DUSK, DAY, (sy - 0.08F) / 0.32F);
               } else if (sy >= -0.12F) {
                  this.blend(NIGHT, morning ? DAWN : DUSK, (sy + 0.12F) / 0.2F);
               } else {
                  this.copy(NIGHT);
               }

               boolean moon = sy < -0.06F;
               elevation = (float)Math.asin(Math.min(1.0F, Math.abs(sy))) * (moon ? 1.0F : Math.signum(sy));
               azX = moon ? -sx : sx;
               this.nightAmount = clamp01(-sy * 5.0F);
               break;
            case "moonlit":
               this.copy(NIGHT);
               elevation = 0.32F;
               azX = -sx;
               this.nightAmount = 1.0F;
               break;
            default:
               switch (m) {
                  case "dusk":
                     this.copy(DUSK);
                     break;
                  case "golden":
                     this.copy(GOLDEN);
                     break;
                  case "theme":
                     this.theme();
                     break;
                  default:
                     this.copy(DAWN);
               }

               if (m.equals("dawn") || m.equals("golden")) {
                  this.tintSun(m.equals("golden") ? 0.5F : 0.65F);
               }
               elevation = switch (m) {
                  case "dusk" -> -0.03F;
                  case "golden" -> 0.24F;
                  case "theme" -> 0.14F;
                  default -> 0.1F;
               };
               azX = sx;
               dim = 0.4F + 0.6F * clamp01(sy * 3.0F + 0.55F);
               this.nightAmount = clamp01(-sy * 3.0F) * 0.6F;
         }

         float hx = Math.max(-1.0F, Math.min(1.0F, azX * 4.0F));
         float hz = 0.3F;
         float hl = (float)Math.sqrt(hx * hx + hz * hz);
         hx /= hl;
         hz /= hl;
         float ce = (float)Math.cos(elevation);
         this.sun[0] = hx * ce;
         this.sun[1] = (float)Math.sin(elevation);
         this.sun[2] = hz * ce;
         this.lowSun = clamp01(1.0F - Math.abs(this.sun[1]) * 2.2F);

         for (int i = 0; i < 18; i += 3) {
            float r = this.palette[i];
            float g = this.palette[i + 1];
            float b = this.palette[i + 2];
            float lum = 0.3F * r + 0.59F * g + 0.11F * b;
            float k = rain * 0.6F;
            this.palette[i] = (r + (lum * 0.8F - r) * k) * dim;
            this.palette[i + 1] = (g + (lum * 0.82F - g) * k) * dim;
            this.palette[i + 2] = (b + (lum * 0.88F - b) * k) * dim;
         }
      }
   }

   private void copy(float[] p) {
      System.arraycopy(p, 0, this.palette, 0, 18);
   }

   private void blend(float[] a, float[] b, float t) {
      t = smooth(clamp01(t));

      for (int i = 0; i < 18; i++) {
         this.palette[i] = a[i] + (b[i] - a[i]) * t;
      }
   }

   private void tintSun(float amount) {
      int c = this.sunColor.color();
      float r = Colors.red(c) / 255.0F;
      float g = Colors.green(c) / 255.0F;
      float b = Colors.blue(c) / 255.0F;

      for (int i : new int[]{3, 9, 15}) {
         float k = i == 9 ? amount * 0.5F : amount;
         this.palette[i] = this.palette[i] + (r - this.palette[i]) * k;
         this.palette[i + 1] = this.palette[i + 1] + (g - this.palette[i + 1]) * k;
         this.palette[i + 2] = this.palette[i + 2] + (b - this.palette[i + 2]) * k;
      }
   }

   private void theme() {
      int c = Theme.accent(0.0F);
      float r = Colors.red(c) / 255.0F;
      float g = Colors.green(c) / 255.0F;
      float b = Colors.blue(c) / 255.0F;
      this.put(0, 0.07F, 0.08F, 0.17F, r, g, b, 0.32F);
      this.put(3, r, g, b, 1.0F, 0.94F, 0.86F, 0.3F);
      this.put(6, 0.5F, 0.55F, 0.72F, r, g, b, 0.3F);
      this.put(9, r, g, b, 0.98F, 0.94F, 0.9F, 0.5F);
      this.put(12, 0.55F, 0.6F, 0.74F, r, g, b, 0.32F);
      this.put(15, r, g, b, 1.0F, 0.97F, 0.9F, 0.35F);
   }

   private void put(int i, float r, float g, float b, float r2, float g2, float b2, float t) {
      this.palette[i] = r + (r2 - r) * t;
      this.palette[i + 1] = g + (g2 - g) * t;
      this.palette[i + 2] = b + (b2 - b) * t;
   }

   public void write(UboWriter b, Matrix4f view, Matrix4f proj) {
      MinecraftClient client = MinecraftClient.getInstance();
      float rain = SkyState.rainGradient;
      float d = this.density.f();
      float sigma = d * d * 0.07F;
      float dx = this.sun[0];
      float dy = this.sun[1];
      float dz = this.sun[2];
      Vector4f v = new Vector4f(dx, dy, dz, 0.0F);
      view.transform(v);
      proj.transform(v);
      float su = 0.5F;
      float sv = 0.5F;
      float onScreen = 0.0F;
      if (v.w > 1.0E-4F) {
         float nx = v.x / v.w;
         float ny = v.y / v.w;
         su = nx * 0.5F + 0.5F;
         sv = ny * 0.5F + 0.5F;
         float out = Math.max(Math.abs(nx), Math.abs(ny)) - 1.0F;
         onScreen = clamp01(1.0F - out / 0.6F) * clamp01(dy * 8.0F + 0.6F);
      }

      float skyAmount = this.sky.f() * (CustomSky.replacesVanilla() ? 0.25F : 1.0F);
      boolean preview = Scene.preview();
      float range = preview ? 36.0F : client.options.getClampedViewDistance() * 16.0F;
      float bottomY = preview ? (Float.isNaN(this.previewBottom) ? 3195.0F : this.previewBottom) : (Float.isNaN(this.layerBottom) ? 60.0F : this.layerBottom);
      float str = preview ? 1.0F : this.strength;
      float rainRays = 1.0F - rain * 0.85F;
      b.putVec4(this.palette[0], this.palette[1], this.palette[2], sigma);
      b.putVec4(this.palette[3], this.palette[4], this.palette[5], bottomY);
      b.putVec4(this.palette[6], this.palette[7], this.palette[8], this.height.f());
      b.putVec4(this.palette[9], this.palette[10], this.palette[11], this.drift.f());
      b.putVec4(this.palette[12], this.palette[13], this.palette[14], this.softness.f());
      b.putVec4(this.palette[15], this.palette[16], this.palette[17], this.rays.f() * rainRays * (1.0F - this.nightAmount * 0.5F));
      b.putVec4(dx, dy, dz, this.flare.f() * rainRays);
      b.putVec4(su, sv, onScreen, skyAmount);
      b.putVec4(
         this.rainbow.on() ? this.rainbowStrength.f() * (1.0F - rain * 0.7F) * (1.0F - this.nightAmount) : 0.0F, this.rainbowSize.f(), clamp01(str), range
      );
      b.putVec4(this.lowSun, this.nightAmount, Frame.timeF(), 1.0F);
   }

   private static float smooth(float x) {
      x = clamp01(x);
      return x * x * (3.0F - 2.0F * x);
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }
}
