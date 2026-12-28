package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.HiddenBlocks;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockRenderType;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class BlockShockwave extends Module {
   public final ModeSetting trigger = this.add(new ModeSetting("trigger", "jump", "jump", "land", "both"));
   public final ModeSetting waveStyle = this.add(new ModeSetting("wave_style", "enhanced", "enhanced", "classic"));
   public final ModeSetting pattern = this.add(new ModeSetting("pattern", "ring", "ring", "ripple", "spiral", "burst", "crater", "forward"))
      .visibleIf(() -> !this.classic());
   public final NumberSetting radius = this.add(new NumberSetting("radius", 4.5, 2.0, 9.0, 0.5));
   public final NumberSetting height = this.add(new NumberSetting("height", 0.45, 0.1, 0.9, 0.05));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 9.0, 3.0, 20.0, 0.5));
   public final BoolSetting others = this.add(new BoolSetting("others", false));
   public final BoolSetting tilt = this.add(new BoolSetting("tilt", true).section("wifi.section.style")).visibleIf(() -> !this.classic());
   public final BoolSetting debris = this.add(new BoolSetting("debris", true)).visibleIf(() -> !this.classic());
   public final BoolSetting underglow = this.add(new BoolSetting("underglow", true)).visibleIf(() -> !this.classic());
   public final ModeSetting sides = this.add(new ModeSetting("sides", "glow", "none", "glow", "solid", "rainbow", "block_color"));
   public final NumberSetting sideOpacity = this.add(new NumberSetting("side_opacity", 0.65, 0.1, 1.0, 0.05)).visibleIf(() -> !this.sides.is("none"));
   public final BoolSetting shake = this.add(new BoolSetting("shake", false));
   public final BoolSetting outline = this.add(new BoolSetting("outline", true));
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting width = this.add(new NumberSetting("width", 1.0, 0.4, 3.0, 0.1)).visibleIf(() -> this.outline.on());
   public final BoolSetting glowLines = this.add(new BoolSetting("glow", true)).visibleIf(() -> this.outline.on());
   public final BoolSetting ring = this.add(new BoolSetting("ring", true));
   private static final float POP_TIME = 0.36F;
   private static final int MAX_WAVES = 6;
   private static final int RING = 0;
   private static final int RIPPLE = 1;
   private static final int SPIRAL = 2;
   private static final int BURST = 3;
   private static final int CRATER = 4;
   private static final int FORWARD = 5;
   private static final int CLASSIC = 6;
   private static final float SETTLE = 0.6F;
   private final Scene.Local<List<BlockShockwave.Wave>> waveLists = Scene.local(ArrayList::new);
   private final Scene.Local<Map<Integer, float[]>> trackedMaps = Scene.local(HashMap::new);
   private final Random random = new Random();
   private ClientWorld lastWorld;
   private final Mutable mut = new Mutable();
   private final Mutable above = new Mutable();
   private static final Map<RenderLayer, WorldDraw.Batch> BLOCK_BATCHES = new HashMap();
   private static WorldDraw.Batch lines;
   private static WorldDraw.Batch glows;
   private static WorldDraw.Batch fillsAdd;
   private static WorldDraw.Batch fillsAlpha;

   public BlockShockwave() {
      super("block_shockwave", Category.WORLD, "wave");
   }

   @Override
   public String suffix() {
      return this.classic() ? this.waveStyle.modeName("classic") : this.pattern.modeName(this.pattern.get());
   }

   @Override
   public void onDisable() {
      for (BlockShockwave.Wave w : this.waveLists.get()) {
         w.release();
      }

      this.waveLists.get().clear();
      this.trackedMaps.get().clear();
   }

   public boolean classic() {
      return this.waveStyle.is("classic");
   }

   private int patternId() {
      if (this.classic()) {
         return 6;
      }

      return switch ((String)this.pattern.get()) {
         case "ripple" -> 1;
         case "spiral" -> 2;
         case "burst" -> 3;
         case "crater" -> 4;
         case "forward" -> 5;
         default -> 0;
      };
   }

   @Override
   public Play preview() {
      return Plays.jumps(this);
   }

   @Override
   public void onTick() {
      if (mc.world != this.lastWorld && !Scene.preview()) {
         this.lastWorld = mc.world;
         this.waveLists.get().clear();
         HiddenBlocks.clear();
      }

      PlayerEntity me = Stage.self();
      if (mc.world != null && me != null) {
         Map<Integer, float[]> tracked = this.trackedMaps.get();
         if (tracked.size() > 128) {
            tracked.clear();
         }

         if (this.others.on()) {
            for (Entity e : Stage.entities()) {
               if (e instanceof PlayerEntity p && me.squaredDistanceTo(e) < 2304.0) {
                  this.track(p, p == me);
               }
            }
         } else {
            this.track(me, true);
            PlayerEntity dummy = LivePreview.dummy();
            if (dummy != null) {
               this.track(dummy, false);
            }
         }
      }
   }

   private void track(PlayerEntity p, boolean self) {
      float[] s = (float[])this.trackedMaps.get().computeIfAbsent(p.getId(), k -> new float[]{1.0F, 0.0F, (float)p.getY()});
      boolean ground = p.isOnGround();
      boolean wasGround = s[0] > 0.5F;
      if (!ground) {
         s[1]++;
         s[2] = Math.max(s[2], (float)p.getY());
      }

      double vy = p.getY() - Mc.lastY(p);
      if (wasGround && !ground && vy > 0.05 && !this.trigger.is("land") && !p.isSpectator()) {
         this.start(p, 1.0F, false, self);
      }

      if (!wasGround && ground && s[1] > 6.0F && !this.trigger.is("jump") && !p.isSpectator()) {
         float fall = s[2] - (float)p.getY();
         this.start(p, 0.6F + Math.min(0.55F, Math.max(0.0F, fall) * 0.12F), true, self);
      }

      if (ground) {
         s[1] = 0.0F;
         s[2] = (float)p.getY();
      }

      s[0] = ground ? 1.0F : 0.0F;
   }

   private void start(PlayerEntity p, float strength, boolean landing, boolean self) {
      ClientWorld world = mc.world;
      if (world != null) {
         int pat = this.patternId();
         double cx = p.getX();
         double cz = p.getZ();
         int groundY = MathHelper.floor(p.getY() - 0.5);
         float r = this.radius.f() * (pat == 5 ? 1.8F : 1.0F);
         float sp = this.speed.f();
         int ir = MathHelper.ceil(r);
         int fx = MathHelper.floor(cx);
         int fz = MathHelper.floor(cz);
         float yaw = (float)Math.toRadians(p.getYaw());
         float lookX = -MathHelper.sin(yaw);
         float lookZ = MathHelper.cos(yaw);
         List<BlockShockwave.Raised> blocks = new ArrayList();
         float latest = 0.0F;

         for (int dx = -ir; dx <= ir; dx++) {
            for (int dz = -ir; dz <= ir; dz++) {
               int bx = fx + dx;
               int bz = fz + dz;
               double ddx = bx + 0.5 - cx;
               double ddz = bz + 0.5 - cz;
               float d = (float)Math.sqrt(ddx * ddx + ddz * ddz);
               if (!(d > r) && (!landing || !(d < 0.9F))) {
                  float dirX = d > 0.001F ? (float)(ddx / d) : lookX;
                  float dirZ = d > 0.001F ? (float)(ddz / d) : lookZ;
                  float falloff = 1.0F - smoothstep(r * 0.35F, r, d);
                  float delay;
                  float amp;
                  switch (pat) {
                     case 1:
                        delay = d / sp;
                        amp = 1.0F - smoothstep(r * 0.55F, r, d);
                        break;
                     case 2:
                        double a = Math.atan2(dirZ * lookX - dirX * lookZ, dirX * lookX + dirZ * lookZ);
                        float turn = (float)((a + Math.PI) / (Math.PI * 2));
                        delay = turn * 0.55F + d / sp * 0.5F;
                        amp = falloff;
                        break;
                     case 3:
                        delay = this.random.nextFloat() * 0.2F + d / sp * 0.35F;
                        amp = falloff * (0.7F + this.random.nextFloat() * 0.7F);
                        break;
                     case 4:
                        delay = d / sp * 0.25F + this.random.nextFloat() * 0.05F;
                        float rim = smoothstep(r * 0.15F, r * 0.75F, d) * (1.0F - smoothstep(r * 0.85F, r, d));
                        amp = 0.25F + 1.15F * rim;
                        break;
                     case 5:
                        float ahead = (float)(ddx * lookX + ddz * lookZ);
                        float side = (float)Math.abs(ddx * -lookZ + ddz * lookX);
                        if (ahead < 0.3F || side > ahead * 0.45F + 1.3F) {
                           continue;
                        }

                        delay = ahead / sp;
                        amp = 1.0F - smoothstep(r * 0.55F, r, ahead);
                        dirX = lookX;
                        dirZ = lookZ;
                        break;
                     default:
                        delay = d / sp;
                        amp = falloff;
                  }

                  delay += this.random.nextFloat() * 0.04F;
                  amp *= pat == 3 ? 1.0F : 0.82F + this.random.nextFloat() * 0.18F;
                  if (!(amp < 0.03F)) {
                     BlockShockwave.Raised b = this.topBlock(world, bx, groundY, bz, delay, amp, dirX, dirZ, pat == 3);
                     if (b != null) {
                        blocks.add(b);
                        latest = Math.max(latest, delay);
                     }
                  }
               }
            }
         }

         if (!blocks.isEmpty()) {
            float life = pat == 1 ? 1.296F : 0.57600003F;
            float duration = latest + life + 0.15F;
            List<BlockShockwave.Wave> waves = this.waveLists.get();
            if (waves.size() >= 6) {
               ((BlockShockwave.Wave)waves.remove(0)).release();
            }

            long[] hidden = new long[0];
            if (!Scene.preview()) {
               hidden = new long[blocks.size()];

               for (int i = 0; i < hidden.length; i++) {
                  BlockShockwave.Raised b = (BlockShockwave.Raised)blocks.get(i);
                  hidden[i] = BlockPos.asLong(b.x, b.y, b.z);
               }

               HiddenBlocks.hide(hidden);
            }

            waves.add(new BlockShockwave.Wave(blocks, Frame.time(), strength, duration, pat, hidden));
            if (this.shake.on() && self) {
               CameraFx.shake(0.18F * strength * (pat != 3 && pat != 4 ? 1.0F : 1.5F));
            }

            if (this.ring.on() && pat != 5) {
               int c0 = this.color.color(0.0F);
               int c1 = this.color.color(0.5F);
               float ringLife = (pat == 2 ? 0.55F : 0.0F) + r / sp + 0.2F;
               Fx.spawn()
                  .at(cx, groundY + 1.03, cz)
                  .mode(Fx.Mode.FLAT)
                  .sprite(Sprite.RING_THIN)
                  .size(0.3F, r * 1.05F)
                  .life(ringLife)
                  .color(c0, c1)
                  .fade(0.0F, 0.7F)
                  .drag(1.0F);
               Fx.spawn()
                  .at(cx, groundY + 1.025, cz)
                  .mode(Fx.Mode.FLAT)
                  .sprite(Sprite.GLOW)
                  .size(0.4F, r * 0.8F)
                  .life(r / sp * 0.8F + 0.1F)
                  .color(Colors.withAlpha(c1, 0.3F))
                  .fade(0.0F, 1.0F)
                  .drag(1.0F);
               if (pat == 1) {
                  for (int k = 1; k <= 2; k++) {
                     Fx.spawn()
                        .at(cx, groundY + 1.03 + k * 0.002, cz)
                        .mode(Fx.Mode.FLAT)
                        .sprite(Sprite.RING_THIN)
                        .size(0.2F, r * (1.05F - k * 0.18F))
                        .life(r / sp + 0.2F + k * 0.36F * 1.1F)
                        .color(Colors.withAlpha(c0, 0.8F - k * 0.2F), c1)
                        .fade(0.1F * k, 0.7F)
                        .drag(1.0F);
                  }
               }

               if (pat == 4 || pat == 3) {
                  for (int k = 0; k < 10; k++) {
                     double a = k / 10.0 * Math.PI * 2.0;
                     Fx.spawn()
                        .at(cx + Math.cos(a) * 0.6, groundY + 1.15, cz + Math.sin(a) * 0.6)
                        .vel(Math.cos(a) * 2.2, 0.35, Math.sin(a) * 2.2)
                        .drag(0.9F)
                        .sprite(Sprite.SMOKE)
                        .size(0.35F, 1.1F)
                        .life(0.9F + this.random.nextFloat() * 0.4F)
                        .color(Colors.withAlpha(-2567996, 0.22F))
                        .additive(false)
                        .fade(0.05F, 0.7F)
                        .spin(this.random.nextFloat() * 6.0F, 0.5F);
                  }
               }
            }
         }
      }
   }

   private BlockShockwave.Raised topBlock(ClientWorld world, int x, int groundY, int z, float delay, float amp, float dirX, float dirZ, boolean spins) {
      float spinX = 0.0F;
      float spinZ = 0.0F;
      float spin = 0.0F;
      if (spins) {
         double a = this.random.nextDouble() * Math.PI * 2.0;
         float k = 1.0F / (float)Math.sqrt(1.0625);
         spinX = (float)Math.cos(a) * k;
         spinZ = (float)Math.sin(a) * k;
         spin = (0.35F + this.random.nextFloat() * 0.5F) * (this.random.nextBoolean() ? 1.0F : -1.0F);
      }

      if (Scene.preview()) {
         int floorTop = (int)Math.floor(Scene.current().floorY) - 1;
         if (floorTop <= groundY + 2 && floorTop >= groundY - 3) {
            BlockState grass = Blocks.field_10219.getDefaultState();
            List<BakedQuad> quads = Mc.blockQuads(grass, 42L, false);
            return quads.isEmpty()
               ? null
               : new BlockShockwave.Raised(
                  x,
                  floorTop,
                  z,
                  delay,
                  amp,
                  Mc.entityBlockLayer(grass),
                  quads,
                  0.4745098F,
                  0.7529412F,
                  0.3529412F,
                  15728880,
                  dirX,
                  dirZ,
                  spinX,
                  spinZ,
                  spin,
                  -9528507
               );
         } else {
            return null;
         }
      } else {
         for (int y = groundY + 2; y >= groundY - 3; y--) {
            this.mut.set(x, y, z);
            BlockState state = world.getBlockState(this.mut);
            if (!state.getCollisionShape(world, this.mut).isEmpty()) {
               if (!eligible(world, state, this.mut)) {
                  return null;
               }

               this.above.set(x, y + 1, z);
               BlockState up = world.getBlockState(this.above);
               if (up.getCollisionShape(world, this.above).isEmpty() && up.getFluidState().isEmpty()) {
                  BlockPos pos = this.mut.toImmutable();
                  List<BakedQuad> quads = Mc.blockQuads(state, state.getRenderingSeed(pos), true);
                  if (quads.isEmpty()) {
                     return null;
                  }

                  int tint = mc.getBlockColors().getColor(state, world, pos, 0);
                  float tr = 1.0F;
                  float tg = 1.0F;
                  float tb = 1.0F;
                  if (tint != -1) {
                     tr = (tint >> 16 & 0xFF) / 255.0F;
                     tg = (tint >> 8 & 0xFF) / 255.0F;
                     tb = (tint & 0xFF) / 255.0F;
                  }

                  int light = WorldRenderer.getLightmapCoordinates(world, pos.up());

                  int bits;
                  try {
                     bits = state.getMapColor(world, pos).color | 0xFF000000;
                  } catch (RuntimeException e) {
                     bits = -7697782;
                  }

                  if ((bits & 16777215) == 0) {
                     bits = -7697782;
                  }

                  BlockShockwave.Raised r = new BlockShockwave.Raised(
                     x, y, z, delay, amp, Mc.entityBlockLayer(state), quads, tr, tg, tb, light, dirX, dirZ, spinX, spinZ, spin, bits
                  );

                  try {
                     VoxelShape shape = state.getOutlineShape(world, pos);
                     if (!shape.isEmpty()) {
                        Box box = shape.getBoundingBox();
                        r.minX = (float)Math.max(0.0, box.minX);
                        r.minY = (float)Math.max(0.0, box.minY);
                        r.minZ = (float)Math.max(0.0, box.minZ);
                        r.maxX = (float)Math.min(1.0, box.maxX);
                        r.maxY = (float)Math.min(1.0, box.maxY);
                        r.maxZ = (float)Math.min(1.0, box.maxZ);
                        if (r.maxY - r.minY < 0.05F) {
                           r.maxY = Math.min(1.0F, r.minY + 0.0625F);
                        }
                     }
                  } catch (RuntimeException var27) {
                  }

                  return r;
               }

               return null;
            }
         }

         return null;
      }
   }

   private static boolean eligible(ClientWorld world, BlockState state, BlockPos pos) {
      return state.getRenderType() == BlockRenderType.field_11458 && state.getFluidState().isEmpty();
   }

   private static float lift(float x) {
      if (x <= 0.0F || x >= 1.5F) {
         return 0.0F;
      } else if (x < 0.32F) {
         float k = 1.0F - x / 0.32F;
         return 1.0F - k * k * k;
      } else if (x < 1.0F) {
         float k = (x - 0.32F) / 0.68F;
         return 1.0F - k * k * (3.0F - 2.0F * k);
      } else {
         return 0.16F * (float)Math.sin(Math.PI * (x - 1.0F) / 0.5);
      }
   }

   private static float ripple(float x) {
      if (!(x <= 0.0F) && !(x >= 3.3F)) {
         int k = (int)Math.floor(x / 1.1F);
         float f = (x - k * 1.1F) / 1.0F;
         return f >= 1.0F ? 0.0F : (float)Math.sin(Math.PI * f) * (float)Math.pow(0.58, k);
      } else {
         return 0.0F;
      }
   }

   private static float height(int pattern, float x) {
      return pattern == 1 ? ripple(x) : lift(x);
   }

   private static float smoothstep(float a, float b, float x) {
      float t = Math.max(0.0F, Math.min(1.0F, (x - a) / (b - a)));
      return t * t * (3.0F - 2.0F * t);
   }

   private static WorldDraw.Batch batch(RenderLayer layer) {
      return (WorldDraw.Batch)BLOCK_BATCHES.computeIfAbsent(layer, l -> new WorldDraw.Batch(l, 65536));
   }

   @Override
   public void renderWorld(float tickDelta) {
      List<BlockShockwave.Wave> waves = this.waveLists.get();
      if (!waves.isEmpty()) {
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         double now = Frame.time();
         boolean paused = Scene.paused();
         MatrixStack matrices = new MatrixStack();
         VertexConsumer lineVc = null;
         VertexConsumer glowVc = null;
         if (this.outline.on()) {
            if (lines == null) {
               lines = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 32768);
            }

            lineVc = lines.begin();
         }

         boolean fancy = !this.classic();
         if (this.underglow.on() && fancy) {
            if (glows == null) {
               glows = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 16384);
            }

            glowVc = glows.begin();
         }

         VertexConsumer fillVc = null;
         boolean fillAdd = !this.sides.is("solid") && !this.sides.is("block_color");
         if (!this.sides.is("none")) {
            if (fillAdd) {
               if (fillsAdd == null) {
                  fillsAdd = new WorldDraw.Batch(WorldPipelines.COLOR_ADD_LAYER, 16384);
               }

               fillVc = fillsAdd.begin();
            } else {
               if (fillsAlpha == null) {
                  fillsAlpha = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 16384);
               }

               fillVc = fillsAlpha.begin();
            }
         }

         float fillOp = this.sideOpacity.f();
         int top = this.color.color(0.0F);
         int bottom = this.color.color(0.5F);
         float lw = 0.0085F * this.width.f();
         float maxLift = this.height.f();
         Quaternionf q = new Quaternionf();
         Vector3f[] corners = new Vector3f[8];

         for (int i = 0; i < 8; i++) {
            corners[i] = new Vector3f();
         }

         Iterator<BlockShockwave.Wave> it = waves.iterator();

         while (it.hasNext()) {
            BlockShockwave.Wave w = (BlockShockwave.Wave)it.next();
            float t = (float)(now - w.start);
            if (t > w.duration) {
               w.release();
               if (t > w.duration + 0.6F || w.hidden.length == 0) {
                  it.remove();
                  continue;
               }
            }

            boolean keep = w.hidden.length > 0;

            for (BlockShockwave.Raised b : w.blocks) {
               float local = (t - b.delay) / 0.36F;
               float peak = maxLift * w.strength * b.amp;
               float h = height(w.pattern, local) * peak;
               if (local > 0.0F && !b.popped) {
                  b.popped = true;
                  if (this.debris.on() && fancy && !paused) {
                     this.bits(b, peak, w.pattern);
                  }
               }

               if (!(h < 0.012F) || keep) {
                  if (t > w.duration) {
                     h = 0.0F;
                  }

                  boolean resting = h < 0.012F;
                  float x = (float)(b.x - cam.x);
                  float y = (float)(b.y - cam.y);
                  float z = (float)(b.z - cam.z);
                  float angle = 0.0F;
                  q.identity();
                  if (this.tilt.on() && fancy && !resting) {
                     float slope = (height(w.pattern, local + 0.05F) - height(w.pattern, local - 0.05F)) / 0.1F;
                     angle = Math.max(-0.4F, Math.min(0.4F, slope * 0.13F * b.amp * w.strength * (maxLift / 0.45F)));
                     if (Math.abs(angle) > 1.0E-4F) {
                        q.rotationAxis(angle, -b.dirZ, 0.0F, b.dirX);
                     }

                     if (b.spin != 0.0F) {
                        float s = b.spin * (float)Math.sin(Math.PI * Math.max(0.0F, Math.min(1.0F, local)));
                        q.premul(new Quaternionf().rotationAxis(s, b.spinX, 0.25F / (float)Math.sqrt(1.0625), b.spinZ));
                     }
                  }

                  matrices.push();
                  matrices.translate(x + 0.5F, y + h + 0.5F, z + 0.5F);
                  matrices.multiply(q);
                  matrices.scale(1.008F, 1.008F, 1.008F);
                  matrices.translate(-0.5F, -0.5F, -0.5F);
                  Entry entry = matrices.peek();
                  VertexConsumer vc = batch(b.layer).begin();

                  for (BakedQuad quad : b.quads) {
                     if (Mc.tinted(quad)) {
                        vc.quad(entry, quad, b.r, b.g, b.b, 1.0F, b.light, OverlayTexture.DEFAULT_UV);
                     } else {
                        vc.quad(entry, quad, 1.0F, 1.0F, 1.0F, 1.0F, b.light, OverlayTexture.DEFAULT_UV);
                     }
                  }

                  matrices.pop();
                  if (!resting) {
                     float a = Math.min(1.0F, h / Math.max(0.02F, peak * 0.4F));
                     if (glowVc != null) {
                        int gc = Colors.fade(this.color.color(0.3F), Math.min(1.0F, a) * 0.55F);
                        WorldDraw.flat(
                           glowVc,
                           x + 0.5F,
                           y + 1.004F,
                           z + 0.5F,
                           0.85F + h * 0.6F,
                           0.0F,
                           Sprite.GLOW.u0(),
                           Sprite.GLOW.v0(),
                           Sprite.GLOW.u1(),
                           Sprite.GLOW.v1(),
                           gc
                        );
                     }

                     if (fillVc != null) {
                        int c1;
                        int c0;
                        switch ((String)this.sides.get()) {
                           case "solid":
                              c0 = Colors.fade(Colors.brightness(top, 0.8F), a * fillOp);
                              c1 = Colors.fade(top, a * fillOp * 0.85F);
                              break;
                           case "rainbow":
                              double hv = (b.x + b.z) * 0.07 + now * 0.35;
                              float hue = (float)(hv - Math.floor(hv));
                              c0 = Colors.hsv(hue, 0.85F, 1.0F, (int)(255.0F * Math.min(1.0F, a * fillOp)));
                              c1 = Colors.hsv((hue + 0.12F) % 1.0F, 0.85F, 1.0F, (int)(255.0F * Math.min(1.0F, a * fillOp * 0.15F)));
                              break;
                           case "block_color":
                              c0 = Colors.fade(Colors.brightness(b.bits, 0.7F), a * fillOp);
                              c1 = Colors.fade(Colors.mixWhite(b.bits, 0.25F), a * fillOp * 0.8F);
                              break;
                           default:
                              c0 = Colors.fade(bottom, a * fillOp);
                              c1 = Colors.fade(top, a * fillOp * 0.12F);
                        }

                        fillSides(fillVc, q, b, x, y, z, h, c0, c1, corners);
                     }

                     if (lineVc != null) {
                        outlineBlock(lineVc, q, b, x, y, z, h, lw, Colors.fade(top, a), Colors.fade(bottom, a * 0.35F), this.glowLines.on(), corners);
                     }
                  }
               }
            }
         }

         for (WorldDraw.Batch batch : BLOCK_BATCHES.values()) {
            batch.draw();
         }

         if (fillVc != null) {
            (fillAdd ? fillsAdd : fillsAlpha).draw();
         }

         if (glows != null && glowVc != null) {
            glows.draw();
         }

         if (lines != null && lineVc != null) {
            lines.draw();
         }
      }
   }

   private void bits(BlockShockwave.Raised b, float peak, int pattern) {
      int n = pattern != 3 && pattern != 4 ? 2 : 4;
      float up = 1.6F + peak * 3.5F;

      for (int k = 0; k < n; k++) {
         float ox = this.random.nextFloat();
         float oz = this.random.nextFloat();
         int c = Colors.brightness(b.bits, 0.75F + this.random.nextFloat() * 0.45F);
         Fx.spawn()
            .at(b.x + ox, b.y + 1.05, b.z + oz)
            .vel(
               b.dirX * (0.6F + this.random.nextFloat()) + (this.random.nextFloat() - 0.5F) * 0.8F,
               up * (0.6F + this.random.nextFloat() * 0.6F),
               b.dirZ * (0.6F + this.random.nextFloat()) + (this.random.nextFloat() - 0.5F) * 0.8F
            )
            .gravity(16.0F)
            .drag(0.98F)
            .sprite(Sprite.SQUARE)
            .size(0.05F + this.random.nextFloat() * 0.05F)
            .spin(this.random.nextFloat() * 6.0F, (this.random.nextFloat() - 0.5F) * 14.0F)
            .life(0.55F + this.random.nextFloat() * 0.35F)
            .color(c)
            .additive(false)
            .fade(0.0F, 0.25F);
      }

      if (pattern == 3 && this.random.nextFloat() < 0.35F) {
         Fx.spawn()
            .at(b.x + 0.5, b.y + 1.1, b.z + 0.5)
            .vel(b.dirX * 0.4, 0.3, b.dirZ * 0.4)
            .sprite(Sprite.SMOKE)
            .size(0.3F, 0.9F)
            .life(0.8F)
            .color(Colors.withAlpha(Colors.lerp(b.bits, -1, 0.5F), 0.2F))
            .additive(false)
            .fade(0.05F, 0.7F)
            .spin(this.random.nextFloat() * 6.0F, 0.6F)
            .drag(0.9F);
      }
   }

   private static void band(Quaternionf q, BlockShockwave.Raised b, float x, float y, float z, float h, float e, Vector3f[] p) {
      float x0 = b.minX - e;
      float x1 = b.maxX + e;
      float z0 = b.minZ - e;
      float z1 = b.maxZ + e;
      float hi = b.maxY + e;
      float lo = Math.max(b.minY, b.maxY - h);
      float[][] local = new float[][]{{x0, hi, z0}, {x1, hi, z0}, {x1, hi, z1}, {x0, hi, z1}, {x0, lo, z0}, {x1, lo, z0}, {x1, lo, z1}, {x0, lo, z1}};

      for (int i = 0; i < 8; i++) {
         p[i].set(local[i][0] - 0.5F, local[i][1] - 0.5F, local[i][2] - 0.5F);
         q.transform(p[i]);
         p[i].add(x + 0.5F, y + h + 0.5F, z + 0.5F);
      }
   }

   private static void fillSides(VertexConsumer vc, Quaternionf q, BlockShockwave.Raised b, float x, float y, float z, float h, int cBottom, int cTop, Vector3f[] p) {
      band(q, b, x, y, z, h, 0.003F, p);

      for (int i = 0; i < 4; i++) {
         Vector3f t0 = p[i];
         Vector3f t1 = p[(i + 1) % 4];
         Vector3f b0 = p[i + 4];
         Vector3f b1 = p[(i + 1) % 4 + 4];
         vc.vertex(b0.x, b0.y, b0.z).color(cBottom);
         vc.vertex(t0.x, t0.y, t0.z).color(cTop);
         vc.vertex(t1.x, t1.y, t1.z).color(cTop);
         vc.vertex(b1.x, b1.y, b1.z).color(cBottom);
      }
   }

   private static void outlineBlock(
      VertexConsumer vc, Quaternionf q, BlockShockwave.Raised b, float x, float y, float z, float h, float w, int cTop, int cBottom, boolean glow, Vector3f[] p
   ) {
      band(q, b, x, y, z, h, 0.004F, p);

      for (int i = 0; i < 4; i++) {
         Vector3f a = p[i];
         Vector3f n = p[(i + 1) % 4];
         Vector3f g = p[i + 4];
         segment(vc, a.x, a.y, a.z, n.x, n.y, n.z, w, cTop, cTop, glow);
         segment(vc, g.x, g.y, g.z, a.x, a.y, a.z, w, cBottom, cTop, glow);
      }
   }

   private static void segment(VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float w, int ca, int cb, boolean glow) {
      if (glow) {
         WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w * 4.5F, w * 4.5F, Colors.fade(ca, 0.28F), Colors.fade(cb, 0.28F), 0.0F, 1.0F);
      }

      WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w, w, ca, cb, 0.0F, 1.0F);
   }

   @Environment(EnvType.CLIENT)
   private static final class Raised {
      final int x;
      final int y;
      final int z;
      final float delay;
      final float amp;
      final RenderLayer layer;
      final List<BakedQuad> quads;
      final float r;
      final float g;
      final float b;
      final int light;
      final float dirX;
      final float dirZ;
      final float spinX;
      final float spinZ;
      final float spin;
      final int bits;
      float minX = 0.0F;
      float minY = 0.0F;
      float minZ = 0.0F;
      float maxX = 1.0F;
      float maxY = 1.0F;
      float maxZ = 1.0F;
      boolean popped;

      Raised(
         int x,
         int y,
         int z,
         float delay,
         float amp,
         RenderLayer layer,
         List<BakedQuad> quads,
         float r,
         float g,
         float b,
         int light,
         float dirX,
         float dirZ,
         float spinX,
         float spinZ,
         float spin,
         int bits
      ) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.delay = delay;
         this.amp = amp;
         this.layer = layer;
         this.quads = quads;
         this.r = r;
         this.g = g;
         this.b = b;
         this.light = light;
         this.dirX = dirX;
         this.dirZ = dirZ;
         this.spinX = spinX;
         this.spinZ = spinZ;
         this.spin = spin;
         this.bits = bits;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Wave {
      final List<BlockShockwave.Raised> blocks;
      final double start;
      final float strength;
      final float duration;
      final int pattern;
      final long[] hidden;
      boolean released;

      Wave(List<BlockShockwave.Raised> blocks, double start, float strength, float duration, int pattern, long[] hidden) {
         this.blocks = blocks;
         this.start = start;
         this.strength = strength;
         this.duration = duration;
         this.pattern = pattern;
         this.hidden = hidden;
      }

      void release() {
         if (!this.released) {
            this.released = true;
            HiddenBlocks.show(this.hidden);
         }
      }
   }
}
