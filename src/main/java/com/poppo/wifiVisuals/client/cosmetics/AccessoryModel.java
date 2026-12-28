package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.entity.BlockbenchEffectModel;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class AccessoryModel {
   private final String id;
   private WorldDraw.Batch batch;
   private HatMotion.Rig motion;
   private BlockbenchEffectModel.Part body;
   private BlockbenchEffectModel.Part trim;
   private BlockbenchEffectModel.Part details;

   AccessoryModel(String id) {
      this.id = id;
   }

   void draw(Vec3d origin, Vec3d right, Vec3d up, Vec3d forward, double size, int bodyColor, int trimColor, float light, float detailLight) {
      this.draw(origin, right, up, forward, size, bodyColor, trimColor, light, detailLight, Double.NaN, 0.0F);
   }

   void draw(
      Vec3d origin,
      Vec3d right,
      Vec3d up,
      Vec3d forward,
      double size,
      int bodyColor,
      int trimColor,
      float light,
      float detailLight,
      double seconds,
      float walk
   ) {
      if (this.batch == null) {
         BlockbenchEffectModel model = new BlockbenchEffectModel("cosmetics", this.id);
         this.body = model.part("body");
         this.trim = model.part("trim");
         this.details = model.part("details");
         this.motion = HatMotion.bind(model);
         this.batch = new WorldDraw.Batch(model.layer(), 16384);
      }

      VertexConsumer vertices = this.batch.begin();
      int main = Colors.brightness(bodyColor | 0xFF000000, light);
      int accent = Colors.brightness(trimColor | 0xFF000000, light);
      int fixed = Colors.brightness(-1, detailLight);
      this.body.draw(vertices, origin, right, up, forward, size, main);
      this.trim.draw(vertices, origin, right, up, forward, size, accent);
      this.details.draw(vertices, origin, right, up, forward, size, fixed);
      if (this.motion != null) {
         this.motion.draw(vertices, origin, right, up, forward, (float)size, main, accent, fixed, seconds, walk);
      }
   }

   void flush() {
      if (this.batch != null) {
         this.batch.draw();
      }
   }
}
