package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.entity.BlockbenchEffectModel;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
enum HatMotion {
   GUARD_L,
   GUARD_R,
   RUBY,
   GLEAM,
   EAR_L,
   EAR_R,
   BELL_L,
   BELL_R,
   PENDANT,
   DROP_L,
   DROP_R,
   NORTH_STAR,
   STAR_A,
   STAR_B,
   STAR_C,
   STAR_D,
   PLUME,
   TAIL_A,
   TAIL_B,
   EYES,
   FIN_L,
   FIN_R,
   ICE,
   NEEDLE,
   QUILLS,
   MONARCH_L,
   MONARCH_R,
   IVY_L,
   IVY_R,
   FROG_EYES,
   PAW_L,
   PAW_R,
   LILY,
   GLASS,
   WING_L,
   WING_R,
   POMPOM,
   BRAID_L,
   BRAID_R,
   SPARK_A,
   SPARK_B,
   SPARK_C,
   SPARK_D,
   MOON,
   GLOBE,
   PETAL_L,
   PETAL_R,
   SCARF,
   FRINGE_L,
   FRINGE_R,
   CANDLE,
   GOLD_A,
   GOLD_B,
   GOLD_C,
   GOLD_D;

   static HatMotion.Rig bind(BlockbenchEffectModel model) {
      List<HatMotion.Joint> joints = new ArrayList();
      model.parts().forEach((name, part) -> {
         int dot = name.indexOf(46);
         if (dot > 0) {
            joints.add(new HatMotion.Joint(part, HatMotion.Material.valueOf(name.substring(0, dot)), valueOf(name.substring(dot + 1))));
         }
      });
      return joints.isEmpty() ? null : new HatMotion.Rig((HatMotion.Joint[])joints.toArray(HatMotion.Joint[]::new));
   }

   private static float wave(double phase) {
      return (float)Math.sin(phase * (Math.PI * 2));
   }

   private static float pulse(double seconds, double period, double centre, double radius) {
      double offset = Math.IEEEremainder(seconds - centre, period);
      return Math.abs(offset) >= radius ? 0.0F : (float)(0.5 + 0.5 * Math.cos(Math.PI * offset / radius));
   }

