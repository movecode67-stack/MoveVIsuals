package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Environment(EnvType.CLIENT)
@Mixin(GameOptions.class)
public abstract class SyncedOptionsMixin {
   @ModifyArg(
      method = "getSyncedOptions",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/network/packet/c2s/common/SyncedClientOptions;<init>(Ljava/lang/String;ILnet/minecraft/network/message/ChatVisibility;ZILnet/minecraft/util/Arm;ZZLnet/minecraft/particle/ParticlesMode;)V"
      ),
      index = 4,
      require = 0
   )
   private int wifi$markModelParts(int parts) {
      return WifiBadge.markOptions(parts);
   }
}
