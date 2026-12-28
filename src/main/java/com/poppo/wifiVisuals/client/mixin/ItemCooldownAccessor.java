package com.poppo.wifiVisuals.client.mixin;

import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.ItemCooldownManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Environment(EnvType.CLIENT)
@Mixin(ItemCooldownManager.class)
public interface ItemCooldownAccessor {
   @Accessor("entries")
   Map<?, ?> wifi$getEntries();

   @Accessor("tick")
   int wifi$getTick();
}
