package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.ambience.Ambience;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.World;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(World.class)
public abstract class WorldMixin {
   @Inject(method = "getTimeOfDay", at = @At("RETURN"), cancellable = true)
   private void wifi$time(CallbackInfoReturnable<Long> cir) {
      if (this instanceof ClientWorld && Ambience.active()) {
         cir.setReturnValue(Ambience.get().timeOverride(cir.getReturnValueJ()));
      }
   }

   @Inject(method = "getRainGradient", at = @At("RETURN"), cancellable = true)
   private void wifi$rain(float tickProgress, CallbackInfoReturnable<Float> cir) {
      if (this instanceof ClientWorld && Ambience.active()) {
         cir.setReturnValue(Ambience.get().rainOverride(cir.getReturnValueF()));
      }
   }

   @Inject(method = "getThunderGradient", at = @At("RETURN"), cancellable = true)
   private void wifi$thunder(float tickProgress, CallbackInfoReturnable<Float> cir) {
      if (this instanceof ClientWorld && Ambience.active()) {
         cir.setReturnValue(Ambience.get().thunderOverride(cir.getReturnValueF()));
      }
   }
}
