package com.poppo.wifiVisuals.client.compat;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.item.ModelTransformationMode;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class HandDraw {
   private static final Map<Item, Boolean> SOLID = new IdentityHashMap();
   private static boolean failed;

   private HandDraw() {
   }

   public static boolean solid(ItemStack stack) {
      return (Boolean)SOLID.computeIfAbsent(stack.getItem(), i -> {
         MinecraftClient mc = MinecraftClient.getInstance();
         ItemRenderState state = new ItemRenderState();
         mc.getItemModelManager().update(state, stack, ModelTransformationMode.field_4317, mc.world, null, 0);
         return state.isSideLit();
      });
   }

   public static boolean slim(AbstractClientPlayerEntity player) {
      return Mc.slimSkin(player);
   }

   public static float pivotY(AbstractClientPlayerEntity player) {
      return ((PlayerEntityModel)renderer(player).getModel()).rightArm.getDefaultTransform().pivotY();
   }

   private static PlayerEntityRenderer renderer(AbstractClientPlayerEntity player) {
      return (PlayerEntityRenderer)MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(player);
   }

   public static void arm(AbstractClientPlayerEntity player, Arm arm, ItemStack stack, MatrixStack matrices, VertexConsumerProvider queue, int light) {
      if (!failed) {
         boolean right = arm == Arm.field_6183;

         try {
            Matrix4f at = SwingAnimations.arm(player, stack, matrices.peek().getPositionMatrix(), right, slim(player), pivotY(player));
            if (at != null) {
               draw(player, right, at, queue, light);
            }
         } catch (RuntimeException e) {
            failed = true;
            WifiVisualsClient.LOGGER.warn("Drawing the arm in first person failed", e);
         }
      }
   }

   private static void draw(AbstractClientPlayerEntity player, boolean right, Matrix4f at, VertexConsumerProvider queue, int light) {
      MatrixStack m = new MatrixStack();
      m.multiplyPositionMatrix(at);
      PlayerEntityRenderer renderer = renderer(player);
      boolean sleeve = Mc.partVisible(player, right ? PlayerModelPart.field_7570 : PlayerModelPart.field_7568);
      if (right) {
         renderer.renderRightArm(m, queue, light, Mc.skinTexture(player), sleeve);
      } else {
         renderer.renderLeftArm(m, queue, light, Mc.skinTexture(player), sleeve);
      }
   }

   public static void stage(Stage s, VertexConsumerProvider queue) {
      Play.InHand held = s.inHand();
      if (held != null) {
         MinecraftClient mc = MinecraftClient.getInstance();
         int light = 15728880;
         Matrix4f camera = new Matrix4f(s.view()).invert();
         if (held.arm() != null) {
            draw(mc.player, true, new Matrix4f(camera).mul(held.arm()), queue, light);
         }

         MatrixStack m = new MatrixStack();
         m.multiplyPositionMatrix(new Matrix4f(camera).mul(held.item()));
         mc.gameRenderer.firstPersonRenderer.renderItem(s.hero().entity, held.stack(), ModelTransformationMode.field_4322, false, m, queue, light);
      }
   }
}
