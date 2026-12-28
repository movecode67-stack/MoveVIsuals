package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.enums.CameraSubmersionType;

@Environment(EnvType.CLIENT)
public class WetFloor extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "mirror", "mirror", "puddles"));
   public final BoolSetting reflectPlayers = this.add(new BoolSetting("reflect_players", true));
   public final NumberSetting reflection = this.add(new NumberSetting("reflection", 0.45, 0.1, 1.0, 0.01));
   public final ModeSetting when = this.add(new ModeSetting("when", "always", "always", "rain"));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 0.8, 0.1, 1.0, 0.01));
   public final NumberSetting puddles = this.add(new NumberSetting("puddles", 0.65, 0.0, 1.0, 0.01)).visibleIf(() -> !this.mirrorStyle());
   public final NumberSetting ripples = this.add(new NumberSetting("ripples", 1.0, 0.0, 1.5, 0.01));
   public final NumberSetting gloss = this.add(new NumberSetting("gloss", 0.9, 0.0, 1.0, 0.01));
   public final BoolSetting stepRipples = this.add(new BoolSetting("step_ripples", true));
   public final NumberSetting distance = this.add(new NumberSetting("distance", 96.0, 24.0, 256.0, 8.0).section("wifi.section.details"));
   public final ModeSetting quality = this.add(new ModeSetting("quality", "high", "low", "medium", "high"));
   private static final int MAX_RIPPLES = 8;
   private final Scene.Local<WetFloor.Ripples> ripplesOf = Scene.local(WetFloor.Ripples::new);
   private float wetness;
   private float rain;
   private float mirror = -1.0F;

   public WetFloor() {
      super("wet_floor", Category.AMBIENCE, "drop");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void onEnable() {
      this.wetness = -1.0F;
      this.rain = 0.0F;
      this.mirror = -1.0F;
      WetFloor.Ripples r = this.ripplesOf.get();
      Arrays.fill(r.born, -1000.0);
      r.wasOnGround = true;
      r.stepDistance = 0.0;
      PostFx.retry();
   }

   public boolean mirrorStyle() {
      return this.style.is("mirror");
   }

   public float mirror() {
      return Math.max(0.0F, this.mirror);
   }

   @Override
   public Play preview() {
      return Plays.walk(this);
   }

   @Override
   public void onTick() {
      PlayerEntity p = Stage.self();
      if (p != null) {
         WetFloor.Ripples r = this.ripplesOf.get();
         boolean onGround = p.isOnGround();
         if (!onGround) {
            r.fallFrom = Math.max(r.fallFrom, p.getY());
         }

         if (this.stepRipples.on()) {
            if (onGround && !r.wasOnGround && r.fallFrom - p.getY() > 0.4) {
               this.addRipple(p.getX(), p.getY(), p.getZ(), 0.0);
               this.addRipple(p.getX(), p.getY(), p.getZ(), 0.18);
            } else if (onGround && !p.isSpectator()) {
               double dx = p.getX() - Mc.lastX(p);
               double dz = p.getZ() - Mc.lastZ(p);
               r.stepDistance = r.stepDistance + Math.sqrt(dx * dx + dz * dz);
               if (r.stepDistance > (p.isSneaking() ? 1.4 : 0.9)) {
                  r.stepDistance = 0.0;
                  this.addRipple(p.getX(), p.getY(), p.getZ(), 0.0);
               }
            }
         }

         if (onGround) {
            r.fallFrom = p.getY();
         }

         r.wasOnGround = onGround;
      }
   }

   private void addRipple(double x, double y, double z, double delay) {
      WetFloor.Ripples r = this.ripplesOf.get();
      int i = r.next;
      r.next = (r.next + 1) % 8;
      r.x[i] = x;
      r.y[i] = y;
      r.z[i] = z;
      r.born[i] = Frame.time() + delay;
   }

   public void update(float tickDelta) {
      if (!Scene.preview()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         float targetRain = mc.world == null ? 0.0F : mc.world.getRainGradient(tickDelta);
         this.rain = targetRain;
         if (!Float.isFinite(this.rain)) {
            this.rain = 0.0F;
         }

         float mirrorTarget = this.mirrorStyle() ? 1.0F : 0.0F;
         if (!Float.isFinite(this.mirror)) {
            this.mirror = -1.0F;
         }

         this.mirror = this.mirror < 0.0F ? mirrorTarget : this.mirror + (mirrorTarget - this.mirror) * (1.0F - (float)Math.exp(-4.0F * Frame.delta()));
         float base = this.when.is("always") ? 0.55F + 0.45F * this.mirror : 0.0F;
         float target = (base + (1.0F - base) * targetRain) * this.intensity.f();
         if (!Float.isFinite(this.wetness)) {
            this.wetness = 0.0F;
         }

         if (this.wetness < 0.0F) {
            this.wetness = target;
         }

         float speed = target > this.wetness ? 0.45F : 0.05F;
         this.wetness = this.wetness + (target - this.wetness) * (1.0F - (float)Math.exp(-speed * Frame.delta()));
         this.wetness = Math.max(0.0F, Math.min(1.0F, this.wetness));
      }
   }

   public boolean shouldRender() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (this.isEnabled() && mc.world != null && mc.gameRenderer != null) {
         return mc.gameRenderer.getCamera().getSubmersionType() != CameraSubmersionType.field_27888 ? false : this.wetness > 0.003F || this.when.is("always");
      } else {
         return false;
      }
   }

   public float wetness() {
      return Scene.preview() ? (this.mirrorStyle() ? 1.0F : 0.55F) * this.intensity.f() : Math.max(0.0F, this.wetness);
   }

   public float rain() {
      return this.rain;
   }

   public int steps() {
      return this.quality.is("low") ? 18 : (this.quality.is("medium") ? 30 : 46);
   }

   public void ripple(int i, Vec3d camera, float[] out) {
      WetFloor.Ripples r = this.ripplesOf.get();
      double age = Frame.time() - r.born[i];
      out[0] = (float)(r.x[i] - camera.x);
      out[1] = (float)(r.y[i] - camera.y);
      out[2] = (float)(r.z[i] - camera.z);
      out[3] = !(age < 0.0) && !(age > 3.0) ? (float)age : -1.0F;
   }

   public static int maxRipples() {
      return 8;
   }

   public static float[] reflectedSky() {
      if (Scene.preview()) {
         return new float[]{0.20392157F, 0.27450982F, 0.43137255F};
      }

      CustomSky sky = Wifi.modules() == null ? null : Wifi.modules().get(CustomSky.class);
      int c = SkyState.skyColor;
      float r = Colors.red(c) / 255.0F;
      float g = Colors.green(c) / 255.0F;
      float b = Colors.blue(c) / 255.0F;
      if (sky != null && sky.isEnabled()) {
         float k = sky.blend();
         float[] s = sky.reflectionColor();
         r += (s[0] - r) * k;
         g += (s[1] - g) * k;
         b += (s[2] - b) * k;
      }

      return new float[]{r, g, b};
   }

   @Environment(EnvType.CLIENT)
   private static final class Ripples {
      final double[] x = new double[8];
      final double[] y = new double[8];
      final double[] z = new double[8];
      final double[] born = new double[8];
      int next;
      boolean wasOnGround = true;
      double fallFrom;
      double stepDistance;

      Ripples() {
         Arrays.fill(this.born, -1000.0);
      }
   }
}
