package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public class SeeThrough extends Module {
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 0.3, 0.0, 0.9, 0.05));
   public final NumberSetting range = this.add(new NumberSetting("range", 0.35, 0.0, 1.5, 0.05).unit("m"));
   public final BoolSetting hideGear = this.add(new BoolSetting("hide_gear", true));

   public SeeThrough() {
      super("see_through", Category.ENTITY, "ghost");
   }

   @Override
   public Play preview() {
      return new Play() {
         @Override
         public boolean targetsOpponent() {
            return true;
         }

         @Override
         public void start(Stage s) {
            s.eyes(true);
            s.hero().at(0.0, 0.0, 0.0).face(-90.0F).pitch = 5.0F;
            s.foe().at(2.6, 0.0, 0.0).face(90.0F);
         }

         @Override
         public void tick(Stage s, int t) {
            Stage.Actor foe = s.foe();
            double k = t * 0.045;
            foe.x = 1.0 + 1.6 * Math.cos(k);
            foe.yaw = Math.sin(k) > 0.0 ? 90.0F : -90.0F;
         }
      };
   }

   private static SeeThrough active() {
      if (Stage.previewing()) {
         return Stage.previewed() instanceof SeeThrough m ? m : null;
      }

      SeeThrough m = Wifi.modules() == null ? null : Wifi.modules().get(SeeThrough.class);
      return m != null && m.isEnabled() ? m : null;
   }

   public static float fade(int id, double x, double y, double z, float width, float height) {
      SeeThrough m = active();
      if (m == null) {
         return 1.0F;
      } else {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (Stage.previewing() ? Stage.self() == null || Stage.self().getId() != id : mc.player == null || mc.player.getId() != id) {
            Vec3d cam = Scene.preview() ? WorldDraw.camera() : Mc.camPos();
            double hw = width * 0.5 + 0.06;
            double dx = Math.max(0.0, Math.abs(cam.x - x) - hw);
            double dz = Math.max(0.0, Math.abs(cam.z - z) - hw);
            double dy = cam.y < y - 0.06 ? y - 0.06 - cam.y : Math.max(0.0, cam.y - (y + height + 0.06));
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            float r = m.range.f();
            float k = r <= 0.0F ? (d > 0.0 ? 1.0F : 0.0F) : (float)Math.min(1.0, d / r);
            k = k * k * (3.0F - 2.0F * k);
            float o = m.opacity.f();
            return o + (1.0F - o) * k;
         } else {
            return 1.0F;
         }
      }
   }

   public static boolean hidesGear(float fade) {
      SeeThrough m = active();
      if (m != null && m.hideGear.on() && !(fade >= 1.0F)) {
         float o = m.opacity.f();
         return fade < o + (1.0F - o) * 0.5F;
      } else {
         return false;
      }
   }

   public static int fadeColor(int color, float fade) {
      int a = Math.round((color >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, fade)));
      return a << 24 | color & 16777215;
   }
}
