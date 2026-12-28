package com.poppo.wifiVisuals.client.cosmetics;

import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum HatDesign {
   WAYFARER("hat_moon_witch", -1135262, -12003386),
   WILDFLOWERS("hat_sakura_straw", -7284891, -31318),
   FROG("hat_snow_fox", -7807371, -723010),
   AVIATOR("hat_sky_pilot", -2652599, -8393729),
   WINTER("hat_obsidian_crown", -703663, -3892),
   ROYAL("hat_royal_crown", -8348, -48800),
   SHOGUN("hat_shogun", -11184506, -46763),
   KITSUNE("hat_kitsune", -2585, -43151),
   ASTRAL("hat_moonveil", -7246876, -9699340),
   CORSAIR("hat_corsair", -10136713, -45983),
   FROST("hat_frost_dragon", -11155720, -4653063);

   private static final HatDesign[] ALL = values();
   public final String id;
   public final int body;
   public final int trim;
   final AccessoryModel model;

   HatDesign(String id, int body, int trim) {
      this.id = id;
      this.body = body;
      this.trim = trim;
      this.model = new AccessoryModel(id);
   }

   public static HatDesign at(int index) {
      return ALL[index];
   }

   public static int count() {
      return ALL.length;
   }

   public static String[] ids() {
      return (String[])Arrays.stream(ALL).map(design -> design.id).toArray(String[]::new);
   }

   public static void flush() {
      for (HatDesign design : ALL) {
         design.model.flush();
      }
   }
}
