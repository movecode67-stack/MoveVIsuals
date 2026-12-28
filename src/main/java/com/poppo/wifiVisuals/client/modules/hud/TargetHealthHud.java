package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.Combat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;

@Environment(EnvType.CLIENT)
public final class TargetHealthHud extends HealthHud {
   public TargetHealthHud() {
      super("target_health", -26.0F);
   }

   @Override
   protected LivingEntity subject() {
      if (mc.world != null && mc.player != null) {
         LivingEntity target = Combat.target(5000L, true);
         return target != null && target != mc.player && !(target.squaredDistanceTo(mc.player) > 256.0) ? target : null;
      } else {
         return null;
      }
   }
}
