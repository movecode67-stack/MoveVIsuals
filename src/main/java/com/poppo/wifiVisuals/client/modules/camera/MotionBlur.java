package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;

@Environment(EnvType.CLIENT)
public class MotionBlur extends Module {
   public final NumberSetting strength = this.add(new NumberSetting("strength", 0.6, 0.1, 1.5, 0.05));
   public final ModeSetting quality = this.add(new ModeSetting("quality", "medium", "low", "medium", "high"));
   public final NumberSetting maxBlur = this.add(new NumberSetting("max_blur", 6.0, 1.0, 15.0, 0.5));

   public MotionBlur() {
      super("motion_blur", Category.CAMERA, "blur");
   }

   @Override
   public Play preview() {
      return new Play() {
         @Override
         public void start(Stage s) {
            s.eyes(true);
            s.hero().at(-1.6, 0.0, 0.2).face(-90.0F).pitch = 6.0F;
            s.foe().at(1.4, 0.0, 0.0).face(90.0F);
         }

         @Override
         public void tick(Stage s, int t) {
            s.hero().yaw = -90.0F + 65.0F * (float)Math.sin(t * 0.13);
            if (t % 30 == 12) {
               s.foe().entity.swingHand(Hand.field_5808);
            }
         }
      };
   }

   public int samples() {
      return switch ((String)this.quality.get()) {
         case "low" -> 6;
         case "high" -> 18;
         default -> 11;
      };
   }

   public float maxLength() {
      return this.maxBlur.f() / 100.0F;
   }
}
