package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.MoveCapes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(AbstractClientPlayerEntity.class)
public abstract class PlayerSkinMixin {
   @Inject(method = "getSkinTextures", at = @At("RETURN"), cancellable = true)
   private void wifi$customCape(CallbackInfoReturnable<SkinTextures> cir) {
      Identifier cape = MoveCapes.capeFor((AbstractClientPlayerEntity)this);
      SkinTextures skin = (SkinTextures)cir.getReturnValue();
      if (cape != null && skin != null) {
         cir.setReturnValue(new SkinTextures(skin.comp_1626(), skin.comp_1911(), cape, cape, skin.comp_1629(), skin.comp_1630()));
      }
   }
}
