package com.poppo.wifiVisuals.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.Source;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Environment(EnvType.CLIENT)
@Mixin(Source.class)
public interface SourceInvoker {
   @Invoker("create")
   static Source wifi$create() {
      throw new AssertionError();
   }
}
