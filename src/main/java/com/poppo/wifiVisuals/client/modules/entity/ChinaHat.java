package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public class ChinaHat extends Module {
   public final ModeSetting style = this.add(
      new ModeSetting(
            "style", "hat_cone", "hat_cone", "hat_cone_low", "hat_cone_stepped", "hat_cone_ridge", "hat_cone_curve", "hat_cone_double", "hat_cone_ribbed"
         )
         .section("wifi.section.content")
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -1056964609, true));
   public final NumberSetting radius = this.add(new NumberSetting("radius", 0.62, 0.3, 1.2, 0.01));
   public final NumberSetting height = this.add(new NumberSetting("height", 0.3, 0.1, 0.8, 0.01));
   public final NumberSetting spin = this.add(new NumberSetting("spin", 0.4, 0.0, 3.0, 0.05));
   public final BoolSetting firstPerson = this.add(new BoolSetting("first_person", false));
   public final BoolSetting others = this.add(new BoolSetting("others", false));
   private static WorldDraw.Batch fill;
   private static WorldDraw.Batch rim;
   private static final float TAU = (float) (Math.PI * 2);
   private static final ChinaHat.Cone[] CONES = new ChinaHat.Cone[]{
      new ChinaHat.Cone(48, new float[]{1.0F, 0.0F}, new float[]{0.0F, 1.0F}, new float[]{0.0F, 0.44F}, 0),
      new ChinaHat.Cone(48, new float[]{1.12F, 0.96F, 0.0F}, new float[]{0.0F, 0.09F, 0.56F}, new float[]{0.0F, 0.2F, 0.48F}, 1),
      new ChinaHat.Cone(
         12,
         new float[]{1.0F, 0.85F, 0.82F, 0.55F, 0.52F, 0.26F, 0.23F, 0.0F},
         new float[]{0.0F, 0.18F, 0.27F, 0.52F, 0.6F, 0.83F, 0.9F, 1.16F},
         new float[]{0.0F, 0.18F, 0.3F, 0.18F, 0.38F, 0.26F, 0.43F, 0.62F},
         4
      ),
      new ChinaHat.Cone(6, new float[]{1.0F, 0.86F, 0.0F}, new float[]{0.0F, 0.16F, 1.22F}, new float[]{0.0F, 0.2F, 0.58F}, 1),
      new ChinaHat.Cone(
         48,
         new float[]{1.05F, 0.88F, 0.61F, 0.36F, 0.16F, 0.0F},
         new float[]{0.0F, 0.1F, 0.33F, 0.67F, 0.96F, 1.19F},
         new float[]{0.03F, 0.19F, 0.12F, 0.25F, 0.38F, 0.58F},
         1
      ),
      new ChinaHat.Cone(
         48,
         new float[]{1.0F, 0.94F, 0.67F, 0.69F, 0.48F, 0.0F},
         new float[]{0.0F, 0.12F, 0.39F, 0.47F, 0.69F, 1.22F},
         new float[]{0.0F, 0.2F, 0.19F, 0.4F, 0.28F, 0.52F},
         3
      ),
      new ChinaHat.Cone(48, new float[]{1.0F, 0.92F, 0.42F, 0.0F}, new float[]{0.0F, 0.08F, 0.72F, 1.02F}, new float[]{0.0F, 0.22F, 0.28F, 0.6F}, 1)
   };

   public ChinaHat() {
      super("china_hat", Category.ENTITY, "hat");
   }

   @Override
   public Play preview() {
      return Plays.pose(this);
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (mc.world != null && me != null) {
         WorldDraw.beginFrame();
         if (fill == null) {
            fill = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 16384);
            rim = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 16384);
         }

         VertexConsumer vc = fill.begin();
         VertexConsumer rc = rim.begin();
         Vec3d cam = WorldDraw.camera();

         for (Entity e : Stage.entities()) {
            if (e instanceof PlayerEntity p && !p.isInvisible() && !Emotes.doing(p)) {
               boolean self = p == me;
               if ((self || this.others.on()) && (!self || !Stage.firstPerson() || this.firstPerson.on()) && !(me.squaredDistanceTo(e) > 2304.0)) {
                  Vec3d pos = p.getLerpedPos(tickDelta);
                  float x = (float)(pos.x - cam.x);
                  float z = (float)(pos.z - cam.z);
                  float y = (float)(pos.y - cam.y) + p.getHeight() + 0.05F;
                  this.hat(vc, rc, x, y, z);
               }
            }
         }

         fill.draw();
         rim.draw();
      }
   }

   private void hat(VertexConsumer fill, VertexConsumer line, float x, float y, float z) {
      int mode = this.style.index();
      ChinaHat.Cone cone = CONES[mode];
      float r = this.radius.f();
      float h = this.height.f();
      float rot = (float)(Frame.time() * this.spin.d() % (float) (Math.PI * 2));

      for (int i = 0; i < cone.sides(); i++) {
         float t0 = (float)i / cone.sides();
         float t1 = (float)(i + 1) / cone.sides();
         float a = t0 * (float) (Math.PI * 2) + rot;
         float b = t1 * (float) (Math.PI * 2) + rot;
         float ax = (float)Math.cos(a);
         float az = (float)Math.sin(a);
         float bx = (float)Math.cos(b);
         float bz = (float)Math.sin(b);
         int c0 = this.color.color(t0);
         int c1 = this.color.color(t1);
         float light = mode == 0 ? 1.0F : 0.63F + 0.37F * (0.5F + 0.5F * (ax + bx) / 2.0F);
         if (mode == 6) {
            light *= i % 4 < 2 ? 0.65F : 1.0F;
         }

         for (int j = 1; j < cone.radii().length; j++) {
            float outer = r * cone.radii()[j - 1];
            float inner = r * cone.radii()[j];
            float down = y + h * cone.heights()[j - 1];
            float up = y + h * cone.heights()[j];
            float toneA = cone.tones()[j - 1];
            float toneB = cone.tones()[j];
            fill.vertex(x + ax * outer, down, z + az * outer).color(shade(c0, toneA, light));
            fill.vertex(x + bx * outer, down, z + bz * outer).color(shade(c1, toneA, light));
            fill.vertex(x + bx * inner, up, z + bz * inner).color(shade(c1, toneB, light));
            fill.vertex(x + ax * inner, up, z + az * inner).color(shade(c0, toneB, light));
         }

         drawRim(line, x, y, z, r * cone.radii()[0], ax, az, bx, bz, c0, c1, 0.019F);
         if (cone.trim() > 0) {
            int j = cone.trim();
            drawRim(line, x, y + h * cone.heights()[j], z, r * cone.radii()[j], ax, az, bx, bz, Colors.mixWhite(c0, 0.36F), Colors.mixWhite(c1, 0.36F), 0.009F);
         }
      }
   }

   private static int shade(int color, float tone, float light) {
      return Colors.fade(Colors.brightness(Colors.mixWhite(color, tone), light), 0.78F + 0.22F * tone);
   }

   private static void drawRim(VertexConsumer out, float x, float y, float z, float r, float ax, float az, float bx, float bz, int c0, int c1, float width) {
      WorldDraw.ribbonSegment(out, x + ax * r, y, z + az * r, x + bx * r, y, z + bz * r, width, width, c0, c1, 0.0F, 1.0F);
   }

   @Environment(EnvType.CLIENT)
   private record Cone(int sides, float[] radii, float[] heights, float[] tones, int trim) {
   }
}
