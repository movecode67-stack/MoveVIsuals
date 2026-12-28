package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Arm;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

@Environment(EnvType.CLIENT)
public class ViewModel extends Module {
   public final ModeSetting hands = this.add(new ModeSetting("hands", "both_hands", "both_hands", "right_hand", "left_hand"));
   public final NumberSetting x = this.add(new NumberSetting("x", 0.0, -1.0, 1.0, 0.01));
   public final NumberSetting y = this.add(new NumberSetting("y", 0.0, -1.0, 1.0, 0.01));
   public final NumberSetting z = this.add(new NumberSetting("z", 0.0, -1.0, 1.0, 0.01));
   public final NumberSetting rotX = this.add(new NumberSetting("rot_x", 0.0, -180.0, 180.0, 1.0).section("wifi.section.rotation"));
   public final NumberSetting rotY = this.add(new NumberSetting("rot_y", 0.0, -180.0, 180.0, 1.0));
   public final NumberSetting rotZ = this.add(new NumberSetting("rot_z", 0.0, -180.0, 180.0, 1.0));
   public final NumberSetting scale = this.add(new NumberSetting("scale", 1.0, 0.3, 1.5, 0.01).section("wifi.section.details"));
   public final BoolSetting mirror = this.add(new BoolSetting("mirror", true));

   public ViewModel() {
      super("view_model", Category.CAMERA, "move");
   }

   public static void apply(MatrixStack matrices, Arm arm) {
      ViewModel v = Wifi.modules() == null ? null : Wifi.modules().get(ViewModel.class);
      if (v != null && v.isEnabled()) {
         if ((!v.hands.is("right_hand") || arm == Arm.field_6183) && (!v.hands.is("left_hand") || arm == Arm.field_6182)) {
            float side = arm != Arm.field_6183 && v.mirror.on() ? -1.0F : 1.0F;
            matrices.translate(v.x.f() * side, v.y.f(), v.z.f());
            if (v.rotY.f() != 0.0F) {
               matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v.rotY.f() * side));
            }

            if (v.rotX.f() != 0.0F) {
               matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(v.rotX.f()));
            }

            if (v.rotZ.f() != 0.0F) {
               matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v.rotZ.f() * side));
            }

            float s = v.scale.f();
            if (s != 1.0F) {
               matrices.scale(s, s, s);
            }
         }
      }
   }
}
