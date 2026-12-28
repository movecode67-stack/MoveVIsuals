package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class BigPearls extends Module {
   public final NumberSetting size = this.add(new NumberSetting("size", 2.0, 1.0, 4.0, 0.05).unit("×"));

   public BigPearls() {
      super("big_pearls", Category.ENTITY, "planet");
   }

   public static float scale(boolean pearl) {
      if (pearl && Wifi.modules() != null) {
         BigPearls module = Wifi.modules().get(BigPearls.class);
         return module != null && module.isEnabled() ? module.size.f() : 1.0F;
      } else {
         return 1.0F;
      }
   }

   @Environment(EnvType.CLIENT)
   public interface RenderState {
      boolean wifi$isPearl();

      void wifi$setPearl(boolean var1);
   }
}
