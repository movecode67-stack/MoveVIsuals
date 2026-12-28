package com.poppo.wifiVisuals.client.compat;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.exceptions.AuthenticationException;
import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.Window;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.Text;
import net.minecraft.text.HoverEvent;
import net.minecraft.block.BlockState;
import net.minecraft.util.Identifier;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;
import net.minecraft.sound.SoundEvent;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.util.math.random.Random;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.BuiltBuffer;

import net.minecraft.world.biome.Biome.Precipitation;


import net.minecraft.client.session.Session.AccountType;
import net.minecraft.client.util.InputUtil.Type;
import net.minecraft.client.util.SkinTextures.Model;
import org.joml.Matrix4fStack;

@Environment(EnvType.CLIENT)
public final class Mc {
   private Mc() {
   }

   private static MinecraftClient mc() {
      return MinecraftClient.getInstance();
   }

   public static Vec3d camPos(Camera camera) {
      return camera.getPos();
   }

   public static Vec3d camPos() {
      return camPos(mc().gameRenderer.getCamera());
   }

   public static float tickDelta() {
      return tickDelta(mc().getRenderTickCounter());
   }

   public static float tickDelta(RenderTickCounter counter) {
      return counter.getTickDelta(true);
   }

   public static void withWorldView(Runnable r) {
      Matrix4fStack stack = RenderSystem.getModelViewStack();
      stack.pushMatrix();
      stack.set(PostFx.view());

      try {
         r.run();
      } finally {
         stack.popMatrix();
      }
   }

   public static void withoutFog(Runnable r) {
      net.minecraft.client.render.Fog fog = RenderSystem.getShaderFog();
      RenderSystem.setShaderFog(net.minecraft.client.render.Fog.DUMMY);

      try {
         r.run();
      } finally {
         RenderSystem.setShaderFog(fog);
      }
   }

   public static void drawInWorld(RenderLayer layer, BuiltBuffer built) {
      drawInWorld(() -> layer.draw(built));
   }

   public static void drawInWorld(Runnable draw) {
      Matrix4fStack stack = RenderSystem.getModelViewStack();
      stack.pushMatrix();
      stack.set(PostFx.view());

      try {
         draw.run();
      } finally {
         stack.popMatrix();
      }
   }

   public static double lastX(Entity e) {
      return e.prevX;
   }

   public static double lastY(Entity e) {
      return e.prevY;
   }

   public static double lastZ(Entity e) {
      return e.prevZ;
   }

   public static float lastBodyYaw(LivingEntity e) {
      return e.prevBodyYaw;
   }

   public static ClickEvent openUrl(String url) {
      return new ClickEvent(net.minecraft.text.ClickEvent.Action.field_11749, url);
   }

   public static OtherClientPlayerEntity figure(ClientWorld world, GameProfile profile) {
      return new OtherClientPlayerEntity(world, profile) {
         public boolean isPartVisible(PlayerModelPart part) {
            ClientPlayerEntity me = MinecraftClient.getInstance().player;
            return me == null || me.isPartVisible(part);
         }
      };
   }

   public static void applyPart(ModelPart part, MatrixStack matrices) {
      part.rotate(matrices);
   }

   public static boolean isHelmet(ItemStack stack) {
      return ArmorFeatureRenderer.hasModel(stack, EquipmentSlot.field_6169);
   }

   public static HoverEvent showText(Text text) {
      return new HoverEvent(net.minecraft.text.HoverEvent.Action.field_24342, text);
   }

   public static float lastHeadYaw(LivingEntity e) {
      return e.prevHeadYaw;
   }

   public static float walkSwing(LivingEntity e, float tickDelta) {
      return (float)Math.cos(e.limbAnimator.getPos(tickDelta) * 0.6662F) * e.limbAnimator.getSpeed(tickDelta);
   }

   public static boolean isGliding(LivingEntity e) {
      return e.isGliding();
   }

   public static int selectedSlot(PlayerInventory inventory) {
      return inventory.selectedSlot;
   }

   public static float shieldDisableSeconds(PlayerEntity player) {
      return player.disablesShield() ? 5.0F : 0.0F;
   }

   public static Identifier skinTexture(Entity e) {
      return e instanceof AbstractClientPlayerEntity p ? p.getSkinTextures().comp_1626() : null;
   }

   public static boolean slimSkin(Entity e) {
      return e instanceof AbstractClientPlayerEntity p && p.getSkinTextures().comp_1629() == Model.field_41122;
   }