   private int animate(Matrix4f pose, double t, float step, int tint) {
      switch (this) {
         case GUARD_L:
         case GUARD_R: {
            float side = this == GUARD_L ? -1.0F : 1.0F;
            pose.rotateZ(side * (0.075F + 0.073F * wave(t / 2.0) + 0.08F * Math.abs(step))).rotateX(0.055F * wave(t / 1.5) + side * step * 0.15F);
            break;
         }
         case RUBY:
            tint = Colors.mixWhite(tint, 0.56F * pulse(t, 3.0, 0.85, 0.42));
            break;
         case GLEAM:
            float flash = pulse(t, 3.0, 0.85, 0.36);
            pose.translate(0.023F * wave((t - 0.85) / 3.0), 0.0F, 0.0F).scale(0.64F + 1.65F * flash);
            break;
         case EAR_L:
         case EAR_R: {
            int side = this == EAR_L ? -1 : 1;
            double u = t - (side == 1 ? 0.24 : 0.0);
            float twitch = pulse(u, 3.0, 0.64, 0.25) - 0.42F * pulse(u, 3.0, 0.97, 0.19);
            pose.rotateZ(-side * (0.052F * wave(u / 2.0) + 0.32F * twitch)).rotateX(0.12F * twitch + step * 0.08F);
            break;
         }
         case BELL_L:
         case BELL_R: {
            float side = this == BELL_L ? -1.0F : 1.0F;
            pose.rotateZ(side * (0.085F + 0.085F * wave(t / 1.5 + side * 0.09))).rotateX(0.12F * wave(t / 2.0 + side * 0.08) + 0.23F * step);
            break;
         }
         case PENDANT:
         case DROP_L:
         case DROP_R: {
            float side = this == PENDANT ? 0.0F : (this == DROP_L ? -1.0F : 1.0F);
            pose.rotateZ(0.31F * wave(t / 2.0 + side * 0.13) + step * 0.09F).rotateX(0.16F * wave(t / 1.5 + side * 0.16) + step * 0.19F);
            break;
         }
         case NORTH_STAR:
            pose.rotateZ((float)(t % 3.0 * (Math.PI * 2.0 / 3.0)));
            break;
         case STAR_A:
         case STAR_B:
         case STAR_C:
         case STAR_D: {
            double offset = (this.ordinal() - STAR_A.ordinal()) * 0.41;
            float sparkle = pulse(t, 2.0, offset, 0.52);
            pose.scale(0.58F + 0.76F * sparkle);
            tint = Colors.brightness(tint, 0.66F + 0.34F * sparkle);
            break;
         }
         case PLUME:
            pose.rotateZ(0.17F * wave(t / 2.0) + 0.052F * wave(t / 0.75) + 0.1F * step).rotateX(-0.09F + 0.075F * wave(t / 1.5) - 0.09F * Math.abs(step));
            break;
         case TAIL_A:
         case TAIL_B: {
            double u = t + (this == TAIL_A ? 0.19 : 0.0);
            pose.rotateX(0.19F * wave(u / 1.5) + 0.21F * Math.abs(step)).rotateZ(0.085F * wave(u / 2.0) + 0.07F * step);
            break;
         }
         case EYES: {
            float blink = pulse(t, 3.0, 1.35, 0.16) + pulse(t, 6.0, 4.77, 0.13);
            pose.scale(1.0F, 1.0F - 0.99F * blink, 1.0F);
            break;
         }
         case FIN_L:
         case FIN_R:
            float flare = pulse(t, 3.0, 1.75, 0.7);
            pose.rotateY((this == FIN_L ? 1 : -1) * (0.065F + 0.05F * wave(t / 2.0) + 0.23F * flare)).rotateX(0.085F * wave(t / 3.0) + 0.07F * step);
            break;
         case ICE:
            float breath = pulse(t, 3.0, 1.75, 0.8);
            pose.scale(1.0F + 0.18F * breath);
            tint = Colors.mixWhite(tint, breath * 0.78F);
            break;
         case NEEDLE:
            pose.rotateZ(0.65F * wave(t / 3.0) + 0.26F * wave(t / 1.5) + 0.14F * step);
            break;
         case QUILLS:
            pose.rotateZ(0.12F * wave(t / 2.0) + 0.05F * wave(t / 0.75) + 0.08F * step).rotateX(0.065F * wave(t / 1.5) - 0.07F * Math.abs(step));
            break;
         case MONARCH_L:
         case MONARCH_R: {
            float side = this == MONARCH_L ? -1.0F : 1.0F;
            float flutter = 0.5F + 0.5F * wave(t * 2.0);
            float lift = 0.44F + 0.48F * pulse(t, 3.0, 0.87, 0.94);
            pose.rotateY(-side * (0.13F + flutter * lift));
            break;
         }
         case IVY_L:
         case IVY_R: {
            float side = this == IVY_L ? -1.0F : 1.0F;
            pose.rotateZ(side * (0.09F + 0.09F * wave(t / 2.0 + side * 0.08))).rotateX(0.075F * wave(t / 3.0) + 0.17F * step);
            break;
         }
         case FROG_EYES: {
            float blink = pulse(t, 3.0, 1.08, 0.18) + pulse(t, 6.0, 4.48, 0.14);
            pose.scale(1.0F, 1.0F - 0.97F * blink, 1.0F);
            break;
         }
         case PAW_L:
         case PAW_R: {
            float side = this == PAW_L ? -1.0F : 1.0F;
            float kick = pulse(t, 3.0, side < 0.0F ? 0.65 : 2.15, 0.52);
            pose.rotateZ(side * (0.07F + 0.055F * wave(t / 1.5) + 0.39F * kick)).rotateX(-0.15F * kick + 0.19F * step * side);
            break;
         }
         case LILY:
            pose.rotateZ(0.17F * wave(t / 2.0)).rotateX(0.13F * wave(t / 1.5));
            break;
         case GLASS:
            pose.translate(0.033F * wave(t / 3.0), 0.0F, 0.0F);
            break;
         case WING_L:
         case WING_R: {
            float side = this == WING_L ? -1.0F : 1.0F;
            pose.rotateZ(side * (0.19F * wave(t / 1.5) + 0.26F * pulse(t, 3.0, 1.6, 0.43) + 0.13F * Math.abs(step)));
            break;
         }
         case POMPOM:
            pose.rotateZ(0.2F * wave(t / 2.0) + 0.13F * step).rotateX(0.12F * wave(t / 1.5)).translate(0.0F, 0.019F * wave(t) + 0.018F * Math.abs(step), 0.0F);
            break;
         case BRAID_L:
         case BRAID_R: {
            float side = this == BRAID_L ? -1.0F : 1.0F;
            pose.rotateZ(side * (0.1F + 0.1F * wave(t / 2.0 + side * 0.1))).rotateX(0.18F * wave(t / 1.5 + side * 0.08) + 0.27F * step);
            break;
         }
         case SPARK_A:
         case SPARK_B:
         case SPARK_C:
         case SPARK_D: {
            double offset = (this.ordinal() - SPARK_A.ordinal()) * 0.51;
            float gleam = pulse(t, 2.0, offset, 0.6);
            pose.scale(0.55F + 0.72F * gleam);
            tint = Colors.brightness(tint, 0.79F + 0.21F * gleam);
            break;
         }
         case MOON:
            pose.rotateY((float)(t % 6.0 * (Math.PI / 3)));
            break;
         case GLOBE:
            pose.rotateY((float)(t % 6.0 * (-Math.PI / 3)));
            break;
         case PETAL_L:
         case PETAL_R:
         case FRINGE_L:
         case FRINGE_R: {
            float side = this != PETAL_L && this != FRINGE_L ? 1.0F : -1.0F;
            pose.rotateZ(0.15F * wave(t / 2.0 + side * 0.12)).rotateX(0.1F * wave(t / 1.5 + side * 0.06));
            break;
         }
         case SCARF:
            pose.rotateZ(0.17F * wave(t / 2.0)).rotateX(-0.15F + 0.1F * wave(t / 1.5));
            break;
         case CANDLE:
            float flame = 0.5F + 0.36F * wave(t / 2.0) + 0.14F * wave(t / 0.75);
            pose.scale(0.94F + 0.12F * flame, 0.9F + 0.15F * flame, 1.0F);
            tint = Colors.mixWhite(tint, flame * 0.66F);
            break;
         case GOLD_A:
         case GOLD_B:
         case GOLD_C:
         case GOLD_D: {
            double offset = (this.ordinal() - GOLD_A.ordinal()) * 0.51;
            float gleam = pulse(t, 2.0, offset, 0.6);
            pose.scale(0.55F + 0.72F * gleam);
            tint = Colors.lerp(-3196, -1, gleam);
         }
      }

      return tint;
   }

