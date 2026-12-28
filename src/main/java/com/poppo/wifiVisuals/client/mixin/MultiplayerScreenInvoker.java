package com.poppo.wifiVisuals.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Environment(EnvType.CLIENT)
@Mixin(MultiplayerScreen.class)
public interface MultiplayerScreenInvoker {
   @Invoker("refresh")
   void wifi$refresh();
}
