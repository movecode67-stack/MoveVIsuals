package com.poppo.wifiVisuals.client.core;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.EntityHitResult;

@Environment(EnvType.CLIENT)
public final class Combat {
   private static LivingEntity target;
   private static long lastHit;
   private static int combo;
   private static boolean lastCrit;

   private Combat() {
   }

   public static void onAttack(Entity entity) {
      MinecraftClient mc = MinecraftClient.getInstance();
      long now = System.currentTimeMillis();
      boolean same = entity instanceof LivingEntity l && l == target && l.isAlive();
      combo = same && now - lastHit < 5000L ? combo + 1 : 1;
      lastCrit = mc.player != null && isCrit(mc.player);
      if (entity instanceof LivingEntity living) {
         target = living;
      }

      lastHit = now;
   }

   public static int combo() {
      return combo;
   }

   public static boolean lastWasCrit() {
      return lastCrit;
   }

   public static boolean isCrit(PlayerEntity p) {
      return p.fallDistance > 0.0F && !p.isOnGround() && !p.isClimbing() && !p.isTouchingWater() && !p.hasVehicle() && !p.isSprinting();
   }

   public static LivingEntity target(long keepMs, boolean includeCrosshair) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (target != null
         && (
            !target.isAlive() && target.deathTime > 18
               || target.isRemoved()
               || System.currentTimeMillis() - lastHit > keepMs
               || mc.world == null
               || target.getEntityWorld() != mc.world
         )) {
         target = null;
      }

      if (target != null) {
         return target;
      } else {
         return includeCrosshair && mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity l && l.isAlive() ? l : null;
      }
   }

   public static long lastHitTime() {
      return lastHit;
   }
}
