package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;
import net.minecraft.entity.EntityPose;

@Environment(EnvType.CLIENT)
public final class HatRig {
   private static final double HEAD = 0.46875;

   private HatRig() {
   }

   public static void draw(PlayerEntity p, float tickDelta, Vec3d cam, HatDesign design, int color, int trim, boolean overHelmet, boolean animated) {
      if (!Emotes.doing(p)) {
         if (!p.isInvisible() && !p.isSpectator() && p.isAlive() && !p.isSleeping()) {
            double scale = p.getScale();
            Vec3d feet = p.getLerpedPos(tickDelta);
            Vec3d neck;
            Vec3d up;
            Vec3d fwd;
            Vec3d right;
            if (!Mc.isGliding(p) && p.getPose() != EntityPose.field_18079) {
               float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastHeadYaw(p), p.headYaw));
               float pitch = (float)Math.toRadians(p.getPitch(tickDelta));
               double sy = Math.sin(yaw);
               double cy = Math.cos(yaw);
               double sp = Math.sin(pitch);
               double cp = Math.cos(pitch);
               fwd = new Vec3d(-sy * cp, -sp, cy * cp);
               up = new Vec3d(-sy * sp, cp, cy * sp);
               right = new Vec3d(-cy, 0.0, -sy);
               neck = feet.add(0.0, p.getEyeHeight(p.getPose()) - 0.22 * scale, 0.0);
            } else {
               float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(p), p.bodyYaw));
               Vec3d flat = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
               double tilt = Math.toRadians(90.0F + p.getPitch(tickDelta));
               up = new Vec3d(0.0, Math.cos(tilt), 0.0).add(flat.multiply(Math.sin(tilt)));
               fwd = flat.multiply(Math.cos(tilt)).subtract(0.0, Math.sin(tilt), 0.0);
               right = new Vec3d(-Math.cos(yaw), 0.0, -Math.sin(yaw));
               neck = feet.add(0.0, 0.3 * scale, 0.0).add(up.multiply(0.656 * scale));
            }

            boolean helmet = overHelmet && !p.getEquippedStack(EquipmentSlot.field_6169).isEmpty();
            double lift = 0.46875 + (helmet ? 0.07 : 0.03);
            double size = scale * (helmet ? 1.12 : 1.0);
            Vec3d base = neck.add(up.multiply(lift * scale));
            float light = MeshDraw.light(base);
            double time = Scene.preview()
               ? Scene.current().clockTime()
               : ((double)p.age + tickDelta) / 20.0 + (p.getUuid().hashCode() & 0xFF) * 0.0234375;
            design.model
               .draw(
                  base.subtract(cam),
                  right,
                  up,
                  fwd,
                  size,
                  color,
                  trim,
                  light,
                  light,
                  animated ? time : Double.NaN,
                  animated ? Mc.walkSwing(p, tickDelta) : 0.0F
               );
         }
      }
   }
}
