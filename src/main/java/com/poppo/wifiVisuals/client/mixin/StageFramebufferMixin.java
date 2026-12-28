package com.poppo.wifiVisuals.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.poppo.wifiVisuals.client.compat.StageView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Environment(EnvType.CLIENT)
@Mixin(MinecraftClient.class)
public abstract class StageFramebufferMixin {
   @ModifyReturnValue(method = "getFramebuffer", at = @At("RETURN"))
   private Framebuffer wifi$stageFramebuffer(Framebuffer main) {
      Framebuffer stage = StageView.drawing();
      return stage != null ? stage : main;
   }
}
