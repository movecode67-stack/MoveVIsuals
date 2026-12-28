package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.Window;

@Environment(EnvType.CLIENT)
public class ViewRatio extends Module {
   public final ModeSetting ratio = this.add(new ModeSetting("ratio", "4_3", "4_3", "5_4", "3_2", "16_10", "1_1", "21_9", "custom"));
   public final NumberSetting custom = this.add(new NumberSetting("custom_ratio", 1.33, 0.5, 3.6, 0.01)).visibleIf(() -> this.ratio.is("custom"));
   public final NumberSetting amount = this.add(new NumberSetting("amount", 1.0, 0.1, 1.0, 0.05));

   public ViewRatio() {
      super("view_ratio", Category.CAMERA, "monitor");
   }

   @Override
   public String suffix() {
      return this.ratio.is("custom") ? String.format(Locale.ROOT, "%.2f", new Object[]{this.custom.d()}) : this.ratio.modeName(this.ratio.get());
   }

   public float target() {
      return switch ((String)this.ratio.get()) {
         case "5_4" -> 1.25F;
         case "3_2" -> 1.5F;
         case "16_10" -> 1.6F;
         case "1_1" -> 1.0F;
         case "21_9" -> 2.3333333F;
         case "custom" -> this.custom.f();
         default -> 1.3333334F;
      };
   }

   public static float stretch() {
      ViewRatio v = Wifi.modules() == null ? null : Wifi.modules().get(ViewRatio.class);
      if (v != null && v.isEnabled()) {
         Window w = mc.getWindow();
         if (w != null && w.getFramebufferHeight() > 0) {
            float screen = (float)w.getFramebufferWidth() / w.getFramebufferHeight();
            float s = screen / Math.max(0.2F, v.target());
            return 1.0F + (s - 1.0F) * v.amount.f();
         } else {
            return 1.0F;
         }
      } else {
         return 1.0F;
      }
   }
}
