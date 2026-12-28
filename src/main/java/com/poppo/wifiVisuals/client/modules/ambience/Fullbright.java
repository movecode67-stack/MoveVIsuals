package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Easing;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Fullbright extends Module {
   private static final float FADE_SECONDS = 0.6F;
   private static Fullbright instance;
   public final NumberSetting strength = this.add(new NumberSetting("strength", 10.0, 1.5, 15.0, 0.5));
   private long toggledAt;
   private float from;
   private float target;

   public Fullbright() {
      super("fullbright", Category.AMBIENCE, "sun");
      instance = this;
   }

   @Override
   public void onEnable() {
      this.retarget(1.0F);
   }

   @Override
   public void onDisable() {
      this.retarget(0.0F);
   }

   private void retarget(float newTarget) {
      this.from = this.value();
      this.target = newTarget;
      this.toggledAt = System.nanoTime();
   }

   private float value() {
      if (this.toggledAt == 0L) {
         return this.isEnabled() ? 1.0F : 0.0F;
      }

      float t = Math.min(1.0F, (float)(System.nanoTime() - this.toggledAt) / 6.0E8F);
      return this.from + (this.target - this.from) * Easing.inOutSine(t);
   }

   public static double gamma(double vanilla) {
      if (instance == null) {
         return vanilla;
      }

      float f = instance.value();
      return f <= 0.001F ? vanilla : vanilla + (instance.strength.d() - vanilla) * f;
   }
}
