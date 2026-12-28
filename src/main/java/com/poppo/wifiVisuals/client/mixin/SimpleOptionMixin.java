package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.ambience.Fullbright;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(SimpleOption.class)
public abstract class SimpleOptionMixin<T> {
   @Inject(method = "getValue", at = @At("RETURN"), cancellable = true)
   private void wifi$gamma(CallbackInfoReturnable<T> cir) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc != null && mc.options != null) {
         if (this == mc.options.getGamma()) {
            if (cir.getReturnValue() instanceof Double d) {
               double v = Fullbright.gamma(d);
               if (v != d) {
                  T boxed = (T)v;
                  cir.setReturnValue(boxed);
               }
            }
         }
      }
   }
}
