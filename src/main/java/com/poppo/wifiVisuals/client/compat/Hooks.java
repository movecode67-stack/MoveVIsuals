package com.poppo.wifiVisuals.client.compat;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.gl.WifiShaders;
import com.poppo.wifiVisuals.client.core.Events;
import com.poppo.wifiVisuals.client.hud.HudManager;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AfterEntities;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.AfterSetup;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.BeforeBlockOutline;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.BeforeEntities;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents.Last;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.util.Identifier;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.ResourceManager;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.hit.HitResult.Type;

@Environment(EnvType.CLIENT)
public final class Hooks {
   private Hooks() {
   }

   public static void registerWorld() {
      Identifier early = WifiVisualsClient.id("sky_first");
      WorldRenderEvents.AFTER_SETUP.addPhaseOrdering(early, Event.DEFAULT_PHASE);
      WorldRenderEvents.AFTER_SETUP.register(early, (AfterSetup)context -> Events.onMainStart());
      WorldRenderEvents.BEFORE_ENTITIES.addPhaseOrdering(early, Event.DEFAULT_PHASE);
      WorldRenderEvents.BEFORE_ENTITIES.register(early, (BeforeEntities)context -> Events.onTerrainDone());
      WorldRenderEvents.BEFORE_ENTITIES.register((BeforeEntities)context -> Events.onBeforeEntities());
      WorldRenderEvents.AFTER_ENTITIES.register((AfterEntities)context -> {
         PostFx.afterBodies();
         WorldItems.flush();
         WorldItems.trails();
         Events.onBeforeTranslucent();
      });
      WorldRenderEvents.LAST.register((Last)context -> Events.onWorldEnd());
      WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((BeforeBlockOutline)(context, hit) -> {
         if (hit instanceof BlockHitResult bh && hit.getType() == Type.field_1332) {
            ClientWorld world = context.world();
            BlockPos pos = bh.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && world.getWorldBorder().contains(pos)) {
               Entity viewer = context.camera().getFocusedEntity();
               VoxelShape shape = state.getOutlineShape(world, pos, viewer == null ? ShapeContext.absent() : ShapeContext.of(viewer));
               return Events.onBlockOutline(pos, shape);
            } else {
               return true;
            }
         } else {
            return true;
         }
      });
      ResourceManagerHelper.get(ResourceType.field_14188).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
         public Identifier getFabricId() {
            return WifiVisualsClient.id("shaders");
         }

         public void reload(ResourceManager manager) {
            WifiShaders.clear();
         }
      });
   }

   public static void registerHud() {
      HudRenderCallback.EVENT.register(HudManager::render);
   }
}
