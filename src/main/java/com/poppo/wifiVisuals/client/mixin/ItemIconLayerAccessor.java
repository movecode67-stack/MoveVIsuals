package com.poppo.wifiVisuals.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.item.ItemRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin(LayerRenderState.class)
public interface ItemIconLayerAccessor {
   @Accessor("tints")
   int[] getWifiTints();

   @Accessor("model")
   BakedModel getWifiModel();
}
