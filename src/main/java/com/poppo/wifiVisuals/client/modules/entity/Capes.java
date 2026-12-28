package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.CapeGalleryScreen;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticDraw;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.Util;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;

@Environment(EnvType.CLIENT)
public class Capes extends Module {
   private static final Identifier PREVIEW_CAPE = Identifier.of("move-visuals", "textures/gui/preview_cape.png");
   public final CapeLibrary library = new CapeLibrary();
   public final ModeSetting texture = this.add((new ModeSetting("cape_texture", "wifi_cape_vanilla", "wifi_cape_vanilla", "wifi_cape_local") {
      @Override
      protected String sanitize(String id) {
         return CapeLibrary.validId(id) ? id : "wifi_cape_vanilla";
      }
   }).visibleIf(() -> false));
   public final ModeSetting segments;
   public final NumberSetting motion;
   public final NumberSetting wind;
   public final BoolSetting hideElytra;
   public final BoolSetting others;
   private static final float WIDTH = 0.625F;
   private static final float LENGTH = 1.0F;
   private static final float THICK = 0.0625F;
   private static final double PLAYER_MODEL_SCALE = 0.9375;
   private static final double MODEL_FLOOR = 1.501;
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   private static final double SUB = 0.008333334F;
   private static final int ITER = 6;
   private final Scene.Local<Map<Integer, Capes.Cloth>> clothMaps;
   private static Set<Integer> clothCapes = new HashSet();
   private static Set<Integer> drawingNow = new HashSet();
   private static final Map<Identifier, WorldDraw.Batch> BATCHES = new HashMap();
   private static final Map<Identifier, WorldDraw.Batch> FADE_BATCHES = new HashMap();
   private final Map<Identifier, VertexConsumer> open;
   private final Map<Identifier, VertexConsumer> fading;
   private String websiteCape;
   private long websiteCapeUntil;
   private int websiteCapeCatalog;
   private Module owner;
   private static final double MAX_LIFT = Math.toRadians(52.0);
   private static final double COS_LIFT = Math.cos(MAX_LIFT);
   private static final double SIN_LIFT = Math.sin(MAX_LIFT);

   public Capes() {
      super("capes", Category.ENTITY, "user");
      this.add(new ActionSetting("preview_capes", () -> CapeGalleryScreen.open(this, this)));
      this.segments = this.add(new ModeSetting("segments", "seg_8", "seg_4", "seg_8", "seg_16"));
      this.motion = this.add(new NumberSetting("motion", 0.5, 0.1, 1.5, 0.05));
      this.wind = this.add(new NumberSetting("wind", 0.1, 0.0, 1.0, 0.05));
      this.hideElytra = this.add(new BoolSetting("hide_with_elytra", true));
      this.others = this.add(new BoolSetting("others", true));
      this.clothMaps = Scene.local(HashMap::new);
      this.open = new HashMap();
      this.fading = new HashMap();
      this.owner = this;
      MoveCapes.init(this);
   }

   public void owner(Module module) {
      this.owner = module == null ? this : module;
   }

   public boolean equipWebsiteCape(String id) {
      if (id != null && (id.startsWith("community_") || id.startsWith("minecraft_")) && CapeLibrary.validId(id)) {
         this.websiteCape = id;
         this.websiteCapeUntil = Util.getMeasuringTimeMs() + 60000L;
         this.websiteCapeCatalog = this.library.catalogVersion();
         this.library.refresh();
         return true;
      } else {
         return false;
      }
   }

   public void tickWebsiteCape() {
      String id = this.websiteCape;
      if (id != null) {
         boolean catalogPending = this.library.catalogVersion() == this.websiteCapeCatalog;
         if (Util.getMeasuringTimeMs() <= this.websiteCapeUntil && !this.library.failed(id) && (catalogPending || this.library.has(id))) {
            if (!catalogPending && this.library.texture(id) != null) {
               this.websiteCape = null;
               this.equip(id);
            }
         } else {
            this.websiteCape = null;
         }
      }
   }

   public void equip(String id) {
      this.equip(id, this.owner);
   }

