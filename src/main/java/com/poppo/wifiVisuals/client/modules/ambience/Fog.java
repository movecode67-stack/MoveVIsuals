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
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public class Fog extends Module {
   public final NumberSetting density = this.add(new NumberSetting("density", 0.35, 0.0, 1.0, 0.01));
   public final NumberSetting start = this.add(new NumberSetting("start", 6.0, 0.0, 64.0, 1.0));
   public final BoolSetting mist = this.add(new BoolSetting("mist", true).section("wifi.section.mist"));
   public final NumberSetting mistDensity = this.add(new NumberSetting("mist_density", 0.55, 0.05, 1.0, 0.01)).visibleIf(this.mist::on);
   public final NumberSetting mistHeight = this.add(new NumberSetting("mist_height", 3.5, 0.5, 16.0, 0.5)).visibleIf(this.mist::on);
   public final NumberSetting wisps = this.add(new NumberSetting("wisps", 0.7, 0.0, 1.0, 0.01)).visibleIf(this.mist::on);
   public final NumberSetting wind = this.add(new NumberSetting("wind", 0.6, 0.0, 3.0, 0.05)).visibleIf(this.mist::on);
   public final ModeSetting colorMode = this.add(new ModeSetting("color_mode", "auto", "auto", "custom").section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -3878166, false)).visibleIf(() -> this.colorMode.is("custom"));
   public final NumberSetting sunGlow = this.add(new NumberSetting("sun_glow", 0.7, 0.0, 1.0, 0.01));
   public final NumberSetting sky = this.add(new NumberSetting("sky", 0.5, 0.0, 1.0, 0.01));
   public final ModeSetting vanilla = this.add(new ModeSetting("vanilla_fog", "keep", "keep", "hide").section("wifi.section.details"));
   public final BoolSetting tintVanilla = this.add(new BoolSetting("tint_vanilla", true)).visibleIf(() -> this.colorMode.is("custom"));
   private static float vanillaR = 0.62F;
   private static float vanillaG = 0.74F;
   private static float vanillaB = 0.92F;
   private final float[] rgb = new float[3];
   private float caveFade = 1.0F;
   private float mistBase = Float.NaN;
   private float previewMistBase = Float.NaN;

   @Override
   public Play preview() {
      return new Plays.Over(Plays.pose(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.focus(0.0, 1.0, 0.4, 6.5F);
         }
      };
   }

   public Fog() {
      super("fog", Category.AMBIENCE, "fog");
   }

   private static Fog get() {
      return Wifi.modules() == null ? null : Wifi.modules().get(Fog.class);
   }

   public static void onVanillaFogColor(Vector4f fog, Camera camera) {
      Fog f = get();
      if (f != null && f.isEnabled() && fog != null && camera != null) {
         if (camera.getSubmersionType() == CameraSubmersionType.field_27888) {
            vanillaR = fog.x;
            vanillaG = fog.y;
            vanillaB = fog.z;
            if (f.colorMode.is("custom") && f.tintVanilla.on()) {
               float[] c = f.customRgb();
               fog.x = fog.x + (c[0] - fog.x) * 0.8F;
               fog.y = fog.y + (c[1] - fog.y) * 0.8F;
               fog.z = fog.z + (c[2] - fog.z) * 0.8F;
            }
         }
      }
   }

   public static boolean hidesVanillaFog() {
      Fog f = get();
      if (f != null && f.isEnabled() && f.vanilla.is("hide")) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (client != null && client.gameRenderer != null && client.world != null) {
            Camera camera = client.gameRenderer.getCamera();
            return camera != null && camera.getSubmersionType() == CameraSubmersionType.field_27888;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public void update() {
      if (mc.world != null && mc.gameRenderer != null) {
         if (Scene.preview()) {
            PlayerEntity me = Stage.self();
            float base = (me != null ? (float)me.getY() : (float)WorldDraw.camera().y - 1.62F) - 0.4F;
            this.previewMistBase = base;
            this.colour();
         } else {
            Camera camera = mc.gameRenderer.getCamera();
            Vec3d pos = Mc.camPos(camera);
            float dt = Frame.delta();
            float target = 1.0F;
            if (mc.world.getDimension().comp_642()) {
               float skyLight = mc.world.getLightLevel(LightType.field_9284, BlockPos.ofFloored(pos)) / 15.0F;
               target = 0.1F + 0.9F * smooth(skyLight);
            }

            this.caveFade = this.caveFade + (target - this.caveFade) * (1.0F - (float)Math.exp(-1.2F * dt));
            float feet = mc.player != null ? (float)mc.player.getY() : (float)pos.y - 1.62F;
            float base = feet - 0.4F;
            if (!Float.isNaN(this.mistBase) && !(Math.abs(base - this.mistBase) > 24.0F)) {
               this.mistBase = this.mistBase + (base - this.mistBase) * (1.0F - (float)Math.exp(-0.35F * dt));
            } else {
               this.mistBase = base;
            }

            this.colour();
         }
      }
   }

   private void colour() {
      if (this.colorMode.is("custom")) {
         float[] c = this.customRgb();
         float lum = 0.299F * vanillaR + 0.587F * vanillaG + 0.114F * vanillaB;
         float k = Math.max(0.07F, Math.min(1.0F, lum / 0.62F));
         this.rgb[0] = c[0] * k;
         this.rgb[1] = c[1] * k;
         this.rgb[2] = c[2] * k;
      } else {
         this.rgb[0] = vanillaR;
         this.rgb[1] = vanillaG;
         this.rgb[2] = vanillaB;
      }
   }

   private static float smooth(float x) {
      x = Math.max(0.0F, Math.min(1.0F, x));
      return x * x * (3.0F - 2.0F * x);
   }

   private float[] customRgb() {
      int c = this.color.color();
      return new float[]{Colors.red(c) / 255.0F, Colors.green(c) / 255.0F, Colors.blue(c) / 255.0F};
   }

   public boolean shouldRender() {
      if (this.isEnabled() && mc.world != null && mc.gameRenderer != null) {
         return mc.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.field_27888
            ? false
            : this.density.f() > 0.001F || this.mist.on() || this.vanilla.is("hide");
      } else {
         return false;
      }
   }

   public float[] rgb() {
      return this.rgb;
   }

   public float distanceDensity() {
      float d = this.density.f();
      return d * d * 0.04F;
   }

   public float mistBase() {
      if (Scene.preview()) {
         return Float.isNaN(this.previewMistBase) ? 3199.6F : this.previewMistBase;
      } else {
         return Float.isNaN(this.mistBase) ? 64.0F : this.mistBase;
      }
   }

   public float mistDensityPerBlock() {
      if (!this.mist.on()) {
         return 0.0F;
      }

      float d = this.mistDensity.f();
      return d * d * 0.08F;
   }

   public float edgeDistance() {
      if (!this.vanilla.is("hide")) {
         return 0.0F;
      } else {
         return Scene.preview() ? 40.0F : mc.options.getClampedViewDistance() * 16.0F;
      }
   }

   public float strength() {
      return Scene.preview() ? 1.0F : this.caveFade;
   }
}
