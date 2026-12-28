package com.poppo.wifiVisuals.client.compat;

import com.poppo.wifiVisuals.client.wardrobe.CosmeticDraw;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

@Environment(EnvType.CLIENT)
public final class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
   private CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
      super(context);
   }

   public static void register() {
      LivingEntityFeatureRendererRegistrationCallback.EVENT.register((LivingEntityFeatureRendererRegistrationCallback)(type, renderer, helper, context) -> {
         if (renderer instanceof PlayerEntityRenderer players) {
            helper.register(new CosmeticFeature(players));
         }
      });
   }

   public void render(MatrixStack matrices, VertexConsumerProvider buffers, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
      PlayerEntity p = CosmeticDraw.wearer(state.id);
      if (p != null) {
         CosmeticDraw.body(new CosmeticDraw.Sink() {
            @Override
            public void draw(RenderLayer layer, Consumer<VertexConsumer> shape) {
               shape.accept(buffers.getBuffer(layer));
            }

            @Override
            public Object key() {
               return CosmeticFeature.class;
            }
         }, matrices, light, p, (BipedEntityModel<?>)this.getContextModel());
      }
   }
}