   public void equip(String id, Module module) {
      if (CapeLibrary.validId(id) && (id.equals("wifi_cape_vanilla") || this.library.texture(id) != null)) {
         this.texture.set(id);
         (module == null ? this : module).setEnabled(true, false);
         Wifi.saveNow();
      }
   }

   public void dropTexture(List<Path> files) {
      CapeGalleryScreen.open(this, this).importFiles(files);
   }

   public void importLocalCape(Path path) throws IOException {
      this.equip(this.library.importFile(path).id());
   }

   @Override
   public void onDisable() {
      this.clothMaps.get().clear();
      clothCapes.clear();
   }

   @Override
   public Play preview() {
      return new Play() {
         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().at(0.0, 0.0, 0.0).face(180.0F);
            s.focus(0.0, 0.97, 0.0, 2.8F);
         }

         @Override
         public void tick(Stage s, int t) {
         }

         @Override
         public void frame(Stage s, float partial) {
            Capes.this.renderWorld(partial);
         }
      };
   }

   public static boolean replacesVanilla(int entityId) {
      if (weaponOnBack(CosmeticDraw.wearer(entityId))) {
         return true;
      }

      if (clothCapes.isEmpty()) {
         return false;
      }

      Capes c = Wifi.modules() == null ? null : Wifi.modules().get(Capes.class);
      return c != null && c.isEnabled() && clothCapes.contains(entityId);
   }

   private static boolean weaponOnBack(PlayerEntity p) {
      Map<String, String> outfit = p == null ? null : CosmeticDraw.outfit(p);
      return outfit != null && Wardrobe.item((String)outfit.get("bron")) != null;
   }

   private int segmentCount() {
      return switch ((String)this.segments.get()) {
         case "seg_4" -> 4;
         case "seg_16" -> 16;
         default -> 8;
      };
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (me != null && mc.world != null) {
         WorldDraw.beginFrame();
         float dt = Scene.paused() ? 0.0F : Math.min(0.05F, Frame.delta());
         boolean world = !Scene.preview();
         Map<Integer, Capes.Cloth> cloths = this.clothMaps.get();

         for (Capes.Cloth c : cloths.values()) {
            c.seen = false;
         }

         this.open.clear();
         this.fading.clear();
         if (world) {
            drawingNow.clear();
         }

         if (!Stage.firstPerson()) {
            this.drawFor(me, tickDelta, dt, world);
         }

         if (this.others.on() && !Stage.previewing()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
               if (p != me && !(p.squaredDistanceTo(me) > 4096.0)) {
                  this.drawFor(p, tickDelta, dt, world);
               }
            }
         }

         Iterator<Capes.Cloth> it = cloths.values().iterator();

         while (it.hasNext()) {
            if (!((Capes.Cloth)it.next()).seen) {
               it.remove();
            }
         }

         if (world) {
            Set<Integer> t = clothCapes;
            clothCapes = drawingNow;
            drawingNow = t;
         }

         for (Identifier id : this.open.keySet()) {
            ((WorldDraw.Batch)BATCHES.get(id)).draw();
         }

         for (Identifier id : this.fading.keySet()) {
            ((WorldDraw.Batch)FADE_BATCHES.get(id)).draw();
         }
      }
   }

   private void drawFor(PlayerEntity p, float tickDelta, float dt, boolean world) {
      if (!p.isInvisible() && !p.isSpectator() && p.isAlive() && !p.isSleeping() && !Emotes.doing(p)) {
         ItemStack chest = p.getEquippedStack(EquipmentSlot.field_6174);
         if (!this.hideElytra.on() || !chest.isOf(Items.field_8833)) {
            if (!weaponOnBack(p)) {
               boolean self = p == mc.player || Stage.previewing() && p == Stage.self();
               String worn = self ? this.texture.get() : CapeSync.capeOf(p);
               CapeLibrary.Blend blend = worn == null ? null : this.library.blend(worn);
               Identifier tex = blend == null ? null : blend.base();
               if (tex == null) {
                  tex = Mc.capeTexture(p);
               }

               if (tex == null && Stage.previewing() && mc.player != null) {
                  tex = Mc.capeTexture(mc.player);
               }

               if (tex == null && Stage.inPlayerPreview()) {
                  tex = PREVIEW_CAPE;
               }

               if (tex != null) {
                  int rows = this.segmentCount() + 1;
                  Map<Integer, Capes.Cloth> cloths = this.clothMaps.get();
                  Capes.Cloth c = (Capes.Cloth)cloths.get(p.getId());
                  if (c == null || c.rows != rows) {
                     c = this.build(rows, p.getId());
                     cloths.put(p.getId(), c);
                  }

                  Vec3d feet = p.getLerpedPos(tickDelta);
                  float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(p), p.bodyYaw));
                  Vec3d fwd = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
                  Vec3d right = new Vec3d(-Math.cos(yaw), 0.0, -Math.sin(yaw));
                  boolean horizontal = Mc.isGliding(p) || p.getPose() == EntityPose.field_18079;
                  boolean crouching = !horizontal && p.isInSneakingPose();
                  boolean armored = !chest.isEmpty();
                  double scale = p.getScale();
                  Capes.Back back = horizontal
                     ? horizontalBack(feet, fwd, Math.toRadians(90.0F + p.getPitch(tickDelta)))
                     : uprightBack(feet, fwd, scale, crouching, armored);
                  Vec3d anchor = back.anchor();
                  c.seen = true;
                  if (Double.isNaN(c.lastAx) || anchor.squaredDistanceTo(c.lastAx, c.lastAy, c.lastAz) > 36.0) {
                     this.hang(c, anchor, right, back.up());
                  } else if (!horizontal && c.crouching != crouching) {
                     Capes.Back old = uprightBack(feet, fwd, scale, c.crouching, armored);
                     shiftShoulders(c, anchor.subtract(old.anchor()));
                  }

                  c.crouching = crouching;
                  this.simulate(c, dt, anchor, right, back, feet.y);
                  c.lastAx = anchor.x;
                  c.lastAy = anchor.y;
                  c.lastAz = anchor.z;
                  this.normals(c, back.forward());
                  if (world) {
                     drawingNow.add(p.getId());
                  }

                  VertexConsumer vc = (VertexConsumer)this.open
                     .computeIfAbsent(tex, k -> ((WorldDraw.Batch)BATCHES.computeIfAbsent(k, l -> new WorldDraw.Batch(Mc.capeLayer(l), 16384))).begin());
                  int light = !Scene.preview() && mc.world != null
                     ? WorldRenderer.getLightmapCoordinates(mc.world, BlockPos.ofFloored(p.getX(), p.getEyeY(), p.getZ()))
                     : 15728880;
                  this.draw(c, vc, light, -1);
                  if (blend != null && blend.next() != null && tex == blend.base() && blend.alpha() > 0.004F) {
                     VertexConsumer fade = (VertexConsumer)this.fading
                        .computeIfAbsent(
                           blend.next(), k -> ((WorldDraw.Batch)FADE_BATCHES.computeIfAbsent(k, l -> new WorldDraw.Batch(Mc.skinLayer(l), 16384))).begin()
                        );
                     this.draw(c, fade, light, Math.round(blend.alpha() * 255.0F) << 24 | 16777215);
                  }
               }
            }
         }
      }
   }

   private static Capes.Back uprightBack(Vec3d feet, Vec3d forward, double scale, boolean crouching, boolean armored) {
      double tilt = crouching ? 0.5 : 0.0;
      double modelScale = scale * 0.9375;
      double modelY = (1.501 - (crouching ? 0.2 : 0.0)) * modelScale;
      double renderY = crouching ? -0.125 * scale : 0.0;
      double shell = (armored ? 3.0 : 2.25) / 16.0 * modelScale;
      return new Capes.Back(
         feet.add(0.0, modelY + renderY, 0.0),
         UP.multiply(Math.cos(tilt)).add(forward.multiply(Math.sin(tilt))),
         forward.multiply(Math.cos(tilt)).subtract(UP.multiply(Math.sin(tilt))),
         shell + 0.03125 + 0.009 * scale,
         false
      );
   }

   private static Capes.Back horizontalBack(Vec3d feet, Vec3d forward, double tilt) {
      Vec3d up = UP.multiply(Math.cos(tilt)).add(forward.multiply(Math.sin(tilt)));
      Vec3d ahead = forward.multiply(Math.cos(tilt)).subtract(UP.multiply(Math.sin(tilt)));
      return new Capes.Back(feet.add(0.0, 0.3, 0.0).add(up.multiply(0.74)), up, ahead, 0.16025, true);
   }

   private static void shiftShoulders(Capes.Cloth c, Vec3d poseDelta) {
      for (int side = 0; side < 2; side++) {
         c.pin0[side * 3] = c.pin0[side * 3] + poseDelta.x;
         c.pin0[side * 3 + 1] = c.pin0[side * 3 + 1] + poseDelta.y;
         c.pin0[side * 3 + 2] = c.pin0[side * 3 + 2] + poseDelta.z;
      }

      for (int row = 0; row < c.rows; row++) {
         double follow = 1.0 - 0.52 * row / (c.rows - 1);

         for (int side = 0; side < 2; side++) {
            int i = row * 2 + side;
            c.x[i] = c.x[i] + poseDelta.x * follow;
            c.y[i] = c.y[i] + poseDelta.y * follow;
            c.z[i] = c.z[i] + poseDelta.z * follow;
            c.px[i] = c.px[i] + poseDelta.x * follow;
            c.py[i] = c.py[i] + poseDelta.y * follow;
            c.pz[i] = c.pz[i] + poseDelta.z * follow;
         }
      }
   }

   private Capes.Cloth build(int rows, int id) {
      Capes.Cloth c = new Capes.Cloth();
      c.rows = rows;
      int n = rows * 2;
      c.x = new double[n];
      c.y = new double[n];
      c.z = new double[n];
      c.px = new double[n];
      c.py = new double[n];
      c.pz = new double[n];
      c.nx = new float[n];
      c.ny = new float[n];
      c.nz = new float[n];
      c.seed = id * 31L + 7L;
      float dy = 1.0F / (rows - 1);
      float diag = (float)Math.hypot(0.625, dy);
      List<float[]> links = new ArrayList();

      for (int j = 0; j < rows; j++) {
         int l = j * 2;
         int r = l + 1;
         links.add(new float[]{l, r, 0.625F, 1.0F});
         if (j + 1 < rows) {
            links.add(new float[]{l, l + 2, dy, 1.0F});
            links.add(new float[]{r, r + 2, dy, 1.0F});
            links.add(new float[]{l, r + 2, diag, 1.0F});
            links.add(new float[]{r, l + 2, diag, 1.0F});
         }

         if (j + 2 < rows) {
            links.add(new float[]{l, l + 4, dy * 2.0F, 0.35F});
            links.add(new float[]{r, r + 4, dy * 2.0F, 0.35F});
         }
      }

      int m = links.size();
      c.la = new int[m];
      c.lb = new int[m];
      c.rest = new float[m];
      c.stiff = new float[m];

      for (int i = 0; i < m; i++) {
         float[] l = (float[])links.get(i);
         c.la[i] = (int)l[0];
         c.lb[i] = (int)l[1];
         c.rest[i] = l[2];
         c.stiff[i] = l[3];
      }

      return c;
   }

   private static void pins(Vec3d anchor, Vec3d right, double[] out) {
      double h = 0.3125;
      out[0] = anchor.x - right.x * h;
      out[1] = anchor.y - right.y * h;
      out[2] = anchor.z - right.z * h;
      out[3] = anchor.x + right.x * h;
      out[4] = anchor.y + right.y * h;
      out[5] = anchor.z + right.z * h;
   }

   private void hang(Capes.Cloth c, Vec3d anchor, Vec3d right, Vec3d upT) {
      double[] q = new double[6];
      pins(anchor, right, q);
      System.arraycopy(q, 0, c.pin0, 0, 6);
      double dy = 1.0F / (c.rows - 1);

      for (int j = 0; j < c.rows; j++) {
         for (int s = 0; s < 2; s++) {
            int k = j * 2 + s;
            c.x[k] = c.px[k] = q[s * 3] - upT.x * dy * j;
            c.y[k] = c.py[k] = q[s * 3 + 1] - upT.y * dy * j;
            c.z[k] = c.pz[k] = q[s * 3 + 2] - upT.z * dy * j;
         }
      }

      c.lastAx = anchor.x;
      c.lastAy = anchor.y;
      c.lastAz = anchor.z;
   }

   private void simulate(Capes.Cloth c, float dt, Vec3d anchor, Vec3d right, Capes.Back back, double floorY) {
      if (dt <= 0.0F) {
         pins(anchor, right, c.pin0);

         for (int edge = 0; edge < 2; edge++) {
            c.x[edge] = c.px[edge] = c.pin0[edge * 3];
            c.y[edge] = c.py[edge] = c.pin0[edge * 3 + 1];
            c.z[edge] = c.pz[edge] = c.pin0[edge * 3 + 2];
         }

         this.collide(c, back, floorY);
      } else {
         int steps = Math.max(1, Math.min(8, (int)Math.ceil(dt / 0.008333334F)));
         double h = dt / steps;
         double t = Frame.time();
         double wa = t * 0.07 + c.seed % 7L;
         double gust = 0.55 + 0.45 * Math.sin(t * 0.9 + c.seed) * Math.sin(t * 0.37 + 1.3);
         double ws = this.wind.d() * 3.0 * gust;
         double wx = Math.cos(wa) * ws;
         double wz = Math.sin(wa) * ws;
         double drag = 0.5 * this.motion.d();
         double aero = 0.7 * this.motion.d();
         double[] q = new double[6];
         pins(anchor, right, q);
         int n = c.rows * 2;
         double vax = (q[0] - c.pin0[0]) / dt;
         double vay = (q[1] - c.pin0[1]) / dt;
         double vaz = (q[2] - c.pin0[2]) / dt;
         double speed = Math.min(1.0, Math.sqrt(vax * vax + vaz * vaz) / 5.6);
         double lift = (q[1] - c.pin0[1]) * 0.75;

         for (int k = 2; k < n; k++) {
            c.y[k] = c.y[k] + lift;
            c.py[k] = c.py[k] + lift;
         }

         double flutter = speed * this.motion.d() * 8.0;

         for (int s = 0; s < steps; s++) {
            double f = (double)(s + 1) / steps;

            for (int k = 0; k < 2; k++) {
               c.px[k] = c.x[k];
               c.py[k] = c.y[k];
               c.pz[k] = c.z[k];
               c.x[k] = c.pin0[k * 3] + (q[k * 3] - c.pin0[k * 3]) * f;
               c.y[k] = c.pin0[k * 3 + 1] + (q[k * 3 + 1] - c.pin0[k * 3 + 1]) * f;
               c.z[k] = c.pin0[k * 3 + 2] + (q[k * 3 + 2] - c.pin0[k * 3 + 2]) * f;
            }

            double ts = t + s * h;

            for (int k = 2; k < n; k++) {
               double vx = (c.x[k] - c.px[k]) / h;
               double vy = (c.y[k] - c.py[k]) / h;
               double vz = (c.z[k] - c.pz[k]) / h;
               double rx = wx - vx;
               double ry = -vy * 0.35;
               double rz = wz - vz;
               double nd = rx * c.nx[k] + ry * c.ny[k] + rz * c.nz[k];
               int j = k >> 1;
               double along = (double)j / (c.rows - 1);
               double wave = flutter * along * (Math.sin(ts * 11.0 - along * 7.2 + c.seed) + 0.35 * Math.sin(ts * 7.3 - along * 5.6) * ((k & 1) == 0 ? 1 : -1));
               double push = aero * nd + wave;
               double ax = drag * rx + push * c.nx[k] - 3.0 * (vx - vax);
               double ay = -9.0 + drag * ry + push * c.ny[k] - 3.0 * (vy - vay);
               double az = drag * rz + push * c.nz[k] - 3.0 * (vz - vaz);
               double nx = c.x[k] + (c.x[k] - c.px[k]) * 0.995 + ax * h * h;
               double ny = c.y[k] + (c.y[k] - c.py[k]) * 0.995 + ay * h * h;
               double nz = c.z[k] + (c.z[k] - c.pz[k]) * 0.995 + az * h * h;
               c.px[k] = c.x[k];
               c.py[k] = c.y[k];
               c.pz[k] = c.z[k];
               c.x[k] = nx;
               c.y[k] = ny;
               c.z[k] = nz;
            }

            for (int it = 0; it < 6; it++) {
               for (int l = 0; l < c.la.length; l++) {
                  int a = c.la[l];
                  int b = c.lb[l];
                  boolean pa = a < 2;
                  boolean pb = b < 2;
                  if (!pa || !pb) {
                     double dx = c.x[b] - c.x[a];
                     double dy = c.y[b] - c.y[a];
                     double dz = c.z[b] - c.z[a];
                     double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
                     if (!(d < 1.0E-7)) {
                        double diff = (d - c.rest[l]) / d * c.stiff[l];
                        double wa2 = pa ? 0.0 : (pb ? 1.0 : 0.5);
                        double wb2 = pb ? 0.0 : (pa ? 1.0 : 0.5);
                        c.x[a] = c.x[a] + dx * diff * wa2;
                        c.y[a] = c.y[a] + dy * diff * wa2;
                        c.z[a] = c.z[a] + dz * diff * wa2;
                        c.x[b] = c.x[b] - dx * diff * wb2;
                        c.y[b] = c.y[b] - dy * diff * wb2;
                        c.z[b] = c.z[b] - dz * diff * wb2;
                     }
                  }
               }

               this.tether(c);
               this.cone(c, back.up(), back.forward());
               this.collide(c, back, floorY);
            }
         }

         System.arraycopy(q, 0, c.pin0, 0, 6);
      }
   }

   private void tether(Capes.Cloth c) {
      double dy = 1.0F / (c.rows - 1);

      for (int j = 1; j < c.rows; j++) {
         double max = j * dy * 1.02;

         for (int s = 0; s < 2; s++) {
            int k = j * 2 + s;
            double dx = c.x[k] - c.x[s];
            double ddy = c.y[k] - c.y[s];
            double dz = c.z[k] - c.z[s];
            double d = Math.sqrt(dx * dx + ddy * ddy + dz * dz);
            if (!(d <= max)) {
               double f = (d - max) / d;
               c.x[k] = c.x[k] - dx * f;
               c.y[k] = c.y[k] - ddy * f;
               c.z[k] = c.z[k] - dz * f;
            }
         }
      }
   }

   private void cone(Capes.Cloth c, Vec3d upT, Vec3d fwdT) {
      for (int j = 1; j < c.rows; j++) {
         for (int s = 0; s < 2; s++) {
            int k = j * 2 + s;
            double dx = c.x[k] - c.x[s];
            double dy = c.y[k] - c.y[s];
            double dz = c.z[k] - c.z[s];
            double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (!(d < 1.0E-6)) {
               double du = dx * upT.x + dy * upT.y + dz * upT.z;
               if (!(du <= -d * COS_LIFT)) {
                  double hx = dx - upT.x * du;
                  double hy = dy - upT.y * du;
                  double hz = dz - upT.z * du;
                  double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
                  if (hl < 1.0E-6) {
                     hx = -fwdT.x;
                     hy = -fwdT.y;
                     hz = -fwdT.z;
                     hl = 1.0;
                  }

                  c.x[k] = c.x[s] - upT.x * d * COS_LIFT + hx / hl * d * SIN_LIFT;
                  c.y[k] = c.y[s] - upT.y * d * COS_LIFT + hy / hl * d * SIN_LIFT;
                  c.z[k] = c.z[s] - upT.z * d * COS_LIFT + hz / hl * d * SIN_LIFT;
               }
            }
         }
      }
   }

   private void collide(Capes.Cloth c, Capes.Back back, double floorY) {
      Vec3d origin = back.origin();
      Vec3d up = back.up();
      Vec3d forward = back.forward();
      double horizontalLengthSq = forward.x * forward.x + forward.z * forward.z;
      int n = c.rows * 2;

      for (int k = 2; k < n; k++) {
         if (!back.horizontal()) {
            keepAboveFloor(c, k, floorY);
         }

         double dx = c.x[k] - origin.x;
         double dy = c.y[k] - origin.y;
         double dz = c.z[k] - origin.z;
         double throughBack = dx * forward.x + dy * forward.y + dz * forward.z + back.clearance();
         if (throughBack > 0.0) {
            if (!back.horizontal()) {
               double push = -throughBack / horizontalLengthSq;
               c.x[k] = c.x[k] + forward.x * push;
               c.z[k] = c.z[k] + forward.z * push;
            } else {
               double along = dx * up.x + dy * up.y + dz * up.z;
               if (along > -1.54 && along < 0.04) {
                  c.x[k] = c.x[k] - forward.x * throughBack;
                  c.y[k] = c.y[k] - forward.y * throughBack;
                  c.z[k] = c.z[k] - forward.z * throughBack;
               }
            }
         }

         if (back.horizontal()) {
            keepAboveFloor(c, k, floorY);
         }
      }
   }

   private static void keepAboveFloor(Capes.Cloth c, int k, double floorY) {
      if (!(c.y[k] >= floorY + 0.0625)) {
         c.y[k] = floorY + 0.0625;
         c.px[k] = c.px[k] + (c.x[k] - c.px[k]) * 0.5;
         c.pz[k] = c.pz[k] + (c.z[k] - c.pz[k]) * 0.5;
      }
   }

   private void normals(Capes.Cloth c, Vec3d fwdT) {
      for (int j = 0; j < c.rows; j++) {
         int l = j * 2;
         int r = l + 1;
         int u = Math.max(0, j - 1) * 2;
         int d = Math.min(c.rows - 1, j + 1) * 2;
         double ax = c.x[r] - c.x[l];
         double ay = c.y[r] - c.y[l];
         double az = c.z[r] - c.z[l];
         double bx = (c.x[d] + c.x[d + 1] - c.x[u] - c.x[u + 1]) * 0.5;
         double by = (c.y[d] + c.y[d + 1] - c.y[u] - c.y[u + 1]) * 0.5;
         double bz = (c.z[d] + c.z[d + 1] - c.z[u] - c.z[u + 1]) * 0.5;
         double nx = by * az - bz * ay;
         double ny = bz * ax - bx * az;
         double nz = bx * ay - by * ax;
         double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
         if (len < 1.0E-9) {
            nx = -fwdT.x;
            ny = -fwdT.y;
            nz = -fwdT.z;
            len = 1.0;
         }

         for (int k = l; k <= r; k++) {
            c.nx[k] = (float)(nx / len);
            c.ny[k] = (float)(ny / len);
            c.nz[k] = (float)(nz / len);
         }
      }
   }

   private void draw(Capes.Cloth c, VertexConsumer vc, int light, int color) {
      Vec3d cam = WorldDraw.camera();
      float h = 0.03125F;
      int rows = c.rows;

      for (int j = 0; j + 1 < rows; j++) {
         int a = j * 2;
         int b = a + 1;
         int d = a + 2;
         int e = a + 3;
         float v0 = (1.0F + 16.0F * j / (rows - 1)) / 32.0F;
         float v1 = (1.0F + 16.0F * (j + 1) / (rows - 1)) / 32.0F;
         float fx = (c.nx[a] + c.nx[d]) * 0.5F;
         float fy = (c.ny[a] + c.ny[d]) * 0.5F;
         float fz = (c.nz[a] + c.nz[d]) * 0.5F;
         float fl = (float)Math.sqrt(fx * fx + fy * fy + fz * fz);
         if (fl > 1.0E-6F) {
            fx /= fl;
            fy /= fl;
            fz /= fl;
         }

         v(vc, c, a, h, cam, 0.015625F, v0, light, fx, fy, fz, color);
         v(vc, c, b, h, cam, 0.171875F, v0, light, fx, fy, fz, color);
         v(vc, c, e, h, cam, 0.171875F, v1, light, fx, fy, fz, color);
         v(vc, c, d, h, cam, 0.015625F, v1, light, fx, fy, fz, color);
         v(vc, c, a, -h, cam, 0.34375F, v0, light, -fx, -fy, -fz, color);
         v(vc, c, d, -h, cam, 0.34375F, v1, light, -fx, -fy, -fz, color);
         v(vc, c, e, -h, cam, 0.1875F, v1, light, -fx, -fy, -fz, color);
         v(vc, c, b, -h, cam, 0.1875F, v0, light, -fx, -fy, -fz, color);
         float sx = (float)(c.x[b] - c.x[a]);
         float sy = (float)(c.y[b] - c.y[a]);
         float sz = (float)(c.z[b] - c.z[a]);
         float sl = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
         if (sl > 1.0E-6F) {
            sx /= sl;
            sy /= sl;
            sz /= sl;
         }

         v(vc, c, a, h, cam, 0.0F, v0, light, -sx, -sy, -sz, color);
         v(vc, c, d, h, cam, 0.0F, v1, light, -sx, -sy, -sz, color);
         v(vc, c, d, -h, cam, 0.015625F, v1, light, -sx, -sy, -sz, color);
         v(vc, c, a, -h, cam, 0.015625F, v0, light, -sx, -sy, -sz, color);
         v(vc, c, b, h, cam, 0.171875F, v0, light, sx, sy, sz, color);
         v(vc, c, b, -h, cam, 0.1875F, v0, light, sx, sy, sz, color);
         v(vc, c, e, -h, cam, 0.1875F, v1, light, sx, sy, sz, color);
         v(vc, c, e, h, cam, 0.171875F, v1, light, sx, sy, sz, color);
      }

      int t0 = 0;
      int t1 = 1;
      int b0 = (rows - 1) * 2;
      int b1 = b0 + 1;
      float ux = (float)(c.x[0] - c.x[2]);
      float uy = (float)(c.y[0] - c.y[2]);
      float uz = (float)(c.z[0] - c.z[2]);
      float ul = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
      if (ul > 1.0E-6F) {
         ux /= ul;
         uy /= ul;
         uz /= ul;
      }

      v(vc, c, t0, h, cam, 0.015625F, 0.03125F, light, ux, uy, uz, color);
      v(vc, c, t1, h, cam, 0.171875F, 0.03125F, light, ux, uy, uz, color);
      v(vc, c, t1, -h, cam, 0.171875F, 0.0F, light, ux, uy, uz, color);
      v(vc, c, t0, -h, cam, 0.015625F, 0.0F, light, ux, uy, uz, color);
      int pb = b0 - 2;
      float dx = (float)(c.x[b0] - c.x[pb]);
      float dy = (float)(c.y[b0] - c.y[pb]);
      float dz = (float)(c.z[b0] - c.z[pb]);
      float dl = (float)Math.sqrt(dx * dx + dy * dy + dz * dz);
      if (dl > 1.0E-6F) {
         dx /= dl;
         dy /= dl;
         dz /= dl;
      }

      v(vc, c, b0, h, cam, 0.171875F, 0.0F, light, dx, dy, dz, color);
      v(vc, c, b0, -h, cam, 0.171875F, 0.03125F, light, dx, dy, dz, color);
      v(vc, c, b1, -h, cam, 0.328125F, 0.03125F, light, dx, dy, dz, color);
      v(vc, c, b1, h, cam, 0.328125F, 0.0F, light, dx, dy, dz, color);
   }

   private static void v(VertexConsumer vc, Capes.Cloth c, int k, float off, Vec3d cam, float u, float v, int light, float nx, float ny, float nz, int color) {
      vc.vertex(
            (float)(c.x[k] + c.nx[k] * off - cam.x),
            (float)(c.y[k] + c.ny[k] * off - cam.y),
            (float)(c.z[k] + c.nz[k] * off - cam.z)
         )
         .color(color)
         .texture(u, v)
         .overlay(OverlayTexture.DEFAULT_UV)
         .light(light)
         .normal(nx, ny, nz);
   }

   @Environment(EnvType.CLIENT)
   private record Back(Vec3d origin, Vec3d up, Vec3d forward, double clearance, boolean horizontal) {
      Vec3d anchor() {
         return this.origin.subtract(this.forward.multiply(this.clearance));
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Cloth {
      int rows;
      double[] x;
      double[] y;
      double[] z;
      double[] px;
      double[] py;
      double[] pz;
      float[] nx;
      float[] ny;
      float[] nz;
      int[] la;
      int[] lb;
      float[] rest;
      float[] stiff;
      double[] pin0 = new double[6];
      double lastAx = Double.NaN;
      double lastAy;
      double lastAz;
      boolean crouching;
      long seed;
      boolean seen;
   }
}
