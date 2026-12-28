package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class CleanView extends Module {
   public final BoolSetting vignette = this.add(new BoolSetting("vignette", true));
   public final BoolSetting pumpkin = this.add(new BoolSetting("pumpkin", true));
   public final BoolSetting portal = this.add(new BoolSetting("portal", true));
   public final BoolSetting nausea = this.add(new BoolSetting("nausea", true));
   public final BoolSetting spyglass = this.add(new BoolSetting("spyglass", false));
   public final BoolSetting freezing = this.add(new BoolSetting("freezing", true));
   public final BoolSetting lowFire = this.add(new BoolSetting("low_fire", true));
   public final NumberSetting fireHeight = this.add(new NumberSetting("fire_height", 0.35, 0.0, 0.8, 0.05))
      .visibleIf(() -> this.lowFire.on() && !this.hideFire().on());
   public final BoolSetting hideFire = this.add(new BoolSetting("hide_fire", false)).visibleIf(this.lowFire::on);

   public CleanView() {
      super("clean_view", Category.WORLD, "eye");
   }

   private BoolSetting hideFire() {
      return this.hideFire;
   }

   public static CleanView active() {
      CleanView m = Wifi.modules() == null ? null : Wifi.modules().get(CleanView.class);
      return m != null && m.isEnabled() ? m : null;
   }

   public static float fireDrop() {
      CleanView c = active();
      if (c != null && c.lowFire.on()) {
         return c.hideFire.on() ? -1.0F : c.fireHeight.f();
      } else {
         return 0.0F;
      }
   }
}
