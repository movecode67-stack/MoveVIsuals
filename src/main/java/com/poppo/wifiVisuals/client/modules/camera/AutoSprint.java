package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;

@Environment(EnvType.CLIENT)
public class AutoSprint extends Module {
   public AutoSprint() {
      super("auto_sprint", Category.CAMERA, "wind");
   }

   @Override
   public void onTick() {
      if (mc.player != null) {
         KeyBinding key = mc.options.sprintKey;
         if (!key.isPressed()) {
            key.setPressed(true);
         }
      }
   }

   @Override
   public void onDisable() {
      KeyBinding key = mc.options.sprintKey;
      if (key.isPressed()) {
         if ((Boolean)mc.options.getSprintToggled().getValue()) {
            key.setPressed(true);
         } else {
            KeyBinding.updatePressedStates();
         }
      }
   }
}
