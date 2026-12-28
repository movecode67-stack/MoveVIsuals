package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.util.Hand;
import net.minecraft.client.option.KeyBinding;

@Environment(EnvType.CLIENT)
public class Zoom extends Module {
   public static final KeyBinding ZOOM_KEY = KeyBindingHelper.registerKeyBinding(Mc.keyBinding("key.move-visuals.zoom", 67));
   public final NumberSetting factor = this.add(new NumberSetting("factor", 4.0, 1.5, 12.0, 0.5).unit("x"));
   public final NumberSetting smoothness = this.add(new NumberSetting("smoothness", 12.0, 4.0, 30.0, 1.0));
   public final BoolSetting scroll = this.add(new BoolSetting("scroll", true));
   public final BoolSetting cinematic = this.add(new BoolSetting("cinematic", true));
   public final BoolSetting hideHand = this.add(new BoolSetting("hide_hand", false));
   private final Anim zoom = new Anim(1.0F, 12.0F);
   private float scrollFactor = 1.0F;
   private boolean smoothWasOn;
   private boolean wasZooming;

   public Zoom() {
      super("zoom", Category.CAMERA, "zoom");
   }

   @Override
   public Play preview() {
      final Anim previewZoom = new Anim(1.0F, 12.0F);
      return new Play() {
         @Override
         public void start(Stage s) {
            s.eyes(true);
            s.hero().at(-3.5, 0.0, 0.2).face(-90.0F).pitch = 4.0F;
            s.foe().at(4.5, 0.0, 0.0).face(90.0F);
            previewZoom.snap(1.0F);
         }

         @Override
         public void tick(Stage s, int t) {
            s.foe().yaw = 90.0F + 25.0F * (float)Math.sin(t * 0.08);
            if (t % 70 == 50) {
               s.foe().entity.swingHand(Hand.field_5808);
            }
         }

         @Override
         public void update(Stage s, float partial) {
            boolean zoomed = s.ticks() % 100 >= 35;
            previewZoom.setSpeed(Zoom.this.smoothness.f());
            s.fovScale(previewZoom.to(zoomed ? 1.0F / Zoom.this.factor.f() : 1.0F));
         }
      };
   }

   public boolean isZooming() {
      return this.isEnabled() && mc.currentScreen == null && ZOOM_KEY.isPressed();
   }

   public boolean onScroll(double amount) {
      if (!this.scroll.on()) {
         return false;
      }

      this.scrollFactor = (float)Math.max(0.5, Math.min(4.0, this.scrollFactor * (amount > 0.0 ? 1.15 : 0.8695652F)));
      return true;
   }

   @Override
   public void onTick() {
      boolean z = this.isZooming();
      if (z && !this.wasZooming) {
         this.scrollFactor = 1.0F;
         if (this.cinematic.on()) {
            this.smoothWasOn = mc.options.smoothCameraEnabled;
            mc.options.smoothCameraEnabled = true;
         }
      } else if (!z && this.wasZooming && this.cinematic.on()) {
         mc.options.smoothCameraEnabled = this.smoothWasOn;
      }

      this.wasZooming = z;
   }

   @Override
   public void onDisable() {
      if (this.wasZooming && this.cinematic.on()) {
         mc.options.smoothCameraEnabled = this.smoothWasOn;
      }

      this.wasZooming = false;
   }

   public static float fovMultiplier() {
      Zoom z = Wifi.modules() == null ? null : Wifi.modules().get(Zoom.class);
      if (z == null) {
         return 1.0F;
      }

      z.zoom.setSpeed(z.smoothness.f());
      float target = !z.isZooming() && !z.previewZoom() ? 1.0F : 1.0F / (z.factor.f() * z.scrollFactor);
      return z.zoom.to(target);
   }

   public static boolean hidesHand() {
      Zoom z = Wifi.modules() == null ? null : Wifi.modules().get(Zoom.class);
      return z != null && (z.isZooming() || z.previewZoom()) && z.hideHand.on();
   }

   private boolean previewZoom() {
      return this.isEnabled() && LivePreview.zoom();
   }
}