   public static Identifier entityTexture(LivingEntity e, float tickDelta) {
      try {
         EntityRenderer renderer = mc().getEntityRenderDispatcher().getRenderer(e);
         if (renderer instanceof LivingEntityRenderer living && renderer.getAndUpdateRenderState(e, tickDelta) instanceof LivingEntityRenderState ls) {
            return living.getTexture(ls);
         }
      } catch (RuntimeException var6) {
      }

      return null;
   }

   public static Identifier cooldownGroup(ItemCooldownManager cooldowns, ItemStack stack) {
      return cooldowns.getGroup(stack);
   }

   public static float cooldownProgress(ItemCooldownManager cooldowns, ItemStack stack, float tickDelta) {
      return cooldowns.getCooldownProgress(stack, tickDelta);
   }

   public static List<BakedQuad> blockQuads(BlockState state, long seed, boolean withBottom) {
      List<BakedQuad> quads = new ArrayList();
      BakedModel model = mc().getBlockRenderManager().getModel(state);
      Random random = Random.create(seed);

      for (Direction d : Direction.values()) {
         if (withBottom || d != Direction.field_11033) {
            random.setSeed(seed);
            quads.addAll(model.getQuads(state, d, random));
         }
      }

      random.setSeed(seed);
      quads.addAll(model.getQuads(state, null, random));
      return quads;
   }

   public static boolean tinted(BakedQuad quad) {
      return quad.hasTint();
   }

   public static RenderLayer entityBlockLayer(BlockState state) {
      return RenderLayers.getEntityBlockLayer(state);
   }

   public static BlockState chain() {
      return Blocks.field_23985.getDefaultState();
   }

   public static Precipitation precipitation(Biome biome, BlockPos pos, World world) {
      return biome.getPrecipitation(pos, world.getSeaLevel());
   }

   public static double mouseX() {
      Window w = mc().getWindow();
      return mc().mouse.getX() * w.getScaledWidth() / Math.max(1, w.getWidth());
   }

   public static double mouseY() {
      Window w = mc().getWindow();
      return mc().mouse.getY() * w.getScaledHeight() / Math.max(1, w.getHeight());
   }

   public static boolean isKeyDown(int key) {
      return InputUtil.isKeyPressed(mc().getWindow().getHandle(), key);
   }

   public static KeyBinding keyBinding(String translationKey, int defaultKey) {
      return new KeyBinding(translationKey, Type.field_1668, defaultKey, "key.category.move-visuals.main");
   }

   public static float masterForOwnSources(MinecraftClient mc) {
      return 1.0F;
   }

   public static SoundInstance uiSound(SoundEvent sound, float pitch, float volume) {
      return PositionedSoundInstance.master(sound, pitch, volume);
   }

   public static int argb(NativeImage image, int x, int y) {
      return image.getColorArgb(x, y);
   }

   public static void setArgb(NativeImage image, int x, int y, int argb) {
      image.setColorArgb(x, y, argb);
   }

   public static void registerCapeTexture(Identifier id, NativeImage image) {
      mc().getTextureManager().registerTexture(id, new NativeImageBackedTexture(image));
   }

   public static void registerLinearTexture(Identifier id, NativeImage image, String debugName) {
      NativeImageBackedTexture texture = new NativeImageBackedTexture(image);
      mc().getTextureManager().registerTexture(id, texture);
      texture.setFilter(true, false);
   }

   public static Identifier capeTexture(PlayerEntity p) {
      return p instanceof AbstractClientPlayerEntity a ? a.getSkinTextures().comp_1627() : null;
   }

   public static boolean partVisible(PlayerEntity p, PlayerModelPart part) {
      return p.isPartVisible(part);
   }

   public static RenderLayer capeLayer(Identifier texture) {
      return RenderLayer.getEntityCutoutNoCull(texture);
   }

   public static RenderLayer skinLayer(Identifier texture) {
      return RenderLayer.getEntityTranslucent(texture);
   }

   public static float litNormal(boolean front) {
      return 1.0F;
   }

   public static RenderLayer skinGlowLayer(Identifier texture) {
      return RenderLayer.getEyes(texture);
   }

   public static Predicate<String> sessionJoin() {
      MinecraftClient client = MinecraftClient.getInstance();
      Session session = client.getSession();
      if (session.getAccountType() != AccountType.field_34962) {
         return null;
      } else {
         UUID id = session.getUuidOrNull();
         String token = session.getAccessToken();
         if (id != null && token != null && token.length() >= 32) {
            MinecraftSessionService service = client.getSessionService();
            return serverId -> {
               try {
                  service.joinServer(id, token, serverId);
                  return true;
               } catch (AuthenticationException | RuntimeException e) {
                  return false;
               }
            };
         } else {
            return null;
         }
      }
   }
}
