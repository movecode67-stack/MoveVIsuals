package com.poppo.wifiVisuals.client.core;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.BlockPos;

@Environment(EnvType.CLIENT)
public final class BreakTracker {
   private static final Map<Integer, BreakTracker.Info> BREAKING = new HashMap();

   private BreakTracker() {
   }

   public static void update(int entityId, BlockPos pos, int progress) {
      long now = System.currentTimeMillis();
      if (progress >= 0 && progress < 10) {
         BreakTracker.Info old = (BreakTracker.Info)BREAKING.get(entityId);
         long since = now;
         float ms = -1.0F;
         if (old != null && old.pos().equals(pos)) {
            if (progress == old.stage()) {
               since = old.since();
               ms = old.msPerStage();
            } else if (progress > old.stage()) {
               float step = (float)(now - old.since()) / (progress - old.stage());
               ms = old.msPerStage() > 0.0F ? old.msPerStage() * 0.4F + step * 0.6F : step;
            }
         }

         BREAKING.put(entityId, new BreakTracker.Info(pos.toImmutable(), progress, since, ms, now));
      } else {
         BREAKING.remove(entityId);
      }
   }

   public static BreakTracker.Info of(int entityId) {
      BreakTracker.Info i = (BreakTracker.Info)BREAKING.get(entityId);
      if (i == null) {
         return null;
      } else {
         long timeout = i.msPerStage() > 0.0F ? (long)Math.max(1500.0F, i.msPerStage() * 3.0F) : 4000L;
         if (System.currentTimeMillis() - i.seen() > timeout) {
            BREAKING.remove(entityId);
            return null;
         } else {
            return i;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public record Info(BlockPos pos, int stage, long since, float msPerStage, long seen) {
      public float progress(long now) {
         float frac = this.msPerStage > 0.0F ? Math.min(0.95F, (float)(now - this.since) / this.msPerStage) : 0.0F;
         return Math.max(0.0F, Math.min(1.0F, (this.stage + frac) / 10.0F));
      }

      public float secondsLeft(long now) {
         if (this.msPerStage <= 0.0F) {
            return -1.0F;
         }

         float frac = Math.min(0.95F, (float)(now - this.since) / this.msPerStage);
         return Math.max(0.0F, (10.0F - this.stage - frac) * this.msPerStage / 1000.0F);
      }
   }
}
