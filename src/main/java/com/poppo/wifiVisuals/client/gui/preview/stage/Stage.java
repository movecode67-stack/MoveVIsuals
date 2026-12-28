package com.poppo.wifiVisuals.client.gui.preview.stage;

import com.mojang.authlib.GameProfile;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class Stage {
   public static final double X = 0.5;
   public static final double Y = 3200.0;
   public static final double Z = 0.5;
   private static final float TICK = 0.05F;
   private static final MinecraftClient MC = MinecraftClient.getInstance();
   private static Stage instance;
   private static Stage active;
   private final Scene scene = Scene.create(3200.0);
   private ClientWorld world;
   private Module module;
   private Play play;
   private final List<Stage.Actor> actors = new ArrayList();
   private Stage.Actor hero;
   private Stage.Actor foe;
   private int nextId = -5926400;
   private int ticks;
   private float acc;
   private float partial;
   private double lastDrawn = -100.0;
   private double lastUpdate = -100.0;
   private double startTime;
   private String signature = "";
   private int restartIn = -1;
   private boolean failed;
   private final Vector3f focus = new Vector3f(0.0F, 1.0F, 0.0F);
   private final Vector3f wantFocus = new Vector3f(0.0F, 1.0F, 0.0F);
   private float distance = 3.9F;
   private float wantDistance = 3.9F;
   private Vec3d camPos = new Vec3d(0.5, 3201.5, 4.5);
   private final Quaternionf camRot = new Quaternionf();
   private float fov = 50.0F;
   private boolean eyes;
   private boolean skyOnly;
   private static boolean stopped;
   private static boolean muted = true;
   private boolean post;
   private boolean worldItems;
   private float fovScale = 1.0F;
   private int lastHit = -1000;
   private final List<int[]> blockPos = new ArrayList();
   private final List<BlockState> blockStates = new ArrayList();
   private final Map<BlockState, List<BakedQuad>> blockQuads = new HashMap();
   private ClientWorld floorWorld;
   private static final Map<RenderLayer, WorldDraw.Batch> floorBatches = new HashMap();
   private RenderLayer floorLayer;
   private List<BakedQuad> floorQuads = Collections.emptyList();
   private static WorldDraw.Batch sky;
   private static WorldDraw.Batch shadows;
   private ModeSetting optionSetting;
   private String optionValue;
   private boolean silent;
   private boolean playerPreview;
   private boolean opponent;
   private boolean paused;
   private boolean sound;
   private boolean replay;
   private float orbit;
   private float zoom = 1.0F;
   private static final GameProfile PREVIEW_OPPONENT = new GameProfile(UUID.fromString("5627dd98-e6be-3c21-b8a8-e92344183641"), "Steve");
   private boolean showroom;
   private boolean dressedByModules;
   private Map<String, String> outfit = Map.of();
   private float height = 0.98F;
   private float tilt = 7.0F;

   private Stage() {
   }

   public static Stage showroom() {
      Stage stage = new Stage();
      stage.showroom = true;
      stage.silent = true;
      return stage;
   }

   public static Stage current() {
      return active;
   }

   public boolean clear() {
      return this.showroom;
   }

   public void dress(Map<String, String> outfit, boolean modules, float turn, float distance, float height, float tilt) {
      this.outfit = outfit;
      this.dressedByModules = modules;
      this.orbit = turn;
      this.distance = this.wantDistance = distance;
      this.height = height;
      this.tilt = tilt;
   }

   public boolean dressedByModules() {
      return this.showroom && this.dressedByModules;
   }

   public Map<String, String> outfit(PlayerEntity p) {
      return this.showroom && this.hero != null && p == this.hero.entity ? this.outfit : null;
   }

   public static Stage get() {
      if (instance == null) {
         instance = new Stage();
      }

      return instance;
   }

   public static void releaseCard() {
      if (instance != null) {
         instance.release();
      }
   }

   public static Stage playerPreview() {
      Stage stage = new Stage();
      stage.playerPreview = true;
      return stage;
   }

   public void opponent(boolean opponent) {
      this.opponent = opponent;
      this.replay();
   }

   public void paused(boolean paused) {
      this.paused = paused;
   }

   public void sound(boolean sound) {
      this.sound = sound;
   }

   public void replay() {
      this.replay = true;
   }

   public void orbit(float degrees) {
      this.orbit = (this.orbit + degrees) % 360.0F;
   }

   public void zoom(float amount) {
      this.zoom = MathHelper.clamp(this.zoom * amount, 0.65F, 1.7F);
   }

   public static Stage option(ModeSetting setting, String value) {
      Stage s = new Stage();
      s.optionSetting = setting;
      s.optionValue = value;
      s.silent = true;
      return s;
   }

   public boolean gallery() {
      return this.optionSetting != null;
   }

   public boolean showsOption(ModeSetting setting) {
      return this.optionSetting == setting;
   }

   private void withOption(Runnable r) {
      if (this.optionSetting == null) {
         r.run();
      } else {
         String old = this.optionSetting.swapRaw(this.optionValue);

         try {
            r.run();
         } finally {
            this.optionSetting.swapRaw(old);
         }
      }
   }

   public static boolean available() {
      return MC.world != null && MC.player != null && (instance == null || !instance.failed);
   }

   public static boolean previewing() {
      return active != null;
   }

   public static boolean inPlayerPreview() {
      return active != null && active.playerPreview;
   }

   public void release() {
      this.scene.clear();
      this.actors.clear();
      this.hero = this.foe = null;
      this.world = null;
      this.module = null;
      this.play = null;
   }

   public static Module previewed() {
      return active != null ? active.module : null;
   }

   public static PlayerEntity self() {
      return (PlayerEntity)(active != null && active.hero != null ? active.hero.entity : MC.player);
   }

   public static LivingEntity target() {
      return active != null && active.foe != null && active.foe.visible ? active.foe.entity : null;
   }

   public static float attackProgress() {
      if (active != null && active.hero != null) {
         return 1.0F - active.attackCooldown();
      } else {
         return MC.player != null ? MC.player.getAttackCooldownProgress(0.5F) : 1.0F;
      }
   }

   public static boolean isSelf(Entity e) {
      return e != null && e == self();
   }

   public static Iterable<Entity> entities() {
      if (active != null) {
         List<Entity> list = new ArrayList(active.actors.size());

         for (Stage.Actor a : active.actors) {
            if (a.visible) {
               list.add(a.entity);
            }
         }

         return list;
      } else {
         return (Iterable<Entity>)(MC.world != null ? MC.world.getEntities() : Collections.emptyList());
      }
   }

   public static boolean stopped() {
      return stopped;
   }

   public static void stopped(boolean on) {
      stopped = on;
   }

   public static boolean muted() {
      return active != null && active.playerPreview ? !active.sound : muted || active != null && active.silent;
   }

   public static void muted(boolean on) {
      muted = on;
   }

   public static boolean firstPerson() {
      return active != null ? active.eyes : MC.options.getPerspective().isFirstPerson();
   }

   public Stage.Actor hero() {
      return this.hero;
   }

   public Stage.Actor foe() {
      return this.foe;
   }

   public Module module() {
      return this.module;
   }

   public ClientWorld world() {
      return this.world;
   }

   private Stage.Actor actor(GameProfile profile) {
      OtherClientPlayerEntity e = Mc.figure(this.world, profile);
      e.setId(this.nextId--);
      Stage.Actor a = new Stage.Actor(e);
      this.actors.add(a);
      return a;
   }

   private void cast() {
      this.actors.clear();
      GameProfile me = MC.player.getGameProfile();
      GameProfile dummy = this.playerPreview ? PREVIEW_OPPONENT : new GameProfile(UUID.randomUUID(), "Steve");
      boolean swap = this.playerPreview && this.play.targetsOpponent() != this.opponent;
      this.hero = this.actor(swap ? dummy : me);
      if (!this.showroom) {
         this.hero.entity.equipStack(EquipmentSlot.field_6173, new ItemStack(Items.field_8802));
      }

      this.foe = this.actor(swap ? me : dummy);
   }

   public void hit(Module m) {
      this.hero.entity.swingHand(Hand.field_5808);
      this.lastHit = this.ticks;
      LivingEntity target = this.foe.entity;
      if (m != null) {
         try {
            m.onAttack(target);
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("A module failed on a preview hit", e);
         }
      }

      target.onDamaged(this.world.getDamageSources().playerAttack(this.hero.entity));
      float hp = target.getHealth() - 3.5F;
      target.setHealth(hp < 4.0F ? target.getMaxHealth() : hp);
      this.foe.push = 0.32F;
      this.foe.pushDir = this.foe.x >= this.hero.x ? 1 : -1;
   }

   public void kill(Module m, Consumer<LivingEntity> effect) {
      this.hero.entity.swingHand(Hand.field_5808);
      this.lastHit = this.ticks;
      LivingEntity target = this.foe.entity;
      if (m != null) {
         try {
            m.onAttack(target);
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("A module failed on a preview hit", e);
         }
      }

      target.onDamaged(this.world.getDamageSources().playerAttack(this.hero.entity));
      target.setHealth(0.0F);
      this.foe.push = 0.25F;
      this.foe.pushDir = this.foe.x >= this.hero.x ? 1 : -1;
      if (effect != null) {
         effect.accept(target);
      }
   }

   public void focus(double x, double y, double z, float distance) {
      this.wantFocus.set((float)x, (float)y, (float)z);
      this.wantDistance = distance;
   }

   public boolean quiet() {
      return Shapes.count() == 0 && Fx.count() < 12 && Debris.count() < 30;
   }

   public void restart() {
      if (this.restartIn < 0) {
         this.restartIn = 7;
      }
   }

   public int ticks() {
      return this.ticks;
   }

   public float attackCooldown() {
      float per = Math.max(0.001F, this.hero.entity.getAttackCooldownProgressPerTick());
      return 1.0F - MathHelper.clamp((this.ticks - this.lastHit + this.partial) / per, 0.0F, 1.0F);
   }

   public void eyes(boolean on) {
      this.eyes = on;
   }

   public boolean eyes() {
      return this.eyes;
   }

   public void skyOnly(boolean on) {
      this.skyOnly = on;
   }

   public void usesWorldItems() {
      this.worldItems = true;
   }

   public boolean worldItems() {
      return this.worldItems;
   }

   public void fovScale(float k) {
      this.fovScale = k;
   }

   public void block(int x, int y, int z, BlockState state) {
      this.blockPos.add(new int[]{x, y, z});
      this.blockStates.add(state);
   }

   public BlockPos blockPos(int x, int y, int z) {
      return new BlockPos((int)Math.floor(0.5) + x, (int)Math.floor(3200.0) + y, (int)Math.floor(0.5) + z);
   }

   public void inside(Runnable r) {
      Stage before = active;
      active = this;

      try {
         this.withOption(() -> this.scene.run(r));
      } finally {
         active = before;
      }
   }

   public boolean update(Module m) {
      if (this.optionSetting == null) {
         return this.updateNow(m);
      }

      boolean[] ok = new boolean[1];
      this.withOption(() -> ok[0] = this.updateNow(m));
      return ok[0];
   }

   private boolean updateNow(Module m) {
      if (!this.failed && MC.world != null && MC.player != null && m != null) {
         double now = Frame.time();
         if (now == this.lastUpdate && m != this.module) {
            return false;
         }

         this.lastUpdate = now;

         try {
            if (this.world != MC.world) {
               this.world = MC.world;
               this.module = null;
            }

            if (this.replay || m != this.module || now - this.lastDrawn > 0.75 || this.hero == null) {
               Play p = m.preview();
               if (p == null) {
                  return false;
               }

               this.module = m;
               this.play = p;
               this.replay = false;
               this.begin();
            }

            this.lastDrawn = now;
            if (!this.showroom && !this.signature().equals(this.signature)) {
               Play p = m.preview();
               if (p != null) {
                  this.play = p;
               }

               this.begin();
            }

            boolean stop = this.playerPreview ? this.paused : stopped;
            this.scene.freeze(stop);
            this.scene.advance(Math.min(Frame.delta(), 0.25F));
            if (!stop) {
               this.acc = this.acc + Math.min(Frame.delta(), 0.25F);
            }

            int n = 0;

            while (this.acc >= 0.05F && n < 5) {
               this.acc -= 0.05F;
               n++;
               this.inside(this::tick);
            }

            if (this.acc > 0.05F) {
               this.acc = 0.05F;
            }

            this.partial = MathHelper.clamp(this.acc / 0.05F, 0.0F, 1.0F);
            this.inside(() -> {
               try {
                  this.play.update(this, this.partial);
               } catch (RuntimeException e) {
                  WifiVisualsClient.LOGGER.debug("A module failed in its preview", ex);
               }
            });
            this.camera(stop);
            return true;
         } catch (RuntimeException | LinkageError e) {
            this.fail(e);
            return false;
         }
      } else {
         return false;
      }
   }

   private void begin() {
      this.scene.clear();
      this.cast();
      this.ticks = 0;
      this.acc = 0.0F;
      this.restartIn = -1;
      this.eyes = false;
      this.skyOnly = false;
      this.worldItems = false;
      this.fovScale = 1.0F;
      this.lastHit = -1000;
      this.blockPos.clear();
      this.blockStates.clear();
      this.startTime = Frame.time();
      this.signature = this.signature();
      this.focus.set(0.0F, 1.0F, 0.0F);
      this.wantFocus.set(0.0F, 1.0F, 0.0F);
      this.distance = this.wantDistance = 3.9F;
      this.inside(() -> {
         this.play.start(this);

         for (Stage.Actor a : this.actors) {
            a.place();
         }

         for (Stage.Actor a : this.actors) {
            a.tick();
         }
      });
      this.focus.set(this.wantFocus);
      this.distance = this.wantDistance;
   }

   private void tick() {
      this.ticks++;
      if (this.restartIn > 0 && --this.restartIn == 0) {
         this.begin();
      } else {
         try {
            this.play.tick(this, this.ticks);
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("A module failed in its preview", e);
         }

         for (Stage.Actor a : this.actors) {
            a.tick();
            if (a.visible && a.entity.isDead() && a.entity.deathTime >= 20) {
               a.visible = false;
            }
         }

         try {
            this.play.after(this, this.ticks);
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.debug("A module failed in its preview", e);
         }
      }
   }

   private String signature() {
      StringBuilder sb = new StringBuilder();
      if (this.module != null) {
         for (Setting<?> s : this.module.settings()) {
            sb.append(s.get()).append('|');
         }
      }

      return sb.toString();
   }

   public void fail(Throwable e) {
      if (!this.failed) {
         WifiVisualsClient.LOGGER.warn("The preview stage stopped working", e);
      }

      this.failed = true;
   }

   public boolean failed() {
      return this.failed;
   }

   private void camera(boolean stop) {
      float dt = stop ? 0.0F : Math.min(Frame.delta(), 0.1F);
      float k = 1.0F - (float)Math.exp(-dt * 2.6F);
      this.focus.lerp(this.wantFocus, k);
      this.distance = this.distance + (this.wantDistance - this.distance) * k;
      if (this.eyes && this.hero != null) {
         PlayerEntity e = this.hero.entity;
         this.camPos = e.getCameraPosVec(this.partial);
         float yawD = e.getYaw(this.partial);
         float pitchD = e.getPitch(this.partial);
         this.camRot.rotationYXZ((float) Math.PI - (float)Math.toRadians(yawD), -((float)Math.toRadians(pitchD)), 0.0F);
      } else if (this.showroom) {
         double ang = Math.toRadians(this.orbit);
         double up = Math.toRadians(this.tilt);
         this.camPos = new Vec3d(
            0.5 + Math.sin(ang) * this.distance * Math.cos(up),
            3200.0 + this.height + this.distance * Math.sin(up),
            0.5 + Math.cos(ang) * this.distance * Math.cos(up)
         );
         this.camRot.rotationYXZ((float)ang, (float)(-up), 0.0F);
      } else {
         double t = this.scene.clockTime();
         double ang = Math.toRadians(-16.0 + this.orbit + 10.0 * Math.sin(t * 0.33));
         float range = this.distance * this.zoom;
         double targetY = this.focus.y - (this.playerPreview && !this.play.targetsOpponent() ? 0.27 : 0.0);
         double cx = this.focus.x + Math.sin(ang) * range;
         double cz = this.focus.z + Math.cos(ang) * range;
         double cy = targetY + 0.35 + range * 0.1;
         this.camPos = new Vec3d(0.5 + cx, 3200.0 + cy, 0.5 + cz);
         double dx = this.focus.x - cx;
         double dy = targetY - cy;
         double dz = this.focus.z - cz;
         double horiz = Math.sqrt(dx * dx + dz * dz);
         float yaw = (float)Math.atan2(-dx, dz);
         float pitch = (float)(-Math.atan2(dy, horiz));
         this.camRot.rotationYXZ((float) Math.PI - yaw, -pitch, 0.0F);
      }

      float[] shake = this.scene.kick.shakeDegrees();
      if (shake != null) {
         this.camRot.rotateZ((float)Math.toRadians(shake[0] * 0.8F));
         this.camRot.rotateX((float)Math.toRadians(shake[1] * 0.8F));
      }

      this.fov = (this.showroom ? 24.0F : (this.eyes ? 70.0F : 50.0F)) * this.fovScale * this.scene.kick.fovMultiplier();
      this.scene.camera(this.camPos, this.camRot);
   }

   public Vec3d cameraPos() {
      return this.camPos;
   }

   public Quaternionf cameraRotation() {
      return this.camRot;
   }

   public float fov() {
      return this.fov;
   }

   public float fov(float aspect) {
      double most = Math.toDegrees(2.0 * Math.atan(Math.tan(Math.toRadians(56.0)) / Math.max(0.3F, aspect)));
      return (float)Math.min(this.fov, most * this.fovScale * this.scene.kick.fovMultiplier());
   }

   public Matrix4f view() {
      return this.scene.view();
   }

   public float partial() {
      return this.partial;
   }

   public float fade() {
      float in = (float)((Frame.time() - this.startTime) / 0.3);
      float k = in < 1.0F ? 1.0F - Math.max(0.0F, in) : 0.0F;
      if (this.restartIn > 0) {
         k = Math.max(k, 1.0F - (this.restartIn - this.partial) / 7.0F);
      }

      return MathHelper.clamp(k, 0.0F, 1.0F);
   }

   public void drawBackdrop() {
      if (!this.showroom) {
         this.inside(
            () -> {
               WorldDraw.beginFrame();
               if (sky == null) {
                  sky = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 4096);
                  shadows = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 4096);
               }

               this.drawSky();
               if (this.play != null) {
                  try {
                     this.play.sky(this);
                  } catch (RuntimeException e) {
                     WifiVisualsClient.LOGGER.debug("A module failed drawing the sky of its preview", e);
                  }
               }

               if (this.skyOnly) {
                  if (this.post) {
                     PostFx.stageTerrain();
                  }
               } else {
                  this.drawFloor();
                  VertexConsumer vc = shadows.begin();
                  Vec3d cam = WorldDraw.camera();

                  for (Stage.Actor a : this.actors) {
                     if (a.visible && !KillEffects.hides(a.entity)) {
                        Vec3d p = a.entity.getLerpedPos(this.partial);
                        float lift = (float)Math.max(0.0, p.y - 3200.0);
                        float size = 0.55F + lift * 0.15F;
                        int alpha = (int)(110.0F * Math.max(0.2F, 1.0F - lift * 0.6F));
                        WorldDraw.flat(
                           vc,
                           (float)(p.x - cam.x),
                           (float)(3200.012 - cam.y),
                           (float)(p.z - cam.z),
                           size,
                           0.0F,
                           Sprite.GLOW.u0(),
                           Sprite.GLOW.v0(),
                           Sprite.GLOW.u1(),
                           Sprite.GLOW.v1(),
                           alpha << 24
                        );
                     }
                  }

                  shadows.draw();
                  if (this.post) {
                     PostFx.stageTerrain();
                  }
               }
            }
         );
      }
   }

   private void drawSky() {
      VertexConsumer vc = sky.begin();
      Vector3f f = WorldDraw.forward();
      Vector3f r = WorldDraw.right();
      Vector3f u = WorldDraw.up();
      float d = 150.0F;
      float hw = d * 3.0F;
      float hh = d * 2.0F;
      float cx = f.x * d;
      float cy = f.y * d;
      float cz = f.z * d;
      int top = -15527149;
      int bottom = -12237499;
      vc.vertex(cx - r.x * hw - u.x * hh, cy - r.y * hw - u.y * hh, cz - r.z * hw - u.z * hh).color(bottom);
      vc.vertex(cx + r.x * hw - u.x * hh, cy + r.y * hw - u.y * hh, cz + r.z * hw - u.z * hh).color(bottom);
      vc.vertex(cx + r.x * hw + u.x * hh, cy + r.y * hw + u.y * hh, cz + r.z * hw + u.z * hh).color(top);
      vc.vertex(cx - r.x * hw + u.x * hh, cy - r.y * hw + u.y * hh, cz - r.z * hw + u.z * hh).color(top);
      sky.draw();
   }

   private void drawFloor() {
      if (this.floorWorld != this.world || this.floorLayer == null) {
         BlockState grass = Blocks.field_10219.getDefaultState();
         this.floorQuads = Mc.blockQuads(grass, 42L, false);
         this.floorLayer = Mc.entityBlockLayer(grass);
         this.floorWorld = this.world;
         this.blockQuads.clear();
      }

      VertexConsumer vc = ((WorldDraw.Batch)floorBatches.computeIfAbsent(this.floorLayer, l -> new WorldDraw.Batch(l, 65536))).begin();
      Vec3d cam = WorldDraw.camera();
      float tr = 0.4745098F;
      float tg = 0.7529412F;
      float tb = 0.3529412F;
      MatrixStack m = new MatrixStack();
      int light = 15728880;

      for (int bx = -12; bx < 12; bx++) {
         for (int bz = -11; bz < 6; bz++) {
            m.push();
            m.translate((float)(Math.floor(0.5) + bx - cam.x), (float)(3199.0 - cam.y), (float)(Math.floor(0.5) + bz - cam.z));
            Entry e = m.peek();
            float far = Math.max(Math.max(0.0F, -3.0F - bz) / 8.0F, Math.max(0.0F, Math.abs(bx + 0.5F) - 5.0F) / 7.0F);
            float shade = 1.0F - 0.55F * Math.min(1.0F, far);

            for (BakedQuad q : this.floorQuads) {
               if (Mc.tinted(q)) {
                  vc.quad(e, q, tr * shade, tg * shade, tb * shade, 1.0F, light, OverlayTexture.DEFAULT_UV);
               } else {
                  vc.quad(e, q, shade, shade, shade, 1.0F, light, OverlayTexture.DEFAULT_UV);
               }
            }

            m.pop();
         }
      }

      for (int i = 0; i < this.blockPos.size(); i++) {
         BlockState state = (BlockState)this.blockStates.get(i);
         int[] bp = (int[])this.blockPos.get(i);
         List<BakedQuad> quads = (List<BakedQuad>)this.blockQuads.computeIfAbsent(state, st -> Mc.blockQuads(st, 42L, true));
         VertexConsumer bc = ((WorldDraw.Batch)floorBatches.computeIfAbsent(Mc.entityBlockLayer(state), l -> new WorldDraw.Batch(l, 16384))).begin();
         m.push();
         m.translate(
            (float)(Math.floor(0.5) + bp[0] - cam.x), (float)(3200.0 + bp[1] - cam.y), (float)(Math.floor(0.5) + bp[2] - cam.z)
         );
         Entry e = m.peek();

         for (BakedQuad q : quads) {
            if (Mc.tinted(q)) {
               bc.quad(e, q, tr, tg, tb, 1.0F, light, OverlayTexture.DEFAULT_UV);
            } else {
               bc.quad(e, q, 1.0F, 1.0F, 1.0F, 1.0F, light, OverlayTexture.DEFAULT_UV);
            }
         }

         m.pop();
      }

      for (WorldDraw.Batch b : floorBatches.values()) {
         if (b.active()) {
            b.draw();
         }
      }
   }

   public void drawActors(Stage.Painter painter, Runnable flush) {
      this.inside(
         () -> {
            if (this.play != null) {
               this.play.aroundActors(this, true);
            }

            try {
               Vec3d cam = this.camPos;

               for (Stage.Actor a : this.actors) {
                  if (!this.skyOnly && a.visible && !KillEffects.hides(a.entity) && (!this.eyes || a != this.hero)) {
                     Vec3d p = a.entity.getLerpedPos(this.partial);
                     painter.draw(
                        a.entity,
                        p.x - cam.x,
                        p.y - cam.y,
                        p.z - cam.z,
                        a.entity.getYaw(this.partial),
                        this.partial
                     );
                  }
               }

               flush.run();
               if (this.post) {
                  PostFx.stageBodies();
               }
            } finally {
               if (this.play != null) {
                  this.play.aroundActors(this, false);
               }
            }
         }
      );
   }

   public Play.InHand inHand() {
      return this.eyes && this.play != null && this.hero != null ? this.play.inHand(this, this.partial) : null;
   }

   public boolean wantsPost() {
      return this.module != null && PostFx.stageWants(this.module);
   }

   public void postBegin() {
      this.post = true;
   }

   public void drawPost(Matrix4f proj) {
      if (this.post) {
         this.post = false;
         this.inside(() -> PostFx.stagePasses(this.module, this.camPos, this.view(), proj, entities(), this.hero.entity, this.eyes, this.partial));
      }
   }

   public void drawOverlay(DrawContext ctx, float x, float y, float w, float h) {
      if (this.play != null) {
         this.withOption(() -> {
            try {
               this.play.overlay(this, ctx, x, y, w, h);
            } catch (RuntimeException e) {
               WifiVisualsClient.LOGGER.debug("A module failed drawing over its preview", e);
            }
         });
      }
   }

   public void drawEffects() {
      this.inside(() -> {
         if (this.play != null) {
            try {
               this.play.frame(this, this.partial);
            } catch (RuntimeException e) {
               WifiVisualsClient.LOGGER.debug("A module failed drawing its preview", e);
            }
         }

         Shapes.render();
         Debris.render();
         Fx.render(this.partial);
      });
   }

   @Environment(EnvType.CLIENT)
   public static final class Actor {
      public final OtherClientPlayerEntity entity;
      public double x;
      public double y;
      public double z;
      public float yaw;
      public float pitch;
      public boolean visible = true;
      float push;
      int pushDir = 1;
      private double stride;

      Actor(OtherClientPlayerEntity entity) {
         this.entity = entity;
      }

      public Stage.Actor at(double x, double y, double z) {
         this.x = x;
         this.y = y;
         this.z = z;
         return this;
      }

      public Stage.Actor face(float yaw) {
         this.yaw = yaw;
         return this;
      }

      void place() {
         this.entity.refreshPositionAndAngles(0.5 + this.x, 3200.0 + this.y, 0.5 + this.z, this.yaw, this.pitch);
         this.entity.setBodyYaw(this.yaw);
         this.entity.setHeadYaw(this.yaw);
         this.entity.resetPosition();
      }

      public void stride(double blocks) {
         this.stride = blocks;
      }

      void tick() {
         this.entity.resetPosition();
         this.entity.age++;
         this.push *= 0.62F;
         this.entity.setPosition(0.5 + this.x + this.push * this.pushDir, 3200.0 + this.y, 0.5 + this.z);
         this.entity.setYaw(this.yaw);
         this.entity.setPitch(this.pitch);
         this.entity.setHeadYaw(this.yaw);
         this.entity.setOnGround(this.y <= 0.001);
         if (this.stride != 0.0) {
            this.entity.setPosition(0.5 + this.x, 3200.0 + this.y, 0.5 + this.z - this.stride);
            this.entity.resetPosition();
            this.entity.setPosition(0.5 + this.x, 3200.0 + this.y, 0.5 + this.z);
         }

         this.entity.tick();
         if (this.stride != 0.0) {
            this.entity.resetPosition();
         }

         this.entity.setBodyYaw(this.yaw);
         this.entity.setHeadYaw(this.yaw);
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Painter {
      void draw(LivingEntity var1, double var2, double var4, double var6, float var8, float var9);
   }
}
