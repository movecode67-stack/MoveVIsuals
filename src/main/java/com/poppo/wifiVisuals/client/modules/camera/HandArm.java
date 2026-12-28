package com.poppo.wifiVisuals.client.modules.camera;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class HandArm {
   private static final Vector3f SHOULDER = new Vector3f(1.0F, -0.98F, -0.15F);
   static final float GRIP = 0.18F;
   static final float LENGTH = 0.68F * (float)Math.sqrt(2.0);
   private static final float SIZE = 0.76F;
   private static final float PALM = 0.125F;
   private static final float BEND = (float)Math.toRadians(24.0);

   private HandArm() {
   }

   public static boolean blade(ItemStack stack) {
      return stack.isIn(ItemTags.field_42611)
         || stack.isIn(ItemTags.field_42612)
         || stack.isIn(ItemTags.field_42614)
         || stack.isIn(ItemTags.field_42615)
         || stack.isIn(ItemTags.field_42613)
         || stack.isOf(Items.field_49814)
         || stack.isOf(Items.field_8600)
         || stack.isOf(Items.field_8894)
         || stack.isOf(Items.field_49821)
         || stack.isOf(Items.field_8606);
   }

   public static Vector3f handle(ItemStack stack, boolean solid) {
      if (stack.isOf(Items.field_49814)) {
         return point(0.18F, 0.18F, 0.9F, 0.0F, 3.0F, 0.8F);
      } else if (blade(stack)) {
         return point(0.18F, 0.18F, 0.68F, 1.13F, 3.2F, 1.13F);
      } else {
         return solid ? new Vector3f(0.02F, -0.2F, 0.02F) : point(0.4F, 0.24F, 0.68F, 1.13F, 3.2F, 1.13F);
      }
   }

   static Vector3f point(float u, float v, float scale, float tx, float ty, float tz) {
      float x = (u - 0.5F) * scale;
      float y = (v - 0.5F) * scale;
      double r = Math.toRadians(25.0);
      float along = (float)(x * Math.cos(r) - y * Math.sin(r));
      float up = (float)(x * Math.sin(r) + y * Math.cos(r));
      return new Vector3f(tx / 16.0F, up + ty / 16.0F, along + tz / 16.0F);
   }

   public static Matrix4f arm(Matrix4f item, Vector3f handle, boolean blade, Vector3f[] pose, boolean right, boolean slim, float pivotY) {
      Matrix4f grip = right ? new Matrix4f(item) : mirror(item);
      Vector3f fist = grip.transformPosition(new Vector3f(handle));
      float scale = grip.transformDirection(new Vector3f(0.0F, 1.0F, 0.0F)).length();
      Vector3f up;
      Vector3f palm;
      float reach;
      if (pose != null) {
         up = grip.transformDirection(new Vector3f(pose[0]));
         reach = Math.max(0.05F, up.length());
         up.div(reach);
         palm = grip.transformDirection(new Vector3f(pose[1]));
      } else {
         up = new Vector3f(SHOULDER).sub(fist);
         reach = Math.max(0.05F, up.length());
         up.div(reach);
         float c = (float)Math.cos(Math.toRadians(20.0));
         float s = (float)Math.sin(Math.toRadians(20.0));
         palm = grip.transformDirection(new Vector3f(0.0F, c, s)).normalize();
         if (blade) {
            across(up, grip.transformDirection(new Vector3f(0.0F, -s, c)).normalize());
         } else {
            palm.add(0.0F, 0.0F, -0.35F);
         }
      }

      Vector3f back = palm.sub(new Vector3f(up).mul(palm.dot(up))).negate();
      if (back.lengthSquared() < 1.0E-6F) {
         back.set(0.0F, 0.0F, 1.0F).sub(new Vector3f(up).mul(up.z));
      }

      back.normalize();
      Vector3f side = new Vector3f(up).cross(back);
      float size = 0.76F * Math.max(0.5F, Math.min(1.3F, scale));
      float stretch = Math.max(1.0F, Math.min(1.7F, reach / (0.72F * size)));
      Matrix4f m = new Matrix4f(side.x, side.y, side.z, 0.0F, up.x, up.y, up.z, 0.0F, back.x, back.y, back.z, 0.0F, fist.x, fist.y, fist.z, 1.0F);
      m.scale(size, size * stretch, size).translate(0.0F, -0.125F / stretch, 0.0F);
      m.rotateZ((float) Math.PI).translate((slim ? 0.5F : 1.0F) / 16.0F, -0.625F, 0.0F);
      m.rotateZ(-0.1F).translate(0.3125F, -pivotY / 16.0F, 0.0F);
      return right ? m : mirror(m);
   }

   private static void across(Vector3f arm, Vector3f wanted) {
      float angle = (float)Math.acos(Math.max(-1.0F, Math.min(1.0F, arm.dot(wanted))));
      if (!(angle < 0.001F)) {
         float to = angle <= BEND ? angle : BEND * (float)((Math.PI - angle) / (Math.PI - BEND));
         Vector3f side = new Vector3f(wanted).sub(new Vector3f(arm).mul(arm.dot(wanted)));
         if (!(side.lengthSquared() < 1.0E-6F)) {
            arm.mul((float)Math.cos(to)).add(side.normalize().mul((float)Math.sin(to)));
         }
      }
   }

   private static Matrix4f mirror(Matrix4f m) {
      return new Matrix4f().scaling(-1.0F, 1.0F, 1.0F).mul(m).scale(-1.0F, 1.0F, 1.0F);
   }
}
