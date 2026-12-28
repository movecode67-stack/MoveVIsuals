package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Hooks;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.WorldItems;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.modules.ambience.Aurora;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import com.poppo.wifiVisuals.client.modules.ambience.Lyrics3D;
import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.modules.entity.PlayerEsp;
import com.poppo.wifiVisuals.client.modules.hud.HotbarCustomizer;
import com.poppo.wifiVisuals.client.modules.world.BlockOutline;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.HologramText;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticTrail;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStarted;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.Game;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class Events {
   public static final boolean SKY_BEFORE_TERRAIN = FabricLoader.getInstance().isModLoaded("distanthorizons") || FabricLoader.getInstance().isModLoaded("voxy");

   private Events() {
   }

   static void register() {
      ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> {
         Wifi.autosave();
         WebsiteConnection.tick(client);
         UpdateNotice.tick(client);
         MenuHint.tick(client);
         MenuBackground.tickFiles();
         HotbarCustomizer.tickSettings();
         CosmeticTrail.tick();
         Emotes.tick();
         LivePreview.tick();
         if (client.player != null && client.world != null) {
            Wifi.modules().tick();
            WifiBadge.tick(client);
            ShieldTracker.tick();
            Fx.tick();
         } else {
            ServerTickRate.clear();
            WifiBadge.clear();
            Fx.clear();
            Shapes.clear();
            Debris.clear();
         }
      });
      Hooks.registerWorld();
      AttackEntityCallback.EVENT.register((AttackEntityCallback)(player, world, hand, entity, hitResult) -> {
         if (player == MinecraftClient.getInstance().player) {
            ShieldTracker.onAttack(entity);
            Combat.onAttack(entity);
            Wifi.modules().attack(entity);
         }

         return ActionResult.PASS;
      });
      ServerLivingEntityEvents.AFTER_DEATH.register(KillEffects::serverDeath);
      ClientReceiveMessageEvents.GAME.register((Game)(message, overlay) -> KillEffects.onServerMessage(message));
      ClientLifecycleEvents.CLIENT_STARTED.register((ClientStarted)client -> Wifi.finishConfigMigration());
      ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> {
         Wifi.saveNow();
         WebsiteConnection.stop();
      });
   }

   public static void onMainStart() {
      if (SKY_BEFORE_TERRAIN) {
         drawSky();
      }
   }

   public static void onTerrainDone() {
      if (!SKY_BEFORE_TERRAIN) {
         drawSky();
      }
   }

   private static void drawSky() {
      CustomSky.renderPass();
      Aurora.renderOverlay();
   }

   public static void onBeforeEntities() {
      drawBeforeEntities();
      collectForEntities();
   }

   public static void drawBeforeEntities() {
      PostFx.beforeEntities(false);
      Lyrics3D.beforeEntities();
   }

   public static void collectForEntities() {
      WorldItems.clear();
      HologramText.beginFrame();
      float td = tickDelta();
      PlayerEsp.beforeEntities(td);
   }

   public static void onBeforeTranslucent() {
      Wifi.modules().renderBeforeTranslucent(tickDelta());
   }

   public static void onAfterPost(float tickDelta) {
      if (Wifi.modules() != null) {
         try {
            Mc.withWorldView(() -> {
               try {
                  HologramText.redraw();
               } catch (RuntimeException e) {
                  WifiVisualsClient.LOGGER.debug("Drawing the hologram text again failed", e);
               }

               Wifi.modules().renderAfterPost(tickDelta);
            });
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("Drawing over the world failed", e);
         }
      }
   }

   public static void onWorldEnd() {
      float td = tickDelta();
      Wifi.modules().renderWorld(td);
      Shapes.render();
      Debris.render();
      Fx.render(td);
   }

   public static boolean onBlockOutline(BlockPos pos, VoxelShape shape) {
      BlockOutline module = Wifi.modules().get(BlockOutline.class);
      return module != null && module.isEnabled() ? module.renderOutline(pos, shape, tickDelta()) : true;
   }

   static float tickDelta() {
      return Mc.tickDelta();
   }
}
