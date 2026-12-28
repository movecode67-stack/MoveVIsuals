package com.poppo.wifiVisuals.client.cosmetics;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class OldWardrobe {
   private static final String[] MORE_WINGS = new String[]{
      "feniks_90", "gaj_90", "imp_90", "luna_90", "mglawica_90", "morfo_90", "pasieka_90", "sakura_90", "serafin_90", "szron_90", "wirnik_90", "zar_90"
   };
   private static final String[] AURAS = new String[]{"pyl_burza", "pyl_kosmos", "pyl_plomien", "pyl_sakura", "pyl_solaris", "pyl_zamiec"};
   private static final String[] SLIPPERS = new String[]{"kapcie_kaczki", "kapcie_kroliki", "kapcie_rekiny"};
   private static final String[] GLOVES = new String[]{"rekawice_bokserskie", "rekawice_kocie", "rekawice_magma"};
   private static final String[] PETS = new String[]{"pet_aksolotl", "pet_kotek", "pet_lisek", "pet_pingwin", "pet_smok", "pet_zabka"};
   private static final String[] HATS = new String[]{
      "czapka_aksolotl", "czapka_kot", "czapka_lotnik", "czapka_mag", "czapka_muchomor", "czapka_zabka", "korona_krolewska", "korona_lodowa", "korona_otchlan"
   };
   private static final String[] BALLOONS = new String[]{"balon_amorek", "balon_duszek", "balon_mis", "balon_orbita", "balon_pszczolka", "balon_smoczek"};
   public static final int WING_COUNT = 6 + MORE_WINGS.length;
   static final int HAT_COUNT = HatDesign.count() + HATS.length;
   static final int BALLOON_COUNT = BalloonDesign.count() + BALLOONS.length;
   static final Costume[] WINGS = new Costume[MORE_WINGS.length];

   private OldWardrobe() {
   }

   private static String inWardrobe(String wings) {
      return switch (wings) {
         case "gaj_90", "serafin_90", "szron_90", "wirnik_90", "zar_90" -> wings.substring(0, wings.length() - 3);
         default -> null;
      };
   }

   public static String[] wingStyles() {
      List<String> out = new ArrayList(List.of("wing_solar_seraph", "wing_voidwyrm", "wing_aurora_manta", "wing_ember_phoenix", "wing_orrery", "wing_alloy"));

      for (String id : MORE_WINGS) {
         if (inWardrobe(id) == null) {
            out.add(id);
         }
      }

      return (String[])out.toArray(String[]::new);
   }

   public static int wingNumber(String style, int index) {
      int more = Arrays.asList(MORE_WINGS).indexOf(style);
      return more < 0 ? index : 6 + more;
   }

   public static Map<String, String> outfit(Look look) {
      if (look == null) {
         return Map.of();
      }

      Map<String, String> out = new LinkedHashMap();
      int wings = look.wings() - 6;
      if (wings >= 0 && inWardrobe(MORE_WINGS[wings]) != null) {
         out.put("skrzydla", inWardrobe(MORE_WINGS[wings]));
      }

      if (look.hat() != 0 && look.hatModel() >= HatDesign.count()) {
         out.put("glowa", HATS[look.hatModel() - HatDesign.count()]);
      }

      if (look.balloon() && look.balloonModel() >= BalloonDesign.count()) {
         out.put("balonik", BALLOONS[look.balloonModel() - BalloonDesign.count()]);
      }

      if (look.aura() > 0) {
         out.put("aura", AURAS[look.aura() - 1]);
      }

      if (look.slippers() > 0) {
         out.put("kapcie", SLIPPERS[look.slippers() - 1]);
      }

      if (look.gloves() > 0) {
         out.put("rekawice", GLOVES[look.gloves() - 1]);
      }

      if (look.pet() > 0) {
         out.put("pet", PETS[look.pet() - 1]);
      }

      return out.isEmpty() ? Map.of() : out;
   }

   public static Look rest(Look look) {
      if (look == null) {
         return null;
      }

      int wings = look.wings() - 6;
      boolean hat = look.hat() != 0 && look.hatModel() < HatDesign.count();
      boolean balloon = look.balloon() && look.balloonModel() < BalloonDesign.count();
      Look out = new Look(
         wings >= 0 && inWardrobe(MORE_WINGS[wings]) != null ? -1 : look.wings(),
         look.wingBody(),
         look.wingAccent(),
         hat ? look.hat() : 0,
         look.hatFelt(),
         look.hatBand(),
         balloon,
         look.balloonColor(),
         hat ? look.hatModel() : 0,
         balloon ? look.balloonModel() : 0,
         0,
         0,
         0,
         0
      );
      return out.empty() ? null : out;
   }

   public static Map<String, String> takeFrom(JsonObject modules) {
      Map<String, String> out = new LinkedHashMap();
      if (modules.get("wings") instanceof JsonObject wings && wings.get("settings") instanceof JsonObject s) {
         String style = text(s, "style");
         String now = style == null ? null : inWardrobe(style);
         if (now != null) {
            if (on(wings, "enabled")) {
               out.put("skrzydla", now);
               wings.addProperty("enabled", false);
            }

            s.remove("style");
         }
      }

      if (modules.get("cosmetics") instanceof JsonObject module && module.get("settings") instanceof JsonObject s) {
         style(s, "hat", "hat_style", HATS, "glowa", out);
         style(s, "balloon", "balloon_style", BALLOONS, "balonik", out);
         style(s, "aura", "aura_style", AURAS, "aura", out);
         style(s, "slippers", "slippers_style", SLIPPERS, "kapcie", out);
         style(s, "gloves", "gloves_style", GLOVES, "rekawice", out);
         style(s, "pet", "pet_style", PETS, "pet", out);
      }

      return out;
   }

   private static void style(JsonObject s, String on, String style, String[] known, String slot, Map<String, String> out) {
      String id = text(s, style);
      if (id != null && Arrays.asList(known).contains(id)) {
         if (on(s, on)) {
            out.put(slot, id);
            s.addProperty(on, false);
         }

         s.remove(style);
      }
   }

   private static boolean on(JsonObject o, String key) {
      return o.get(key) instanceof JsonPrimitive p && p.isBoolean() && p.getAsBoolean();
   }

   private static String text(JsonObject o, String key) {
      return o.get(key) instanceof JsonPrimitive p && p.isString() ? p.getAsString() : null;
   }

   static {
      for (int i = 0; i < WINGS.length; i++) {
         if (inWardrobe(MORE_WINGS[i]) == null) {
            WINGS[i] = new Costume(MORE_WINGS[i], true);
         }
      }
   }
}
