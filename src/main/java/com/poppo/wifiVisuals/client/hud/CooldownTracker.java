package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.mixin.CooldownEntryAccessor;
import com.poppo.wifiVisuals.client.mixin.ItemCooldownAccessor;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class CooldownTracker {
   private static final Map<Identifier, double[]> SEEN = new HashMap();
   private static WeakReference<PlayerEntity> owner = new WeakReference(null);
   private static List<CooldownTracker.Entry> snapshot = List.of();
   private static double sampledFrame = Double.NaN;

   private CooldownTracker() {
   }

   public static float secondsLeft(ItemCooldownManager manager, ItemStack stack, float tickDelta) {
      if (stack.isEmpty()) {
         return 0.0F;
      }

      ItemCooldownAccessor cooldowns = (ItemCooldownAccessor)manager;
      Map<?, ?> entries = cooldowns.wifi$getEntries();
      Object entry = entries.get(Mc.cooldownGroup(manager, stack));
      if (entry == null) {
         entry = entries.get(stack.getItem());
      }

      return entry instanceof CooldownEntryAccessor timer ? Math.max(0.0F, (timer.wifi$getEndTick() - cooldowns.wifi$getTick() - tickDelta) / 20.0F) : 0.0F;
   }

   public static List<CooldownTracker.Entry> active(float tickDelta) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (owner.get() != mc.player) {
         owner = new WeakReference(mc.player);
         sampledFrame = Double.NaN;
         SEEN.clear();
         snapshot = List.of();
      }

      if (mc.player == null) {
         return List.of();
      }

      double frame = Frame.time();
      if (frame == sampledFrame) {
         return snapshot;
      }

      List<CooldownTracker.Entry> out = new ArrayList();
      ItemCooldownManager cd = mc.player.getItemCooldownManager();
      PlayerInventory inv = mc.player.getInventory();
      Set<Identifier> groups = new HashSet();
      double now = System.nanoTime() * 1.0E-9;

      for (int i = 0; i < inv.size(); i++) {
         ItemStack s = inv.getStack(i);
         if (!s.isEmpty()) {
            Identifier g = Mc.cooldownGroup(cd, s);
            if (g != null && groups.add(g)) {
               float p = Mc.cooldownProgress(cd, s, tickDelta);
               if (p <= 0.0F) {
                  SEEN.remove(g);
               } else {
                  double[] seen = (double[])SEEN.get(g);
                  if (seen == null || p > seen[2] + 0.02) {
                     seen = new double[]{p, now, p};
                     SEEN.put(g, seen);
                  }

                  float remaining = -1.0F;
                  double gone = seen[0] - p;
                  double took = now - seen[1];
                  if (took > 0.15 && gone > 0.002) {
                     remaining = (float)(p * took / gone);
                  }

                  seen[2] = p;
                  out.add(new CooldownTracker.Entry(s, g, p, remaining));
               }
            }
         }
      }

      SEEN.keySet().retainAll(groups);
      out.sort((a, b) -> Float.compare(b.progress(), a.progress()));
      sampledFrame = frame;
      snapshot = List.copyOf(out);
      return snapshot;
   }

   public static String format(float seconds) {
      if (seconds < 0.0F || !Float.isFinite(seconds)) {
         return "";
      } else if (seconds >= 60.0F) {
         int total = (int)seconds;
         int remainder = total % 60;
         return total / 60 + ":" + (remainder < 10 ? "0" : "") + remainder + "s";
      } else {
         int tenths = Math.round(seconds * 10.0F);
         return tenths / 10 + "." + tenths % 10 + "s";
      }
   }

   @Environment(EnvType.CLIENT)
   public record Entry(ItemStack stack, Identifier group, float progress, float remaining) {
   }
}
