package com.poppo.wifiVisuals.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.render.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin(OverlayTexture.class)
public interface OverlayTextureAccessor {
   @Accessor("texture")
   NativeImageBackedTexture getWifiTexture();
}
