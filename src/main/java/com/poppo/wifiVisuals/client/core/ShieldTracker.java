package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.compat.Mc;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class ShieldTracker {
   private static final Map<Integer, ShieldTracker.Pending> PENDING = new HashMap();
   private static final Map<Integer, long[]> DISABLED = new HashMap();

   private ShieldTracker() {
   }

   public static void onAttack(Entity target) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player != null && target instanceof LivingEntity le) {
         if (le.isBlocking()) {
            float secs = Mc.shieldDisableSeconds(mc.player);
            if (!(secs <= 0.0F)) {
               ShieldTracker.Pending p = new ShieldTracker.Pending();
               p.time = System.currentTimeMillis();
               p.seconds = secs;
               PENDING.put(target.getId(), p);
            }
         }
      }
   }

   public static void tick() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world == null) {
         clear();
      } else {
         long now = System.currentTimeMillis();
         Iterator<Entry<Integer, ShieldTracker.Pending>> it = PENDING.entrySet().iterator();

         while (it.hasNext()) {
            Entry<Integer, ShieldTracker.Pending> en = (Entry<Integer, ShieldTracker.Pending>)it.next();
            ShieldTracker.Pending p = (ShieldTracker.Pending)en.getValue();
            if (mc.world.getEntityById((Integer)en.getKey()) instanceof LivingEntity le) {
               if (!le.isBlocking() && !le.isUsingItem()) {
                  DISABLED.put((Integer)en.getKey(), new long[]{p.time, p.time + (long)(p.seconds * 1000.0F)});
                  it.remove();
               } else if (now - p.time > 600L) {
                  it.remove();
               }
            } else {
               it.remove();
            }
         }

         DISABLED.entrySet().removeIf(enx -> now > ((long[])enx.getValue())[1]);
      }
   }

   public static void clear() {
      PENDING.clear();
      DISABLED.clear();
   }

   public static float disabledLeft(Entity e) {
      long[] d = (long[])DISABLED.get(e.getId());
      return d == null ? 0.0F : Math.max(0.0F, (float)(d[1] - System.currentTimeMillis()) / 1000.0F);
   }

   public static float disabledFraction(Entity e) {
      long[] d = (long[])DISABLED.get(e.getId());
      if (d == null) {
         return 0.0F;
      }

      long now = System.currentTimeMillis();
      return Math.max(0.0F, Math.min(1.0F, (float)(d[1] - now) / (float)Math.max(1L, d[1] - d[0])));
   }

   @Environment(EnvType.CLIENT)
   private static final class Pending {
      long time;
      float seconds;
   }
}
