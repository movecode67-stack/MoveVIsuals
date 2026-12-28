package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class EffectBodyPose {
   private final double x;
   private final double y;
   private final double z;
   private final float pivotX;
   private final float pivotY;
   private final float pivotZ;
   private final Vector3f right;
   private final Vector3f up;
   private final Vector3f forward;

   EffectBodyPose(double x, double y, double z, float pivotX, float pivotY, float pivotZ, float yaw, float pitch, float roll) {
      this.x = x;
      this.y = y;
      this.z = z;
      this.pivotX = pivotX;
      this.pivotY = pivotY;
      this.pivotZ = pivotZ;
      Quaternionf turn = new Quaternionf().rotationYXZ(yaw, pitch, roll);
      this.right = turn.transform(new Vector3f(-1.0F, 0.0F, 0.0F));
      this.up = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      this.forward = turn.transform(new Vector3f(0.0F, 0.0F, 1.0F));
   }

   void draw(Shapes.Ctx c, Voxels.Body b, int index, float half, int color) {
      this.draw(c, b, index, half, color, 1.0F);
   }

   void draw(Shapes.Ctx c, Voxels.Body b, int index, float half, int color, float scale) {
      float r = (b.lr[index] - this.pivotX) * scale;
      float u = (b.lu[index] - this.pivotY) * scale;
      float f = (b.lf[index] - this.pivotZ) * scale;
      half *= scale;
      c.cube(
         this.x + r * this.right.x + u * this.up.x + f * this.forward.x,
         this.y + r * this.right.y + u * this.up.y + f * this.forward.y,
         this.z + r * this.right.z + u * this.up.z + f * this.forward.z,
         this.right.x * half,
         this.right.y * half,
         this.right.z * half,
         this.up.x * half,
         this.up.y * half,
         this.up.z * half,
         this.forward.x * half,
         this.forward.y * half,
         this.forward.z * half,
         color
      );
   }
}
