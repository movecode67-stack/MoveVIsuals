package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
record TrailAfterimage(KillShowcase.Puppet model, Identifier texture, Vec3d feet, float height, double born, double distance) {
   static TrailAfterimage capture(PlayerEntity player, Vec3d feet, float delta, double now, double distance, boolean preview) {
      Identifier texture = Mc.skinTexture(player);
      if (texture == null) {
         return null;
      }

      KillShowcase.Puppet model = new KillShowcase.Puppet(Mc.slimSkin(player));
      float yaw = MathHelper.lerpAngleDegrees(delta, Mc.lastBodyYaw(player), player.bodyYaw);
      Vec3d forward = Vec3d.fromPolar(0.0F, yaw);
      Vec3d right = new Vec3d(forward.z, 0.0, -forward.x);
      float height = player.getScale() * 1.8F;
      float swing = preview ? (float)Math.cos(distance * 5.3) * 0.72F : Mc.walkSwing(player, delta);
      model.pitch[2] = -swing * 0.93F;
      model.pitch[3] = swing * 0.93F;
      model.pitch[4] = swing * 1.3F;
      model.pitch[5] = -swing * 1.3F;
      model.roll[2] = -0.06F;
      model.roll[3] = 0.06F;
      model.yaw[0] = (float)Math.toRadians(-MathHelper.wrapDegrees(player.getHeadYaw() - yaw));
      model.pitch[0] = (float)Math.toRadians(-player.getPitch(delta));
      double lift = 0.0;
      if (player.isInSneakingPose()) {
         model.rootPitch = -0.23F;
         model.pitch[4] = model.pitch[4] + 0.18F;
         model.pitch[5] = model.pitch[5] + 0.18F;
         height *= 0.88F;
      }

      model.place(feet, right, forward, height / 32.0F, lift);
      if (player.isOnGround()) {
         lift = feet.y - model.lowestY();
         model.place(feet, right, forward, height / 32.0F, lift);
      }

      return new TrailAfterimage(model, texture, feet, height, now, distance);
   }

   void draw(Shapes.Ctx ctx, double now, double life, int color) {
      double age = Math.clamp((now - this.born) / life, 0.0, 1.0);
      float decay = (float)Math.pow(1.0 - age, 1.55);
      if (!(decay < 0.013F)) {
         this.model.look(decay * 0.6F, -1.0E9, decay * 0.3F, 0.0F, Colors.mixWhite(color, 0.64F));
         this.model.glowColor(color);
         this.model.glowBand(this.feet.y + this.height * (0.2 + 0.72 * age), 0.12F, decay * 0.74F);
         VertexConsumer skin = ctx.blocks(Mc.skinLayer(this.texture));
         VertexConsumer glow = decay >= 0.16F ? ctx.blocks(Mc.skinGlowLayer(this.texture)) : null;
         this.model.draw(skin, glow, ctx.cam);
      }
   }
}
