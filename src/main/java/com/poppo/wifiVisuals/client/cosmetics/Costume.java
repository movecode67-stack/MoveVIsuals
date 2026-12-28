package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.modules.entity.BlockbenchEffectModel;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
final class Costume {
   private final String id;
   private final boolean translucent;
   private final Matrix4f frame = new Matrix4f();
   private final Matrix4f pose = new Matrix4f();
   private Costume.Joint[] joints;
   private WorldDraw.Batch batch;

   Costume(String id, boolean translucent) {
      this.id = id;
      this.translucent = translucent;
   }

   private VertexConsumer begin() {
      if (this.batch == null) {
         BlockbenchEffectModel model = new BlockbenchEffectModel("cosmetics", this.id);
         this.joints = new Costume.Joint[model.parts().size()];
         int i = 0;

         for (Entry<String, BlockbenchEffectModel.Part> entry : model.parts().entrySet()) {
            String name = (String)entry.getKey();
            int bone = name.endsWith(".WING_L") ? -1 : (name.endsWith(".WING_R") ? -2 : 0);
            int material = name.startsWith("body") ? 0 : (name.startsWith("trim") ? 1 : 2);
            this.joints[i++] = new Costume.Joint((BlockbenchEffectModel.Part)entry.getValue(), bone, material);
         }

         this.batch = new WorldDraw.Batch(this.translucent ? model.translucentLayer() : model.layer(), 16384);
      }

      return this.batch.begin();
   }

   static Matrix4f basis(Matrix4f dest, Vec3d origin, Vec3d x, Vec3d y, Vec3d z, double size) {
      return dest.set(
            (float)x.x,
            (float)x.y,
            (float)x.z,
            0.0F,
            (float)y.x,
            (float)y.y,
            (float)y.z,
            0.0F,
            (float)z.x,
            (float)z.y,
            (float)z.z,
            0.0F,
            (float)origin.x,
            (float)origin.y,
            (float)origin.z,
            1.0F
         )
         .scale((float)size);
   }

   void wings(Vec3d point, Vec3d x, Vec3d up, Vec3d forward, double size, float angle, int body, int trim, int fixed) {
      basis(this.frame, point, x, up, forward, size);
      VertexConsumer out = this.begin();

      for (Costume.Joint j : this.joints) {
         this.pose.identity();
         if (j.bone < 0) {
            this.pose.rotateY(j.bone == -1 ? -angle : angle);
         }

         j.mesh.drawPosed(out, this.frame, this.pose, j.material == 0 ? body : (j.material == 1 ? trim : fixed));
      }
   }

   void flush() {
      if (this.batch != null) {
         this.batch.draw();
      }
   }

   @Environment(EnvType.CLIENT)
   private record Joint(BlockbenchEffectModel.Part mesh, int bone, int material) {
   }
}
