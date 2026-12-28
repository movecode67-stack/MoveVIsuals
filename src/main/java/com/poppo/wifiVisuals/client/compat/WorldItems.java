package com.poppo.wifiVisuals.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.mixin.ItemIconLayerAccessor;
import com.poppo.wifiVisuals.client.mixin.ItemIconStateAccessor;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticTrail;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.item.ItemRenderState;

import net.minecraft.client.render.model.BakedModel;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.util.math.random.Random;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.item.ModelTransformationMode;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.render.item.ItemRenderState.LayerRenderState;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import org.joml.Matrix3f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class WorldItems {
   private static final List<WorldItems.Request> QUEUE = new ArrayList();
   private static final int LIGHT = 15728880;
   private static Immediate immediate;
   private static final ItemRenderState ICON_MODEL = new ItemRenderState();
   private static final Random ICON_RANDOM = Random.create(0L);

   private WorldItems() {
   }

   public static net.minecraft.client.texture.Sprite iconSprite(ItemStack stack) {
      MinecraftClient mc = MinecraftClient.getInstance();
      ICON_MODEL.clear();
      mc.getItemModelManager().update(ICON_MODEL, stack, ModelTransformationMode.field_4317, mc.world, null, 0);
      ICON_RANDOM.setSeed(0L);
      return ICON_MODEL.getParticleSprite(ICON_RANDOM);
   }

   public static List<WorldItems.IconLayer> armorIconLayers(ItemStack stack) {
      if (!stack.isIn(ItemTags.field_48803) && !stack.contains(DataComponentTypes.field_49644) && !stack.contains(DataComponentTypes.field_49607)) {
         return List.of();
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      ICON_MODEL.clear();
      mc.getItemModelManager().update(ICON_MODEL, stack, ModelTransformationMode.field_4317, mc.world, null, 0);
      List<WorldItems.IconLayer> result = new ArrayList(3);
      ItemIconStateAccessor state = (ItemIconStateAccessor)ICON_MODEL;
      LayerRenderState[] layers = state.getWifiIconLayers();

      for (int i = 0; i < state.getWifiLayerCount(); i++) {
         LayerRenderState layer = layers[i];
         ItemIconLayerAccessor access = (ItemIconLayerAccessor)layer;
         int[] tints = access.getWifiTints();
         BakedModel model = access.getWifiModel();
         if (model != null) {
            ICON_RANDOM.setSeed(42L);
            appendIconLayers(result, model.getQuads(null, null, ICON_RANDOM), tints);
            ICON_RANDOM.setSeed(42L);
            appendIconLayers(result, model.getQuads(null, Direction.field_11035, ICON_RANDOM), tints);
         }
      }

      return result;
   }

   private static void appendIconLayers(List<WorldItems.IconLayer> result, List<BakedQuad> quads, int[] tints) {
      for (BakedQuad quad : quads) {
         if (quad.getFace() == Direction.field_11035) {
            int index = quad.getTintIndex();
            int tint = index >= 0 && tints != null && index < tints.length ? tints[index] | 0xFF000000 : -1;
            WorldItems.IconLayer icon = new WorldItems.IconLayer(quad.getSprite(), tint);
            if (!result.contains(icon)) {
               result.add(icon);
            }
         }
      }
   }

   public static void add(ItemStack stack, float x, float y, float z, float size) {
      add(stack, x, y, z, size, false);
   }

   public static void add(ItemStack stack, float x, float y, float z, float size, boolean upright) {
      if (stack != null && !stack.isEmpty() && !(size < 0.002F)) {
         QUEUE.add(new WorldItems.Request(stack.copy(), x, y, z, size, upright));
      }
   }

   private static Quaternionf upright(Quaternionf camera) {
      Vector3f right = new Vector3f(1.0F, 0.0F, 0.0F).rotate(camera);
      right.y = 0.0F;
      if (right.lengthSquared() < 1.0E-6F) {
         right.set(1.0F, 0.0F, 0.0F);
      }

      right.normalize();
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f back = new Vector3f(right).cross(up);
      return new Quaternionf().setFromNormalized(new Matrix3f(right, up, back));
   }

   public static void clear() {
      QUEUE.clear();
   }

   public static void flush() {
      if (!QUEUE.isEmpty()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world == null) {
            QUEUE.clear();
         } else {
            if (immediate == null) {
               immediate = VertexConsumerProvider.immediate(new BufferAllocator(65536));
            }

            Matrix4fStack view = RenderSystem.getModelViewStack();
            view.pushMatrix();
            view.set(PostFx.view());
            DiffuseLighting.enableForLevel();

            try {
               Quaternionf rot = new Quaternionf(Scene.preview() ? WorldDraw.rotation() : mc.gameRenderer.getCamera().getRotation());
               Quaternionf flat = upright(rot);
               MatrixStack matrices = new MatrixStack();

               for (WorldItems.Request r : QUEUE) {
                  matrices.push();
                  matrices.translate(r.x(), r.y(), r.z());
                  matrices.multiply(r.upright() ? flat : rot);
                  matrices.scale(r.size(), r.size(), r.size());
                  mc.getItemRenderer().renderItem(r.stack(), ModelTransformationMode.field_4317, 15728880, OverlayTexture.DEFAULT_UV, matrices, immediate, mc.world, 0);
                  matrices.pop();
               }

               immediate.draw();
            } finally {
               view.popMatrix();
               QUEUE.clear();
            }
         }
      }
   }

   public static void trails() {
      if (CosmeticTrail.any() && MinecraftClient.getInstance().world != null) {
         if (immediate == null) {
            immediate = VertexConsumerProvider.immediate(new BufferAllocator(65536));
         }

         Matrix4fStack view = RenderSystem.getModelViewStack();
         view.pushMatrix();
         view.set(PostFx.view());

         try {
            CosmeticTrail.draw((layer, shape) -> shape.accept(immediate.getBuffer(layer)), new MatrixStack());
            immediate.draw();
         } finally {
            view.popMatrix();
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record IconLayer(net.minecraft.client.texture.Sprite sprite, int tint) {
   }

   @Environment(EnvType.CLIENT)
   private record Request(ItemStack stack, float x, float y, float z, float size, boolean upright) {
   }
}
