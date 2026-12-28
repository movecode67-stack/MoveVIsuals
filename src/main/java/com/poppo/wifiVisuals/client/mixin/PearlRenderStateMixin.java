package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.BigPearls;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.FlyingItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Environment(EnvType.CLIENT)
@Mixin(FlyingItemEntityRenderState.class)
public abstract class PearlRenderStateMixin implements BigPearls.RenderState {
   @Unique
   private boolean wifi$pearl;

   @Override
   public boolean wifi$isPearl() {
      return this.wifi$pearl;
   }

   @Override
   public void wifi$setPearl(boolean pearl) {
      this.wifi$pearl = pearl;
   }
}
