package com.poppo.wifiVisuals.client.core.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class SmoothEating {
   private static final int HOLD = 7;
   private static final int OFFSET = 8;
   private static Hand hand = Hand.field_5808;
   private static boolean eating;
   private static boolean carriedOn;
   private static int sinceEnd = 1000;

   private SmoothEating() {
   }

   public static void tick(PlayerEntity p) {
      boolean now = p.isUsingItem() && consumable(p.getActiveItem());
      if (now) {
         if (!eating) {
            carriedOn = sinceEnd <= 7;
         }

         hand = p.getActiveHand();
         sinceEnd = 0;
      } else if (sinceEnd < 1000) {
         sinceEnd++;
      }

      eating = now;
   }

   public static boolean holding(PlayerEntity p) {
      return !p.isUsingItem() && sinceEnd <= 7 && MinecraftClient.getInstance().options.useKey.isPressed() && consumable(p.getStackInHand(hand));
   }

   public static Hand hand() {
      return hand;
   }

   public static int useTimeLeft(PlayerEntity p, int real) {
      if (!p.isUsingItem()) {
         return holding(p) ? -8 - sinceEnd : real;
      } else {
         return carriedOn ? real - 8 : real;
      }
   }

   public static boolean onlyEaten(ItemStack from, ItemStack to) {
      return from != to && consumable(from) && !to.isEmpty() && ItemStack.areItemsAndComponentsEqual(from, to);
   }

   private static boolean consumable(ItemStack s) {
      if (s != null && !s.isEmpty()) {
         String a = s.getUseAction().name();
         return a.equals("EAT") || a.equals("DRINK");
      } else {
         return false;
      }
   }
}
