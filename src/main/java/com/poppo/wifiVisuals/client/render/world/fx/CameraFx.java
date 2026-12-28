package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.core.util.Frame;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

@Environment(EnvType.CLIENT)
public final class CameraFx {
   private CameraFx() {
   }

   public static void shake(float strength) {
      Scene.current().kick.shake(strength);
   }

   public static void punch(float amount) {
      Scene.current().kick.punch(amount);
   }

   public static void applyShake(MatrixStack matrices) {
      float[] r = Scene.MAIN.kick.shakeDegrees();
      if (r != null) {
         matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(r[0]));
         matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(r[1]));
      }
   }

   public static float fovMultiplier() {
      return Scene.MAIN.kick.fovMultiplier();
   }

   @Environment(EnvType.CLIENT)
   public static final class Kick {
      private float shakeStrength;
      private double shakeStart = -100.0;
      private float punchAmount;
      private double punchStart = -100.0;

      public void shake(float strength) {
         float current = this.shakeNow();
         if (strength > current) {
            this.shakeStrength = strength;
            this.shakeStart = Frame.time();
         }
      }

      public void punch(float amount) {
         this.punchAmount = amount;
         this.punchStart = Frame.time();
      }

      public void reset() {
         this.shakeStart = -100.0;
         this.punchStart = -100.0;
      }

      private float shakeNow() {
         double age = Frame.time() - this.shakeStart;
         return !(age < 0.0) && !(age > 2.0) ? this.shakeStrength * (float)Math.exp(-age * 4.5) : 0.0F;
      }

      public float[] shakeDegrees() {
         float s = this.shakeNow();
         if (s < 0.01F) {
            return null;
         }

         double t = Frame.time();
         float rz = (float)(Math.sin(t * 47.0) * 0.6 + Math.sin(t * 83.0 + 1.3) * 0.4) * s * 1.6F;
         float rx = (float)(Math.sin(t * 59.0 + 2.1) * 0.6 + Math.sin(t * 97.0 + 0.4) * 0.4) * s * 1.1F;
         return new float[]{rz, rx};
      }

      public float fovMultiplier() {
         double age = Frame.time() - this.punchStart;
         if (!(age < 0.0) && !(age > 0.9) && !(this.punchAmount <= 0.0F)) {
            float k;
            if (age < 0.07) {
               k = (float)(age / 0.07);
            } else {
               float u = (float)((age - 0.07) / 0.83);
               k = 1.0F - u * u * (3.0F - 2.0F * u);
            }

            return 1.0F - this.punchAmount * k;
         } else {
            return 1.0F;
         }
      }
   }
}
