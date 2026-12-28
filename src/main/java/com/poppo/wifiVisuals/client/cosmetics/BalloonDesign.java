package com.poppo.wifiVisuals.client.cosmetics;

import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum BalloonDesign {
   FOIL_STAR("balloon_foil_star", -8856, -20412, 0.96),
   RINGED_PLANET("balloon_ringed_planet", -12989697, -6786, 0.89),
   SAKURA_BLOOM("balloon_sakura_bloom", -14364, -7302, 0.94),
   CLOUD_BEAR("balloon_cloud_bear", -3624, -10105345, 0.93),
   FESTIVAL_LANTERN("balloon_festival_lantern", -48830, -17867, 0.95);

   private static final BalloonDesign[] ALL = values();
   public final String id;
   public final int body;
   public final int trim;
   final double height;
   final AccessoryModel model;

   BalloonDesign(String id, int body, int trim, double height) {
      this.id = id;
      this.body = body;
      this.trim = trim;
      this.height = height;
      this.model = new AccessoryModel(id);
   }

   public static BalloonDesign at(int index) {
      return ALL[index];
   }

   public static int count() {
      return ALL.length;
   }

   public static String[] ids() {
      return (String[])Arrays.stream(ALL).map(design -> design.id).toArray(String[]::new);
   }

   public static void flush() {
      for (BalloonDesign design : ALL) {
         design.model.flush();
      }
   }
}
