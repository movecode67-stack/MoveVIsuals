package com.poppo.wifiVisuals.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.data.TrackedData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin(PlayerEntity.class)
public interface PlayerModelPartsAccessor {
   @Accessor("PLAYER_MODEL_PARTS")
   static TrackedData<Byte> wifi$modelParts() {
      throw new AssertionError();
   }
}
