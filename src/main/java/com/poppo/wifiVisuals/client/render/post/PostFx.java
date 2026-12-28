package com.poppo.wifiVisuals.client.render.post;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.PostGpu;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.modules.ambience.AmbientParticles;
import com.poppo.wifiVisuals.client.modules.ambience.Atmosphere;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import com.poppo.wifiVisuals.client.modules.ambience.Fog;
import com.poppo.wifiVisuals.client.modules.ambience.WetFloor;
import com.poppo.wifiVisuals.client.modules.camera.HandShader;
import com.poppo.wifiVisuals.client.modules.camera.MotionBlur;
import com.poppo.wifiVisuals.client.modules.entity.EntityGlow;
import com.poppo.wifiVisuals.client.modules.entity.GlassOutline;
import com.poppo.wifiVisuals.client.modules.entity.HitWave;
import com.poppo.wifiVisuals.client.modules.entity.TargetEsp;
import com.poppo.wifiVisuals.client.modules.world.ColorGrading;
import com.poppo.wifiVisuals.client.modules.world.EdgeGlow;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class PostFx {
   private static final int RIPPLES = 8;
   private static final int BOXES = 16;
   private static final int UBO_SIZE = 1216;
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Matrix4f PROJ = new Matrix4f();
   private static final Matrix4f INV_VIEW = new Matrix4f();
   private static final Matrix4f INV_PROJ = new Matrix4f();
   private static boolean captured;
   private static final int MOTION_SIZE = 96;
   private static final Matrix4f PREV_VIEW_PROJ = new Matrix4f();
   private static double prevCamX;
   private static double prevCamY;
   private static double prevCamZ;
   private static boolean prevValid;
   private static final int ATMO_SIZE = 160;
   private static final int GRADE_SIZE = 96;
   private static boolean terrainColorValid;
   private static boolean terrainValid;
   private static final int BOX_STRIDE = 9;
   private static final int FLAG_AURA = 5;
   private static final int FLAG_TARGET = 6;
   private static final int FLAG_GLASS = 7;
   private static final int FLAG_PLAYER = 8;
   private static final float[] BOX = new float[144];
   private static final float[] AURA = new float[11];
   private static final int GLASS_SIZE = 336;
   private static final float[] GLASS_HITS = new float[64];
   private static boolean glassFailed;
   private static final double[] BOX_DIST = new double[16];
   private static int boxCount;
   private static boolean depthReady;
   private static boolean handRendered;
   private static boolean handFailed;
   private static boolean handBackReady;
   private static boolean failed;
   private static double failedUntil = -1.0;
   private static int failures;
   private static double lastFailure = -1.0E9;
   private static Matrix4f viewOverride;
   private static boolean exactHook;
   private static boolean entityValid;
   private static boolean entityColorValid;
   private static boolean bodiesValid;
   private static final Matrix4f STAGE_PREV = new Matrix4f();
   private static double stagePrevX;
   private static double stagePrevY;
   private static double stagePrevZ;
   private static double stagePrevTime = -100.0;
   private static boolean stageFailed;

   private PostFx() {
   }

   public static void capture(Matrix4f view, Matrix4f projection) {
      VIEW.set(view);
      PROJ.set(projection);
      VIEW.invert(INV_VIEW);
      PROJ.invert(INV_PROJ);
      captured = true;
   }

   public static Matrix4f view() {
      return viewOverride != null ? viewOverride : VIEW;
   }

   public static void viewOverride(Matrix4f view) {
      viewOverride = view;
   }

   public static Matrix4f projection() {
      return PROJ;
   }

   public static boolean hasMatrices() {
      return captured;
   }

   private static <T extends Module> T module(Class<T> type) {
      return Wifi.modules() == null ? null : Wifi.modules().get(type);
   }

   public static void beforeEntities(boolean exact) {
      if (exact) {
         exactHook = true;
      } else if (exactHook) {
         return;
      }

      terrainValid = false;
      terrainColorValid = false;
      if (captured && !off()) {
         WetFloor wet = module(WetFloor.class);
         EntityGlow aura = module(EntityGlow.class);
         GlassOutline glass = module(GlassOutline.class);
         boolean wetOn = wet != null && wet.shouldRender();
         boolean auraOn = aura != null && aura.isEnabled();
         boolean glassOn = glass != null && glass.isEnabled() && !glassFailed;
         HitWave wave = module(HitWave.class);
         boolean waveOn = wave != null && wave.isEnabled() && !glassFailed;
         boolean targetGlow = TargetEsp.glowTarget() != null;
         Atmosphere atmo = module(Atmosphere.class);
         boolean atmoOn = atmo != null && atmo.shouldRender();
         EdgeGlow edges = module(EdgeGlow.class);
         boolean edgeTargets = edges != null && edges.isEnabled() && edges.world.on() && edges.targetId() > 0.0F;
         if (wetOn || auraOn || glassOn || waveOn || targetGlow || atmoOn || edgeTargets) {
            try {
               PostGpu.prepare();
               PostGpu.copyDepth(PostGpu.Tex.TERRAIN_DEPTH);
               terrainValid = true;
               if (glassOn || atmoOn) {
                  PostGpu.copyColor(PostGpu.Tex.TERRAIN_COLOR);
                  terrainColorValid = true;
               }
            } catch (RuntimeException e) {
               fail(e);
            }
         }
      }
   }

   public static void afterBodies() {
      bodiesValid = false;
      if (captured && !off() && terrainValid && !glassFailed) {
         GlassOutline glass = module(GlassOutline.class);
         HitWave wave = module(HitWave.class);
         if (glass != null && glass.isEnabled() || wave != null && wave.isEnabled()) {
            try {
               PostGpu.copyDepth(PostGpu.Tex.ENTITY_DEPTH);
               bodiesValid = true;
            } catch (RuntimeException e) {
               fail(e);
            }
         }
      }
   }

   public static void afterEntities() {
      entityValid = false;
      entityColorValid = false;
      if (captured && !off() && terrainValid) {
         Atmosphere atmo = module(Atmosphere.class);
         boolean atmoOn = atmo != null && atmo.shouldRender();
         GlassOutline glass = module(GlassOutline.class);
         HitWave wave = module(HitWave.class);
         boolean bodies = !glassFailed && (glass != null && glass.isEnabled() || wave != null && wave.isEnabled());
         if (atmoOn || bodies) {
            try {
               PostGpu.copyDepth(PostGpu.Tex.ENTITY_DEPTH);
               entityValid = true;
               if (atmoOn && terrainColorValid) {
                  PostGpu.copyColor(PostGpu.Tex.ENTITY_COLOR);
                  entityColorValid = true;
               }
            } catch (RuntimeException e) {
               fail(e);
            }
         }
      }
   }

   public static void afterWorld(float tickDelta) {
      handRendered = false;
      depthReady = false;
      boolean terrain = terrainValid;
      terrainValid = false;
      boolean entities = entityValid;
      entityValid = false;
      boolean bodies = entities || bodiesValid;
      bodiesValid = false;
      boolean entityColors = entities && entityColorValid && terrainColorValid;
      entityColorValid = false;
      if (captured && !off()) {
         WetFloor wet = module(WetFloor.class);
         Fog fog = module(Fog.class);
         Atmosphere atmo = module(Atmosphere.class);
         MotionBlur blur = module(MotionBlur.class);
         AmbientParticles particles = module(AmbientParticles.class);
         EdgeGlow glow = module(EdgeGlow.class);
         EntityGlow aura = module(EntityGlow.class);
         GlassOutline glass = module(GlassOutline.class);
         HitWave wave = module(HitWave.class);
         TargetEsp esp = module(TargetEsp.class);
         LivingEntity glowTarget = esp != null && esp.isEnabled() ? TargetEsp.glowTarget() : null;
         if (wet != null) {
            wet.update(tickDelta);
         }

         if (fog != null) {
            fog.update();
         }

         if (atmo != null && atmo.isEnabled()) {
            atmo.update();
         }

         boolean atmoOn = atmo != null && atmo.shouldRender();
         boolean blurOn = blur != null && blur.isEnabled();
         Vec3d camNow = Mc.camPos();
         boolean wetOn = wet != null && wet.shouldRender();
         boolean fogOn = fog != null && fog.shouldRender();
         boolean particlesOn = particles != null && particles.isEnabled() && particles.hasParticles();
         boolean glowOn = glow != null && glow.isEnabled();
         boolean auraOn = aura != null && aura.isEnabled() && terrain;
         boolean glassOn = glass != null && glass.isEnabled() && terrain && !glassFailed;
         boolean waveOn = wave != null && wave.isEnabled() && terrain && !glassFailed && wave.active();
         boolean targetGlowOn = glowTarget != null && terrain;
         if (!wetOn && !fogOn && !atmoOn && !particlesOn && !glowOn && !auraOn && !blurOn && !glassOn && !waveOn && !targetGlowOn) {
            rememberFrame(camNow);
         } else {
            try {
               MinecraftClient mc = MinecraftClient.getInstance();
               int oldW = PostGpu.width();
               int oldH = PostGpu.height();
               PostGpu.prepare();
               if (oldW != PostGpu.width() || oldH != PostGpu.height()) {
                  terrain = false;
               }

               auraOn &= terrain;
               glassOn &= terrain;
               waveOn &= terrain;
               targetGlowOn &= terrain;
               CustomSky sky = module(CustomSky.class);
               boolean probeOn = wetOn && sky != null && CustomSky.replacesVanilla();
               boolean glowBodies = glowOn && glow.world.on() && glow.targetId() > 0.0F;
               collectBoxes(
                  mc,
                  tickDelta,
                  wetOn || auraOn || glassOn || waveOn || targetGlowOn || glowBodies,
                  auraOn ? aura : null,
                  glassOn ? glass : null,
                  waveOn ? wave : null,
                  targetGlowOn ? glowTarget : null
               );
               auraFrom(aura, false);
               writeUniforms(wet, fog, fogOn, glow, sky, terrain, probeOn, 5, camNow, false);
               if (glowOn || particlesOn) {
                  PostGpu.copyDepth(PostGpu.Tex.DEPTH);
                  depthReady = true;
               }

               if (probeOn) {
                  PostGpu.probe(WorldPipelines.NOISE_TEXTURE);
               }

               if (wetOn) {
                  PostGpu.screen(
                     "post_wet",
                     PostGpu.Tex.MAIN_DEPTH,
                     PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false),
                     PostGpu.Bind.wrapX("ProbeSampler", PostGpu.Tex.PROBE)
                  );
               }

               if (auraOn && boxCount > 0) {
                  PostGpu.screen("post_aura", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false));
               }

               if (targetGlowOn && boxCount > 0) {
                  auraFrom(esp);
                  writeUniforms(wet, fog, fogOn, glow, sky, terrain, probeOn, 6, camNow, false);
                  PostGpu.screen("post_aura", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false));
               }

               boolean bodyDepth = terrain && bodies;
               if (glassOn && boxCount > 0) {
                  glassPass(glass, camNow, tickDelta, bodyDepth);
               }

               if (waveOn && boxCount > 0) {
                  wavePass(wave, camNow, tickDelta, bodyDepth);
               }

               if (fogOn) {
                  PostGpu.screen("post_fog", PostGpu.Tex.MAIN_DEPTH);
               }

               if (atmoOn) {
                  PostGpu.uniforms(PostGpu.Block.ATMO, 160, b -> atmo.write(b, VIEW, PROJ));
                  PostGpu.screen(
                     "post_atmo",
                     PostGpu.Tex.MAIN_DEPTH,
                     PostGpu.Bind.ubo(PostGpu.Block.ATMO),
                     PostGpu.Bind.tex("TerrainDepthSampler", terrain ? PostGpu.Tex.TERRAIN_DEPTH : PostGpu.Tex.MAIN_DEPTH, false),
                     PostGpu.Bind.tex("EntityDepthSampler", terrain && entities ? PostGpu.Tex.ENTITY_DEPTH : PostGpu.Tex.MAIN_DEPTH, false),
                     PostGpu.Bind.tex("TerrainColorSampler", terrain && entityColors ? PostGpu.Tex.TERRAIN_COLOR : PostGpu.Tex.SCENE, false),
                     PostGpu.Bind.tex("EntityColorSampler", terrain && entityColors ? PostGpu.Tex.ENTITY_COLOR : PostGpu.Tex.SCENE, false)
                  );
               }

               if (particlesOn) {
                  PostGpu.particles(particles::emit, particles.additive());
               }

               if (blurOn) {
                  motionBlur(blur, camNow);
               }
            } catch (RuntimeException e) {
               fail(e);
            }

            rememberFrame(camNow);
         }
      }
   }

   private static void auraFrom(EntityGlow aura, boolean force) {
      Arrays.fill(AURA, 0.0F);
      AURA[5] = 1.0F;
      AURA[7] = 1.0F;
      if (aura != null && (force || aura.isEnabled())) {
         float[] c1 = aura.rgb();
         float[] c2 = aura.rgb2();
         AURA[0] = c1[0];
         AURA[1] = c1[1];
         AURA[2] = c1[2];
         AURA[3] = aura.intensity.f();
         AURA[4] = aura.style.index();
         AURA[5] = aura.width.f();
         AURA[6] = aura.fill.f();
         AURA[7] = aura.speed.f();
         AURA[8] = c2[0];
         AURA[9] = c2[1];
         AURA[10] = c2[2];
      }
   }

   private static void auraFrom(TargetEsp esp) {
      float[][] c = esp.glowColors();
      float amount = TargetEsp.glowAmount();
      float flash = TargetEsp.glowFlash();
      AURA[0] = c[0][0];
      AURA[1] = c[0][1];
      AURA[2] = c[0][2];
      AURA[3] = (0.95F + 1.0F * flash) * amount * esp.brightness.f();
      AURA[4] = 0.0F;
      AURA[5] = 4.5F * esp.size.f();
      AURA[6] = Math.min(1.0F, (0.2F + 0.45F * flash) * amount);
      AURA[7] = 1.0F;
      AURA[8] = c[1][0];
      AURA[9] = c[1][1];
      AURA[10] = c[1][2];
   }

   private static void glassPass(GlassOutline glass, Vec3d cam, float tickDelta, boolean bodyDepth) {
      try {
         int hits = glass.hits(GLASS_HITS, cam, tickDelta);
         float[] tint = glass.tint();
         float[] wave2 = glass.waveRgb2();
         boolean behind = terrainColorValid;
         terrainColorValid = false;
         PostGpu.uniforms(PostGpu.Block.GLASS, 336, b -> {
            b.putVec4(tint[0], tint[1], tint[2], glass.intensity.f());
            b.putVec4(glass.outline.f(), glass.refraction.f(), glass.bodyTint.f(), glass.shine.f());
            b.putVec4(wave2[0], wave2[1], wave2[2], glass.waveReach.f());
            b.putVec4(glass.waveLife.f(), glass.waveStain.f(), glass.edge.f(), behind ? 1.0F : 0.0F);
            b.putVec4(glass.seeThrough.f(), bodyDepth ? 1.0F : 0.0F, 0.0F, 0.0F);

            for (int i = 0; i < 8; i++) {
               if (i < hits) {
                  b.putVec4(GLASS_HITS[i * 8], GLASS_HITS[i * 8 + 1], GLASS_HITS[i * 8 + 2], GLASS_HITS[i * 8 + 3]);
               } else {
                  b.putVec4(0.0F, 0.0F, 0.0F, -1.0F);
               }
            }

            for (int i = 0; i < 8; i++) {
               if (i < hits) {
                  b.putVec4(GLASS_HITS[i * 8 + 4], GLASS_HITS[i * 8 + 5], GLASS_HITS[i * 8 + 6], GLASS_HITS[i * 8 + 7]);
               } else {
                  b.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
               }
            }
         });
         PostGpu.screen(
            "post_glass",
            PostGpu.Tex.MAIN_DEPTH,
            PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false),
            PostGpu.Bind.tex("EntityDepthSampler", bodyDepth ? PostGpu.Tex.ENTITY_DEPTH : PostGpu.Tex.TERRAIN_DEPTH, false),
            PostGpu.Bind.tex("BehindSampler", behind ? PostGpu.Tex.TERRAIN_COLOR : PostGpu.Tex.SCENE, true),
            PostGpu.Bind.ubo(PostGpu.Block.GLASS)
         );
      } catch (RuntimeException e) {
         glassFailed = true;
         WifiVisualsClient.LOGGER.error("MoveVisuals Glass Outline disabled after an error", e);
      }
   }

   private static void wavePass(HitWave wave, Vec3d cam, float tickDelta, boolean bodyDepth) {
      try {
         int hits = wave.hits(GLASS_HITS, cam, tickDelta);
         if (hits <= 0) {
            return;
         }

         float[] c2 = wave.rgb2();
         PostGpu.uniforms(PostGpu.Block.GLASS, 336, b -> {
            b.putVec4(1.0F, 1.0F, 1.0F, wave.strength.f());
            b.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            b.putVec4(c2[0], c2[1], c2[2], wave.reach.f());
            b.putVec4(wave.life.f(), wave.stain.f(), 1.0F, 0.0F);
            b.putVec4(0.0F, bodyDepth ? 1.0F : 0.0F, 1.0F, 0.0F);

            for (int i = 0; i < 8; i++) {
               if (i < hits) {
                  b.putVec4(GLASS_HITS[i * 8], GLASS_HITS[i * 8 + 1], GLASS_HITS[i * 8 + 2], GLASS_HITS[i * 8 + 3]);
               } else {
                  b.putVec4(0.0F, 0.0F, 0.0F, -1.0F);
               }
            }

            for (int i = 0; i < 8; i++) {
               if (i < hits) {
                  b.putVec4(GLASS_HITS[i * 8 + 4], GLASS_HITS[i * 8 + 5], GLASS_HITS[i * 8 + 6], GLASS_HITS[i * 8 + 7]);
               } else {
                  b.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
               }
            }
         });
         PostGpu.screen(
            "post_glass",
            PostGpu.Tex.MAIN_DEPTH,
            PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false),
            PostGpu.Bind.tex("EntityDepthSampler", bodyDepth ? PostGpu.Tex.ENTITY_DEPTH : PostGpu.Tex.TERRAIN_DEPTH, false),
            PostGpu.Bind.tex("BehindSampler", PostGpu.Tex.SCENE, true),
            PostGpu.Bind.ubo(PostGpu.Block.GLASS)
         );
      } catch (RuntimeException e) {
         glassFailed = true;
         WifiVisualsClient.LOGGER.error("MoveVisuals Hit Wave disabled after an error", e);
      }
   }

   private static void rememberFrame(Vec3d cam) {
      PREV_VIEW_PROJ.set(PROJ).mul(VIEW);
      prevCamX = cam.x;
      prevCamY = cam.y;
      prevCamZ = cam.z;
      prevValid = true;
   }

   private static void motionBlur(MotionBlur blur, Vec3d cam) {
      MinecraftClient mc = MinecraftClient.getInstance();
      double dx = cam.x - prevCamX;
      double dy = cam.y - prevCamY;
      double dz = cam.z - prevCamZ;
      boolean ok = prevValid && dx * dx + dy * dy + dz * dz < 64.0 && !mc.isPaused();
      float dt = Math.max(Frame.delta(), 1.0E-4F);
      float scale = ok ? blur.strength.f() * Math.min(4.0F, 0.016666668F / dt) : 0.0F;
      if (!(scale <= 0.0F)) {
         PostGpu.uniforms(PostGpu.Block.MOTION, 96, b -> {
            b.putMat4f(PREV_VIEW_PROJ);
            b.putVec4((float)dx, (float)dy, (float)dz, scale);
            b.putVec4(blur.samples(), blur.maxLength(), 0.0F, 0.0F);
         });
         PostGpu.screen("post_motion", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.ubo(PostGpu.Block.MOTION));
      }
   }

   private static void collectBoxes(MinecraftClient mc, float tickDelta, boolean needed, EntityGlow aura, GlassOutline glass, HitWave wave, LivingEntity glowTarget) {
      boxCount = 0;
      if (needed && mc.world != null) {
         collectBoxes(
            mc.world.getEntities(), Mc.camPos(), mc.getCameraEntity(), mc.options.getPerspective().isFirstPerson(), tickDelta, aura, glass, wave, glowTarget
         );
      }
   }

   private static void collectBoxes(
      Iterable<Entity> entities,
      Vec3d cam,
      Entity self,
      boolean firstPerson,
      float tickDelta,
      EntityGlow aura,
      GlassOutline glass,
      HitWave wave,
      LivingEntity glowTarget
   ) {
      boxCount = 0;

      for (Entity e : entities) {
         if (e instanceof LivingEntity living && !e.isInvisible() && !e.isRemoved() && (e != self || !firstPerson)) {
            Vec3d p = e.getLerpedPos(tickDelta);
            float hw = e.getWidth() * 0.5F;
            float hh = e.getHeight() * 0.5F;
            double dx = p.x - cam.x;
            double dy = p.y + hh - cam.y;
            double dz = p.z - cam.z;
            double d = dx * dx + dy * dy + dz * dz;
            if (!(d > 6400.0)) {
               int at = boxCount;

               while (at > 0 && BOX_DIST[at - 1] > d) {
                  at--;
               }

               if (at < 16) {
                  int last = Math.min(boxCount, 15);

                  for (int i = last; i > at; i--) {
                     BOX_DIST[i] = BOX_DIST[i - 1];
                     System.arraycopy(BOX, (i - 1) * 9, BOX, i * 9, 9);
                  }

                  BOX_DIST[at] = d;
                  int o = at * 9;
                  BOX[o] = (float)dx;
                  BOX[o + 1] = (float)dy;
                  BOX[o + 2] = (float)dz;
                  BOX[o + 3] = Math.max(hw, 0.05F);
                  BOX[o + 4] = hh;
                  BOX[o + 5] = aura != null && aura.applies(living) ? 1.0F : 0.0F;
                  BOX[o + 6] = living == glowTarget ? 1.0F : 0.0F;
                  BOX[o + 7] = (glass != null && glass.applies(living) ? 1.0F : 0.0F) + (wave != null && wave.applies(living) ? 2.0F : 0.0F);
                  BOX[o + 8] = living instanceof PlayerEntity ? 1.0F : 0.0F;
                  if (boxCount < 16) {
                     boxCount++;
                  }
               }
            }
         }
      }
   }

   public static void afterHand() {
      boolean hasHand = handRendered;
      handRendered = false;
      if (off()) {
         if (hasHand && !handFailed) {
            renderHandShader();
         }
      } else {
         EdgeGlow glow = module(EdgeGlow.class);
         if (depthReady && glow != null && glow.isEnabled()) {
            try {
               if (PostGpu.sizeMatches()) {
                  PostGpu.screen(
                     "post_glow",
                     PostGpu.Tex.DEPTH,
                     PostGpu.Bind.tex("HandDepthSampler", PostGpu.Tex.MAIN_DEPTH, false),
                     PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false)
                  );
               }
            } catch (RuntimeException e) {
               fail(e);
               if (hasHand && !handFailed) {
                  renderHandShader();
               }

               return;
            }
         }

         if (hasHand && !handFailed) {
            renderHandShader();
         }

         ColorGrading grade = module(ColorGrading.class);
         if (grade != null && grade.isEnabled()) {
            grade(grade);
         }
      }
   }

   public static void handRendered() {
      handRendered = true;
   }

   public static void beforeHand() {
      handBackReady = false;
      HandShader hand = module(HandShader.class);
      if (hand != null && !handFailed && hand.active() && hand.needsBackdrop()) {
         try {
            PostGpu.prepare();
            PostGpu.copyColor(PostGpu.Tex.HAND_BACK);
            handBackReady = true;
         } catch (RuntimeException e) {
            handFailed = true;
            WifiVisualsClient.LOGGER.warn("Could not copy the picture behind the hand", e);
         }
      }
   }

   private static void renderHandShader() {
      HandShader hand = module(HandShader.class);
      if (hand != null && hand.active()) {
         try {
            PostGpu.prepare();
            int tint = hand.color.color();
            float width = PostGpu.width();
            float height = PostGpu.height();
            float pixelScale = Math.max(0.75F, height / 720.0F);
            boolean backdrop = handBackReady && hand.needsBackdrop();
            float time = (float)(Frame.time() % 3600.0);
            PostGpu.uniforms(PostGpu.Block.HAND, 64, b -> {
               b.putVec4((tint >> 16 & 0xFF) / 255.0F, (tint >> 8 & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F, hand.intensity.f());
               b.putVec4(1.0F / width, 1.0F / height, pixelScale, width / height);
               b.putVec4(time * hand.speed.f(), hand.style.index(), hand.radius.f() * pixelScale, hand.clarity.f());
               b.putVec4(backdrop ? 1.0F : 0.0F, time, 0.0F, 0.0F);
            });
            PostGpu.screen(
               "post_hand",
               PostGpu.Tex.MAIN_DEPTH,
               PostGpu.Block.HAND,
               PostGpu.Bind.tex("BackSampler", backdrop ? PostGpu.Tex.HAND_BACK : PostGpu.Tex.SCENE, true)
            );
         } catch (RuntimeException e) {
            handFailed = true;
            WifiVisualsClient.LOGGER.warn("Could not draw the first-person hand shader", e);
         } finally {
            handBackReady = false;
         }
      }
   }

   private static void grade(ColorGrading g) {
      try {
         ColorGrading.Look v = g.current();
         PostGpu.prepare();
         float[] tint = ColorGrading.rgb(v.tint());
         float[] dark = ColorGrading.rgb(v.shadowTint());
         float[] light = ColorGrading.rgb(v.highlightTint());
         PostGpu.uniforms(PostGpu.Block.GRADE, 96, b -> {
            b.putVec4(v.saturation(), v.brightness(), v.contrast(), v.vibrance());
            b.putVec4(v.warmth(), v.shadows(), g.strength.f(), v.vignette());
            b.putVec4(tint[0], tint[1], tint[2], v.tintStrength());
            b.putVec4(dark[0], dark[1], dark[2], v.split());
            b.putVec4(light[0], light[1], light[2], v.clarity());
            b.putVec4(v.sharpness(), v.daylightPalette(), 0.0F, 0.0F);
         });
         PostGpu.grade();
      } catch (RuntimeException e) {
         fail(e);
      }
   }

   private static void writeUniforms(
      WetFloor wet, Fog fog, boolean fogOn, EdgeGlow glow, CustomSky sky, boolean terrain, boolean probeOn, int auraFlag, Vec3d cam, boolean stage
   ) {
      MinecraftClient mc = MinecraftClient.getInstance();
      float time = Frame.timeF();
      long tod = mc.world != null ? mc.world.getTimeOfDay() : 6000L;
      double ang = tod % 24000L / 24000.0 * Math.PI * 2.0;
      float x0 = (float)Math.cos(ang);
      float y0 = (float)Math.sin(ang);
      float z0 = 0.15F;
      float sl = (float)Math.sqrt(x0 * x0 + y0 * y0 + z0 * z0);
      float sx = x0 / sl;
      float sy = y0 / sl;
      float sz = z0 / sl;
      float rain = mc.world != null ? mc.world.getRainGradient(1.0F) : 0.0F;
      float sunVis = clamp01(sy * 4.0F + 0.2F) * (1.0F - rain * 0.85F);
      float moonVis = clamp01(-sy * 4.0F) * (1.0F - rain * 0.85F);
      int texW = PostGpu.width();
      int texH = PostGpu.height();
      PostGpu.uniforms(PostGpu.Block.FX, 1216, b -> {
         b.putMat4f(PROJ).putMat4f(INV_PROJ).putMat4f(VIEW).putMat4f(INV_VIEW);
         b.putVec4((float)wrap(cam.x), (float)cam.y, (float)wrap(cam.z), time);
         b.putVec4(texW, texH, 1.0F / texW, 1.0F / texH);
         float[] skyColor = WetFloor.reflectedSky();
         if (wet != null) {
            b.putVec4(wet.wetness(), wet.puddles.f(), wet.gloss.f(), wet.rain());
            b.putVec4(wet.ripples.f(), wet.distance.f() * zoomScale(mc), wet.steps(), 0.0F);
         } else {
            b.putVec4(0.0F, 0.0F, 0.0F, 0.0F).putVec4(0.0F, 0.0F, 0.0F, 0.0F);
         }

         b.putVec4(skyColor[0], skyColor[1], skyColor[2], sunVis);
         b.putVec4(sx, sy, sz, moonVis);
         if (glow != null) {
            float[] c = glow.rgb();
            boolean handOn = !stage && glow.hand.on() && !mc.options.hudHidden;
            b.putVec4(c[0], c[1], c[2], glow.intensity.f());
            b.putVec4(glow.width.f(), glow.darken.f(), glow.handFill.f(), handOn ? 1.0F : 0.0F);
            b.putVec4(glow.opacity.f(), glow.range(), glow.targetId() + (terrain ? 10.0F : 0.0F), glow.world.on() ? 1.0F : 0.0F);
            b.putVec4(glow.styleId(), glow.patternScale.f(), glow.patternSpeed.f(), glow.patternStrength.f());
         } else {
            b.putVec4(0.0F, 0.0F, 0.0F, 0.0F).putVec4(1.0F, 0.0F, 0.0F, 0.0F).putVec4(1.0F, 160.0F, 0.0F, 0.0F).putVec4(0.0F, 0.3F, 0.0F, 0.0F);
         }

         if (fog != null && fogOn) {
            float[] c = fog.rgb();
            b.putVec4(c[0], c[1], c[2], fog.distanceDensity());
            b.putVec4(fog.start.f(), fog.mistBase(), fog.mistHeight.f(), fog.mistDensityPerBlock());
            b.putVec4(fog.wisps.f(), fog.wind.f(), fog.sunGlow.f(), fog.edgeDistance());
            b.putVec4(fog.sky.f(), fog.strength(), softRange(), 0.0F);
         } else {
            b.putVec4(0.0F, 0.0F, 0.0F, 0.0F).putVec4(0.0F, 0.0F, 1.0F, 0.0F).putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            b.putVec4(0.0F, 0.0F, softRange(), 0.0F);
         }

         if (wet != null) {
            b.putVec4(wet.mirror(), wet.reflectPlayers.on() ? 1.0F : 0.0F, terrain ? 1.0F : 0.0F, wet.reflection.f());
         } else {
            b.putVec4(0.0F, 1.0F, 0.0F, 0.5F);
         }

         if (probeOn && sky != null) {
            float[] skyTint = sky.tintRgb();
            b.putVec4(1.0F, sky.preset.index(), sky.light(), 0.0F);
            b.putVec4(skyTint[0], skyTint[1], skyTint[2], SkyState.rain());
         } else {
            b.putVec4(0.0F, 0.0F, 0.0F, 0.0F).putVec4(1.0F, 1.0F, 1.0F, 0.0F);
         }

         b.putVec4(AURA[0], AURA[1], AURA[2], AURA[3]);
         b.putVec4(AURA[4], AURA[5], AURA[6], AURA[7]);
         b.putVec4(AURA[8], AURA[9], AURA[10], 0.0F);
         float[] r = new float[4];

         for (int i = 0; i < 8; i++) {
            if (wet != null && i < WetFloor.maxRipples()) {
               wet.ripple(i, cam, r);
               b.putVec4(r[0], r[1], r[2], r[3]);
            } else {
               b.putVec4(0.0F, 0.0F, 0.0F, -1.0F);
            }
         }

         for (int i = 0; i < 16; i++) {
            if (i < boxCount) {
               b.putVec4(BOX[i * 9], BOX[i * 9 + 1], BOX[i * 9 + 2], BOX[i * 9 + 3]);
            } else {
               b.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            }
         }

         for (int i = 0; i < 16; i++) {
            if (i < boxCount) {
               b.putVec4(BOX[i * 9 + 4], BOX[i * 9 + auraFlag], BOX[i * 9 + 7], BOX[i * 9 + 8]);
            } else {
               b.putVec4(0.0F, 0.0F, 0.0F, 0.0F);
            }
         }
      });
   }

   private static float softRange() {
      return 0.35F;
   }

   private static float zoomScale(MinecraftClient mc) {
      double fov = Math.toRadians(((Integer)mc.options.getFov().getValue()).intValue());
      float base = (float)(1.0 / Math.tan(fov * 0.5));
      return base <= 0.0F ? 1.0F : Math.max(1.0F, Math.min(6.0F, PROJ.m11() / base));
   }

   private static double wrap(double v) {
      return v - Math.floor(v / 4096.0) * 4096.0;
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static double seconds() {
      return System.nanoTime() / 1.0E9;
   }

   private static boolean off() {
      if (failed) {
         return true;
      }

      if (failedUntil < 0.0) {
         return false;
      }

      if (seconds() < failedUntil) {
         return true;
      }

      failedUntil = -1.0;
      return false;
   }

   private static void fail(RuntimeException e) {
      double now = seconds();
      if (now - lastFailure > 30.0) {
         failures = 0;
      }

      lastFailure = now;
      failures++;

      try {
         PostGpu.reset();
      } catch (RuntimeException var4) {
      }

      if (failures >= 5) {
         failed = true;
         WifiVisualsClient.LOGGER.error("MoveVisuals post effects disabled after repeated errors", e);
      } else {
         failedUntil = now + 2.0;
         WifiVisualsClient.LOGGER.warn("MoveVisuals post effects paused after an error, trying again in a moment", e);
      }
   }

   public static void retry() {
      handFailed = false;
      if (failed || !(failedUntil < 0.0) || glassFailed || stageFailed) {
         failed = false;
         failedUntil = -1.0;
         failures = 0;
         glassFailed = false;
         stageFailed = false;

         try {
            PostGpu.reset();
         } catch (RuntimeException var1) {
         }
      }
   }

   public static boolean stageWants(Module m) {
      return !stageFailed && !off() && m != null
         ? m instanceof Fog
            || m instanceof Atmosphere
            || m instanceof WetFloor
            || m instanceof EdgeGlow
            || m instanceof EntityGlow
            || m instanceof GlassOutline
            || m instanceof HitWave
            || m instanceof ColorGrading
            || m instanceof MotionBlur
            || m instanceof AmbientParticles
            || m instanceof TargetEsp
         : false;
   }

   public static void stageTerrain() {
      if (!stageFailed && !off()) {
         try {
            PostGpu.prepare();
            PostGpu.copyDepth(PostGpu.Tex.TERRAIN_DEPTH);
            PostGpu.copyColor(PostGpu.Tex.TERRAIN_COLOR);
         } catch (RuntimeException e) {
            stageFail(e);
         }
      }
   }

   public static void stageBodies() {
      if (!stageFailed && !off()) {
         try {
            PostGpu.copyDepth(PostGpu.Tex.ENTITY_DEPTH);
            PostGpu.copyColor(PostGpu.Tex.ENTITY_COLOR);
         } catch (RuntimeException e) {
            stageFail(e);
         }
      }
   }

   public static void stagePasses(
      Module m, Vec3d cam, Matrix4f view, Matrix4f proj, Iterable<Entity> bodies, Entity self, boolean firstPerson, float tickDelta
   ) {
      if (!stageFailed && !off() && m != null) {
         Matrix4f v0 = new Matrix4f(VIEW);
         Matrix4f p0 = new Matrix4f(PROJ);
         Matrix4f iv0 = new Matrix4f(INV_VIEW);
         Matrix4f ip0 = new Matrix4f(INV_PROJ);
         int boxes0 = boxCount;
         float[] box0 = (float[])BOX.clone();
         float[] aura0 = (float[])AURA.clone();
         VIEW.set(view);
         PROJ.set(proj);
         VIEW.invert(INV_VIEW);
         PROJ.invert(INV_PROJ);

         try {
            PostGpu.prepare();
            EntityGlow aura = m instanceof EntityGlow a ? a : null;
            GlassOutline glass = m instanceof GlassOutline g && !glassFailed ? g : null;
            HitWave wave = m instanceof HitWave w && !glassFailed ? w : null;
            WetFloor wet = m instanceof WetFloor w ? w : null;
            Fog fog = m instanceof Fog f ? f : null;
            Atmosphere atmo;
            Atmosphere var47 = atmo = m instanceof Atmosphere a ? a : null;
            EdgeGlow glow = m instanceof EdgeGlow g ? g : null;
            ColorGrading grade = m instanceof ColorGrading g ? g : null;
            MotionBlur blur = m instanceof MotionBlur b ? b : null;
            AmbientParticles particles = m instanceof AmbientParticles a ? a : null;
            TargetEsp esp = m instanceof TargetEsp t && t.mode.is("glow") ? t : null;
            LivingEntity glowTarget = esp != null ? TargetEsp.glowTarget() : null;
            collectBoxes(bodies, cam, self, firstPerson, tickDelta, aura, glass, wave, glowTarget);
            auraFrom(aura, true);
            if (wet != null) {
               wet.update(tickDelta);
            }

            if (fog != null) {
               fog.update();
            }

            writeUniforms(wet, fog, fog != null, glow, null, true, false, 5, cam, true);
            if (glow != null || particles != null) {
               PostGpu.copyDepth(PostGpu.Tex.DEPTH);
            }

            if (wet != null) {
               PostGpu.screen(
                  "post_wet",
                  PostGpu.Tex.MAIN_DEPTH,
                  PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false),
                  PostGpu.Bind.wrapX("ProbeSampler", PostGpu.Tex.PROBE)
               );
            }

            if (aura != null && boxCount > 0) {
               PostGpu.screen("post_aura", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false));
            }

            if (glowTarget != null && boxCount > 0) {
               auraFrom(esp);
               writeUniforms(wet, fog, fog != null, glow, null, true, false, 6, cam, true);
               PostGpu.screen("post_aura", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false));
            }

            if (glass != null && boxCount > 0) {
               terrainColorValid = true;
               glassPass(glass, cam, tickDelta, true);
            }

            if (wave != null && boxCount > 0) {
               wavePass(wave, cam, tickDelta, true);
            }

            if (fog != null) {
               PostGpu.screen("post_fog", PostGpu.Tex.MAIN_DEPTH);
            }

            if (atmo != null) {
               atmo.update();
               PostGpu.uniforms(PostGpu.Block.ATMO, 160, b -> atmo.write(b, VIEW, PROJ));
               PostGpu.screen(
                  "post_atmo",
                  PostGpu.Tex.MAIN_DEPTH,
                  PostGpu.Bind.ubo(PostGpu.Block.ATMO),
                  PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false),
                  PostGpu.Bind.tex("EntityDepthSampler", PostGpu.Tex.ENTITY_DEPTH, false),
                  PostGpu.Bind.tex("TerrainColorSampler", PostGpu.Tex.TERRAIN_COLOR, false),
                  PostGpu.Bind.tex("EntityColorSampler", PostGpu.Tex.ENTITY_COLOR, false)
               );
            }

            if (particles != null && particles.hasParticles()) {
               PostGpu.particles(particles::emit, particles.additive());
            }

            if (blur != null) {
               stageBlur(blur, cam);
            }

            if (glow != null) {
               PostGpu.screen(
                  "post_glow",
                  PostGpu.Tex.DEPTH,
                  PostGpu.Bind.tex("HandDepthSampler", PostGpu.Tex.MAIN_DEPTH, false),
                  PostGpu.Bind.tex("TerrainDepthSampler", PostGpu.Tex.TERRAIN_DEPTH, false)
               );
            }

            if (grade != null) {
               grade(grade);
            }

            STAGE_PREV.set(PROJ).mul(VIEW);
            stagePrevX = cam.x;
            stagePrevY = cam.y;
            stagePrevZ = cam.z;
            stagePrevTime = Frame.time();
         } catch (RuntimeException e) {
            stageFail(e);
         } finally {
            VIEW.set(v0);
            PROJ.set(p0);
            INV_VIEW.set(iv0);
            INV_PROJ.set(ip0);
            boxCount = boxes0;
            System.arraycopy(box0, 0, BOX, 0, BOX.length);
            System.arraycopy(aura0, 0, AURA, 0, AURA.length);
         }
      }
   }

   private static void stageBlur(MotionBlur blur, Vec3d cam) {
      double dx = cam.x - stagePrevX;
      double dy = cam.y - stagePrevY;
      double dz = cam.z - stagePrevZ;
      boolean ok = Frame.time() - stagePrevTime < 0.25 && dx * dx + dy * dy + dz * dz < 64.0 && !Scene.paused();
      float dt = Math.max(Frame.delta(), 1.0E-4F);
      float scale = ok ? blur.strength.f() * Math.min(4.0F, 0.016666668F / dt) : 0.0F;
      if (!(scale <= 0.0F)) {
         PostGpu.uniforms(PostGpu.Block.MOTION, 96, b -> {
            b.putMat4f(STAGE_PREV);
            b.putVec4((float)dx, (float)dy, (float)dz, scale);
            b.putVec4(blur.samples(), blur.maxLength(), 0.0F, 0.0F);
         });
         PostGpu.screen("post_motion", PostGpu.Tex.MAIN_DEPTH, PostGpu.Bind.ubo(PostGpu.Block.MOTION));
      }
   }

   private static void stageFail(RuntimeException e) {
      if (!stageFailed) {
         WifiVisualsClient.LOGGER.warn("MoveVisuals: the screen effects of the menu previews are off after an error", e);
      }

      stageFailed = true;
   }
}
