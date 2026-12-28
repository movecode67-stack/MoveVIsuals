package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.client.render.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(EntityRenderer.class)
public abstract class NameTagMixin {
   @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
   private void wifi$markPlayer(Entity entity, CallbackInfoReturnable<Text> cir) {
      if (entity instanceof PlayerEntity player) {
         Text name = (Text)cir.getReturnValue();
         Text marked = WifiBadge.decorate(name, player);
         if (marked != name) {
            cir.setReturnValue(marked);
         }
      }
   }
}
