package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.render.world.HiddenBlocks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.chunk.ChunkRendererRegion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(ChunkRendererRegion.class)
public abstract class ChunkRendererRegionMixin {
   @Inject(method = "getBlockState", at = @At("HEAD"), cancellable = true, require = 0)
   private void wifi$hidden(BlockPos pos, CallbackInfoReturnable<BlockState> cir) {
      if (HiddenBlocks.any && HiddenBlocks.hidden(pos.asLong())) {
         cir.setReturnValue(Blocks.field_10124.getDefaultState());
      }
   }
}
