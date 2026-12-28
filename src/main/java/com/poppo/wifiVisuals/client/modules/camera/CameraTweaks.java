package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.Perspective;

@Environment(EnvType.CLIENT)
public class CameraTweaks extends Module {
   public final BoolSetting noHurtCam = this.add(new BoolSetting("no_hurt_cam", true));
   public final NumberSetting distance = this.add(new NumberSetting("distance", 4.0, 1.5, 12.0, 0.25).unit("m"));
   public final BoolSetting smoothSwitch = this.add(new BoolSetting("smooth_switch", true));
   private final Anim dist = new Anim(0.2F, 7.0F);
   private Perspective lastPerspective;

   public CameraTweaks() {
      super("camera_tweaks", Category.CAMERA, "cat_camera");
   }

   public static CameraTweaks active() {
      CameraTweaks c = Wifi.modules() == null ? null : Wifi.modules().get(CameraTweaks.class);
      return c != null && c.isEnabled() ? c : null;
   }

   public float distance(float vanilla) {
      Perspective p = mc.options.getPerspective();
      if (p != this.lastPerspective) {
         if (this.smoothSwitch.on() && !p.isFirstPerson()) {
            this.dist.snap(0.15F);
         }

         this.lastPerspective = p;
      }

      float target = this.distance.f() / 4.0F;
      float k = this.smoothSwitch.on() ? this.dist.to(target) : target;
      return vanilla * k;
   }
}
