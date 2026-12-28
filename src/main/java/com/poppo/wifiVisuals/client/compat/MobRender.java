package com.poppo.wifiVisuals.client.compat;

import com.poppo.wifiVisuals.client.render.world.fx.MobMesh;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.EntityRenderer;

@Environment(EnvType.CLIENT)
public final class MobRender {
   private MobRender() {
   }

   public static MobMesh capture(LivingEntity e, float tickDelta) {
      try {
         EntityRenderer renderer = MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(e);
         EntityRenderState state = renderer.getAndUpdateRenderState(e, tickDelta);
         if (state instanceof LivingEntityRenderState body) {
            body.bodyYaw = 0.0F;
            body.deathTime = 0.0F;
            body.hurt = false;
            body.invisible = false;
            body.displayName = null;
            body.leashData = null;
            MobMesh mesh = new MobMesh();
            renderer.render(state, new MatrixStack(), mesh::of, 15728880);
            return mesh;
         } else {
            return null;
         }
      } catch (RuntimeException | LinkageError ex) {
         return null;
      }
   }
}
