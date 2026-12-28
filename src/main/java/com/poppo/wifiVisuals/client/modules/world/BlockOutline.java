package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public class BlockOutline extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "glow", "glow", "outline", "fill"));
   public final ModeSetting colorMode = this.add(new ModeSetting("color_mode", "single", "single", "rainbow", "rainbow_wave"));
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true)).visibleIf(() -> this.colorMode.is("single"));
   public final NumberSetting rainbowSpeed = this.add(new NumberSetting("rainbow_speed", 1.0, 0.1, 4.0, 0.05)).visibleIf(() -> !this.colorMode.is("single"));
   public final NumberSetting width = this.add(new NumberSetting("width", 1.0, 0.4, 3.0, 0.1));
   public final NumberSetting fillAlpha = this.add(new NumberSetting("fill_alpha", 0.12, 0.0, 0.5, 0.01));
   public final BoolSetting glide = this.add(new BoolSetting("glide", true));
   public final BoolSetting pulse = this.add(new BoolSetting("pulse", true));
   private float[] edges = new float[0];
   private float[] boxes = new float[0];
   private VoxelShape lastShape;
   private Spring[] box = new Spring[6];
   private Anim visible = new Anim(0.0F, 14.0F);
   private double lastSeen = -1.0;
   private boolean snapped;
   private final Scene.Local<BlockOutline.Saved> saved = Scene.local(BlockOutline.Saved::new);
   private BlockOutline.Saved loaded;
   private static final int[][] STAGE_BLOCKS = new int[][]{{0, 0, -1}, {1, 0, -1}, {1, 1, -1}, {-1, 0, -1}};
   private static WorldDraw.Batch ribbons;
   private static WorldDraw.Batch fill;

   private void useScene() {
      BlockOutline.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.edges = this.edges;
            this.loaded.boxes = this.boxes;
            this.loaded.lastShape = this.lastShape;
            this.loaded.box = this.box;
            this.loaded.visible = this.visible;
            this.loaded.lastSeen = this.lastSeen;
            this.loaded.snapped = this.snapped;
         }

         if (s.box == null) {
            s.box = new Spring[6];

            for (int i = 0; i < 6; i++) {
               s.box[i] = new Spring(0.0F, 420.0F, 34.0F);
            }

            s.visible = new Anim(0.0F, 14.0F);
         }

         this.edges = s.edges;
         this.boxes = s.boxes;
         this.lastShape = s.lastShape;
         this.box = s.box;
         this.visible = s.visible;
         this.lastSeen = s.lastSeen;
         this.snapped = s.snapped;
         this.loaded = s;
      }
   }

   @Override
   public Play preview() {
      return new Play() {
         int target;

         @Override
         public void start(Stage s) {
            this.target = 0;
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.block(0, 0, -1, Blocks.field_9980.getDefaultState());
            s.block(1, 0, -1, Blocks.field_10161.getDefaultState());
            s.block(1, 1, -1, Blocks.field_10504.getDefaultState());
            s.block(-1, 0, -1, Blocks.field_10340.getDefaultState());
            s.hero().at(-1.8, 0.0, 0.4).face(-110.0F).pitch = 25.0F;
            s.focus(-0.3, 0.9, -0.3, 3.7F);
         }

         @Override
         public void tick(Stage s, int t) {
            if (t % 24 == 0) {
               this.target = (this.target + 1) % BlockOutline.STAGE_BLOCKS.length;
            }

            int[] b = BlockOutline.STAGE_BLOCKS[this.target];
            Stage.Actor hero = s.hero();
            double dx = b[0] - hero.x;
            double dy = b[1] + 0.5 - 1.62;
            double dz = b[2] - hero.z;
            hero.yaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
            hero.pitch = (float)Math.toDegrees(-Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
         }

         @Override
         public void frame(Stage s, float partial) {
            int[] b = BlockOutline.STAGE_BLOCKS[this.target];
            BlockOutline.this.renderOutline(s.blockPos(b[0], b[1], b[2]), VoxelShapes.fullCube(), partial);
            BlockOutline.this.renderWorld(partial);
         }
      };
   }

   public BlockOutline() {
      super("block_outline", Category.WORLD, "cube_outline");

      for (int i = 0; i < 6; i++) {
         this.box[i] = new Spring(0.0F, 420.0F, 34.0F);
      }
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   public boolean renderOutline(BlockPos pos, VoxelShape shape, float tickDelta) {
      if (shape != null && !shape.isEmpty()) {
         this.useScene();
         if (shape != this.lastShape) {
            this.learnShape(shape);
         }

         Box b = shape.getBoundingBox().offset(pos);
         float[] t = new float[]{(float)b.minX, (float)b.minY, (float)b.minZ, (float)b.maxX, (float)b.maxY, (float)b.maxZ};
         if (this.snapped && this.glide.on() && !(this.visible.get() < 0.05F)) {
            for (int i = 0; i < 6; i++) {
               this.box[i].target(t[i]);
            }
         } else {
            for (int i = 0; i < 6; i++) {
               this.box[i].snap(t[i]);
            }

            this.snapped = true;
         }

         this.lastSeen = Frame.time();
         return false;
      } else {
         return true;
      }
   }

   @Override
   public void renderWorld(float tickDelta) {
      this.useScene();
      boolean seen = Frame.time() - this.lastSeen < 1.0E-4;
      float vis = this.visible.to(seen ? 1.0F : 0.0F);
      if (vis < 0.01F) {
         this.snapped = false;
      } else {
         float dt = Frame.delta();
         float[] v = new float[6];

         for (int i = 0; i < 6; i++) {
            v[i] = this.box[i].update(dt);
         }

         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         float x0 = (float)(v[0] - cam.x) - 0.002F;
         float y0 = (float)(v[1] - cam.y) - 0.002F;
         float z0 = (float)(v[2] - cam.z) - 0.002F;
         float x1 = (float)(v[3] - cam.x) + 0.002F;
         float y1 = (float)(v[4] - cam.y) + 0.002F;
         float z1 = (float)(v[5] - cam.z) + 0.002F;
         float p = this.pulse.on() ? 0.82F + 0.18F * (float)Math.sin(Frame.time() * 3.2) : 1.0F;
         float a = vis * p;
         float sx = x1 - x0;
         float sy = y1 - y0;
         float sz = z1 - z0;
         double now = Frame.time();
         if (!this.style.is("outline") && this.fillAlpha.f() > 0.001F) {
            if (fill == null) {
               fill = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 4096);
            }

            VertexConsumer vc = fill.begin();
            float top = this.fillAlpha.f() * (this.style.is("fill") ? 2.2F : 1.4F);
            float bot = this.fillAlpha.f() * (this.style.is("fill") ? 1.2F : 0.4F);

            for (int i = 0; i + 5 < this.boxes.length; i += 6) {
               float bx0 = x0 + this.boxes[i] * sx;
               float by0 = y0 + this.boxes[i + 1] * sy;
               float bz0 = z0 + this.boxes[i + 2] * sz;
               float bx1 = x0 + this.boxes[i + 3] * sx;
               float by1 = y0 + this.boxes[i + 4] * sy;
               float bz1 = z0 + this.boxes[i + 5] * sz;
               float cx = (this.boxes[i] + this.boxes[i + 3]) * 0.5F;
               float cz = (this.boxes[i + 2] + this.boxes[i + 5]) * 0.5F;
               int ct = Colors.fade(this.colorAt(cx, this.boxes[i + 4], cz, now), a * top);
               int cb = Colors.fade(this.colorAt(cx, this.boxes[i + 1], cz, now), a * bot);
               box(vc, bx0, by0, bz0, bx1, by1, bz1, ct, cb);
            }

            fill.draw();
         }

         if (ribbons == null) {
            ribbons = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 16384);
         }

         VertexConsumer vc = ribbons.begin();
         float w = 0.0085F * this.width.f();
         boolean glow = this.style.is("glow");

         for (int i = 0; i + 5 < this.edges.length; i += 6) {
            float ax = x0 + this.edges[i] * sx;
            float ay = y0 + this.edges[i + 1] * sy;
            float az = z0 + this.edges[i + 2] * sz;
            float bx = x0 + this.edges[i + 3] * sx;
            float by = y0 + this.edges[i + 4] * sy;
            float bz = z0 + this.edges[i + 5] * sz;
            int ca = Colors.fade(this.colorAt(this.edges[i], this.edges[i + 1], this.edges[i + 2], now), a);
            int cb = Colors.fade(this.colorAt(this.edges[i + 3], this.edges[i + 4], this.edges[i + 5], now), a);
            if (glow) {
               WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w * 4.5F, w * 4.5F, Colors.fade(ca, 0.28F), Colors.fade(cb, 0.28F), 0.0F, 1.0F);
            }

            WorldDraw.ribbonSegment(vc, ax, ay, az, bx, by, bz, w, w, ca, cb, 0.0F, 1.0F);
         }

         ribbons.draw();
      }
   }

   private int colorAt(float nx, float ny, float nz, double now) {
      if (this.colorMode.is("single")) {
         return Colors.lerp(this.color.color(0.5F), this.color.color(0.0F), Math.min(1.0F, ny * 1.4F));
      }

      double t = now * 0.22 * this.rainbowSpeed.d();
      if (this.colorMode.is("rainbow_wave")) {
         t += (nx + nz) * 0.25 + ny * 0.15;
      }

      float hue = (float)(t - Math.floor(t));
      return Colors.hsv(hue, 0.82F, 1.0F, 255);
   }

   private void learnShape(VoxelShape shape) {
      this.lastShape = shape;
      Box bb = shape.getBoundingBox();
      double ox = bb.minX;
      double oy = bb.minY;
      double oz = bb.minZ;
      double kx = 1.0 / Math.max(1.0E-4, bb.maxX - bb.minX);
      double ky = 1.0 / Math.max(1.0E-4, bb.maxY - bb.minY);
      double kz = 1.0 / Math.max(1.0E-4, bb.maxZ - bb.minZ);
      List<float[]> e = new ArrayList();
      shape.forEachEdge(
         (ax, ay, az, bx, by, bz) -> e.add(
            new float[]{
               (float)((ax - ox) * kx),
               (float)((ay - oy) * ky),
               (float)((az - oz) * kz),
               (float)((bx - ox) * kx),
               (float)((by - oy) * ky),
               (float)((bz - oz) * kz)
            }
         )
      );
      List<float[]> bs = new ArrayList();
      shape.forEachBox(
         (ax, ay, az, bx, by, bz) -> bs.add(
            new float[]{
               (float)((ax - ox) * kx),
               (float)((ay - oy) * ky),
               (float)((az - oz) * kz),
               (float)((bx - ox) * kx),
               (float)((by - oy) * ky),
               (float)((bz - oz) * kz)
            }
         )
      );
      if (bs.size() > 12) {
         bs.clear();
         bs.add(new float[]{0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F});
      }

      this.edges = flatten(e);
      this.boxes = flatten(bs);
   }

   private static float[] flatten(List<float[]> list) {
      float[] out = new float[list.size() * 6];

      for (int i = 0; i < list.size(); i++) {
         System.arraycopy(list.get(i), 0, out, i * 6, 6);
      }

      return out;
   }

   private static void box(VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, int top, int bottom) {
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y0, z1).color(bottom);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y0, z1).color(bottom);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y0, z1).color(bottom);
      vc.vertex(x0, y1, z1).color(top);
      vc.vertex(x0, y1, z0).color(top);
      vc.vertex(x0, y0, z0).color(bottom);
      vc.vertex(x1, y0, z0).color(bottom);
      vc.vertex(x1, y1, z0).color(top);
      vc.vertex(x1, y1, z1).color(top);
      vc.vertex(x1, y0, z1).color(bottom);
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      float[] edges = new float[0];
      float[] boxes = new float[0];
      VoxelShape lastShape;
      Spring[] box;
      Anim visible;
      double lastSeen = -1.0;
      boolean snapped;
   }
}