   @Environment(EnvType.CLIENT)
   private record Joint(BlockbenchEffectModel.Part mesh, HatMotion.Material material, HatMotion action) {
   }

   @Environment(EnvType.CLIENT)
   private enum Material {
      body,
      trim,
      details;
   }

   @Environment(EnvType.CLIENT)
   static final class Rig {
      private final HatMotion.Joint[] joints;
      private final Matrix4f head = new Matrix4f();
      private final Matrix4f pose = new Matrix4f();

      private Rig(HatMotion.Joint[] joints) {
         this.joints = joints;
      }

      void draw(
         VertexConsumer out,
         Vec3d origin,
         Vec3d right,
         Vec3d up,
         Vec3d forward,
         float size,
         int body,
         int trim,
         int details,
         double seconds,
         float walk
      ) {
         this.head
            .set(
               (float)right.x,
               (float)right.y,
               (float)right.z,
               0.0F,
               (float)up.x,
               (float)up.y,
               (float)up.z,
               0.0F,
               (float)forward.x,
               (float)forward.y,
               (float)forward.z,
               0.0F,
               (float)origin.x,
               (float)origin.y,
               (float)origin.z,
               1.0F
            )
            .scale(size);

         for (HatMotion.Joint joint : this.joints) {
            int tint = switch (joint.material) {
               case body -> body;
               case trim -> trim;
               case details -> details;
            };
            this.pose.identity();
            if (Double.isFinite(seconds)) {
               tint = joint.action.animate(this.pose, seconds, walk, tint);
            }

            joint.mesh.drawPosed(out, this.head, this.pose, tint);
         }
      }
   }
}
