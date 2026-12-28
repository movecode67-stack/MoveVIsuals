package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
record KillPlayerSkin(Identifier texture, boolean slim) {
   static KillPlayerSkin of(Voxels.Body body, LivingEntity living) {
      if (body.skin != null) {
         return new KillPlayerSkin(body.skin, body.slim);
      }

      if (living == null) {
         return null;
      }

      Identifier texture = Mc.skinTexture(living);
      return texture == null ? null : new KillPlayerSkin(texture, Mc.slimSkin(living));
   }

   KillShowcase.Puppet model() {
      return new KillShowcase.Puppet(this.slim);
   }

   VertexConsumer vertices(Shapes.Ctx c) {
      return c.blocks(Mc.skinLayer(this.texture));
   }
}
