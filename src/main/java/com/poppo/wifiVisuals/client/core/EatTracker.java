package com.poppo.wifiVisuals.client.core;

import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class EatTracker {
   private static final long SAME_APPLE_MS = 1000L;
   private static final Map<Integer, EatTracker.Eater> EATERS = new HashMap();

   private EatTracker() {
   }

   public static EatTracker.Eater of(int entityId) {
      return (EatTracker.Eater)EATERS.get(entityId);
   }

   public static void tick() {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null && mc.player != null) {
         long now = System.currentTimeMillis();

         for (PlayerEntity pl : mc.world.getPlayers()) {
            if (pl == mc.player || !(pl.squaredDistanceTo(mc.player) > 16384.0)) {
               watch(pl, (EatTracker.Eater)EATERS.computeIfAbsent(pl.getId(), k -> new EatTracker.Eater()), now);
            }
         }

         EATERS.keySet().removeIf(id -> {
            Entity en = mc.world.getEntityById(id);
            return en == null || en.isRemoved();
         });
      } else {
         EATERS.clear();
      }
   }

   private static void watch(LivingEntity t, EatTracker.Eater ea, long now) {
      ItemStack active = t.isUsingItem() ? t.getActiveItem() : ItemStack.EMPTY;
      boolean using = !active.isEmpty();
      if (using && (!ea.using || active.getItem() != ea.useItem)) {
         ea.useItem = active.getItem();
         ea.useStart = now;
         ea.useFull = Math.max(1, active.getMaxUseTime(t)) * 50L;
         ea.god = active.isOf(Items.field_8367);
         ea.apple = ea.god || active.isOf(Items.field_8463);
         ea.hand = t.getActiveHand();
         ea.startCount = t.getStackInHand(ea.hand).getCount();
      }

      if (!using && ea.using) {
         ea.end = now;
      }

      ea.using = using;
      if (!using && ea.apple && ea.end > 0L && now - ea.end > 1200L) {
         if (ea.countedAt < ea.useStart && ea.end - ea.useStart >= ea.useFull - 300L) {
            ItemStack cur = t.getStackInHand(ea.hand);
            Item apple = ea.god ? Items.field_8367 : Items.field_8463;
            if (!cur.isOf(apple) || cur.getCount() < ea.startCount) {
               count(ea, ea.god, now);
            }
         }

         ea.apple = false;
      }
   }

   private static boolean eatingApple(EatTracker.Eater ea, long now) {
      return ea.apple && (ea.using || now - ea.end < 1500L);
   }

   private static void count(EatTracker.Eater ea, boolean god, long now) {
      if (now - ea.countedAt >= 1000L) {
         if (god) {
            ea.godApples++;
         } else {
            ea.gapples++;
         }

         ea.countedAt = now;
      }
   }

   public static void equipment(int entityId, EquipmentSlot slot, ItemStack before, ItemStack after) {
      if (slot == EquipmentSlot.field_6173 || slot == EquipmentSlot.field_6171) {
         EatTracker.Eater ea = (EatTracker.Eater)EATERS.get(entityId);
         if (ea != null && before != null && !before.isEmpty()) {
            boolean god = before.isOf(Items.field_8367);
            if (god || before.isOf(Items.field_8463)) {
               long now = System.currentTimeMillis();
               if (eatingApple(ea, now)) {
                  boolean smaller = after != null && after.isOf(before.getItem()) && after.getCount() < before.getCount();
                  boolean lastOne = (after == null || after.isEmpty()) && before.getCount() == 1;
                  if (smaller || lastOne) {
                     count(ea, god, now);
                  }
               }
            }
         }
      }
   }

   public static void burp(double x, double y, double z) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.world != null) {
         long now = System.currentTimeMillis();
         EatTracker.Eater best = null;
         double bestD = 6.25;

         for (PlayerEntity pl : mc.world.getPlayers()) {
            EatTracker.Eater ea = (EatTracker.Eater)EATERS.get(pl.getId());
            if (ea != null && eatingApple(ea, now)) {
               double d = pl.squaredDistanceTo(x, y, z);
               if (d < bestD) {
                  bestD = d;
                  best = ea;
               }
            }
         }

         if (best != null) {
            count(best, best.god, now);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Eater {
      public int gapples;
      public int godApples;
      public long countedAt;
      public Item useItem;
      public long useStart;
      public long useFull;
      public boolean using;
      boolean apple;
      boolean god;
      long end;
      Hand hand = Hand.field_5808;
      int startCount;
   }
}
