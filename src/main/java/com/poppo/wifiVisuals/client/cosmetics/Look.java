package com.poppo.wifiVisuals.client.cosmetics;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public record Look(
   int wings,
   int wingBody,
   int wingAccent,
   int hat,
   int hatFelt,
   int hatBand,
   boolean balloon,
   int balloonColor,
   int hatModel,
   int balloonModel,
   int aura,
   int slippers,
   int gloves,
   int pet
) {
   public static final int NO_WINGS = -1;
   public static final int NO_HAT = 0;
   public static final int HAT_REPLACE = 1;
   public static final int HAT_ADD = 2;
   public static final int MAX_LENGTH = 48;
   public static final Look NOTHING = new Look(-1, 0, 0, 0, 0, 0, false, 0, 0, 0, 0, 0, 0, 0);
   private static final Pattern MODELS = Pattern.compile("([1-9]?[0-9])([0-9]|:10)");
   private static final Pattern EXTRAS = Pattern.compile("x[0-6][0-3][0-3][0-6]");

   public boolean empty() {
      return this.wings == -1 && this.hat == 0 && !this.balloon && (this.aura | this.slippers | this.gloves | this.pet) == 0;
   }

   public String code() {
      StringBuilder out = new StringBuilder(40);
      if (this.wings >= 0 && this.wings < OldWardrobe.WING_COUNT) {
         out.append('w').append(Character.forDigit(this.wings, 36)).append(hex(this.wingBody)).append(hex(this.wingAccent));
      }

      if (this.hat == 1 || this.hat == 2) {
         if (out.length() > 0) {
            out.append(';');
         }

         out.append('h').append((char)(this.hat == 1 ? 'r' : 'a')).append(hex(this.hatFelt)).append(hex(this.hatBand));
      }

      if (this.balloon) {
         if (out.length() > 0) {
            out.append(';');
         }

         out.append('b').append(hex(this.balloonColor));
      }

      if ((this.aura | this.slippers | this.gloves | this.pet) != 0) {
         if (!out.isEmpty()) {
            out.append(';');
         }

         out.append('x').append(this.aura).append(this.slippers).append(this.gloves).append(this.pet);
      }

      return out.toString();
   }

   public String models() {
      int b = this.balloon ? this.balloonModel : 0;
      return Integer.toString(this.hat == 0 ? 0 : this.hatModel) + (b >= 10 ? ":" : "") + b;
   }

   public static Look parse(String code, String models) {
      if (code != null && !code.isEmpty() && code.length() <= 48) {
         int wings = -1;
         int wingBody = 0;
         int wingAccent = 0;
         int hat = 0;
         int felt = 0;
         int band = 0;
         int balloonColor = 0;
         boolean balloon = false;
         int aura = 0;
         int slippers = 0;
         int gloves = 0;
         int pet = 0;
         int last = -1;

         for (String part : code.split(";", -1)) {
            if (part.isEmpty()) {
               return null;
            }

            int kind = "whbx".indexOf(part.charAt(0));
            if (kind <= last) {
               return null;
            }

            last = kind;
            switch (kind) {
               case 0:
                  if (part.length() != 14) {
                     return null;
                  }

                  char style = part.charAt(1);
                  if ((style < '0' || style > '9') && (style < 'a' || style > 'h')) {
                     return null;
                  }

                  wings = Character.digit(style, 36);
                  if (wings >= OldWardrobe.WING_COUNT) {
                     return null;
                  }

                  wingBody = color(part, 2);
                  wingAccent = color(part, 8);
                  if (wingBody == 0 || wingAccent == 0) {
                     return null;
                  }
                  break;
               case 1:
                  if (part.length() != 14) {
                     return null;
                  }

                  char mode = part.charAt(1);
                  if (mode != 'r' && mode != 'a') {
                     return null;
                  }

                  hat = mode == 'r' ? 1 : 2;
                  felt = color(part, 2);
                  band = color(part, 8);
                  if (felt == 0 || band == 0) {
                     return null;
                  }
                  break;
               case 2:
                  if (part.length() != 7) {
                     return null;
                  }

                  balloon = true;
                  balloonColor = color(part, 1);
                  if (balloonColor == 0) {
                     return null;
                  }
                  break;
               case 3:
                  if (!EXTRAS.matcher(part).matches()) {
                     return null;
                  }

                  aura = part.charAt(1) - '0';
                  slippers = part.charAt(2) - '0';
                  gloves = part.charAt(3) - '0';
                  pet = part.charAt(4) - '0';
                  break;
               default:
                  return null;
            }
         }

         int hatModel = 0;
         int balloonModel = 0;
         Matcher pair = MODELS.matcher(models == null ? "" : models);
         if (pair.matches()) {
            int h = Integer.parseInt(pair.group(1));
            int b = pair.group(2).equals(":10") ? 10 : Integer.parseInt(pair.group(2));
            if (h < OldWardrobe.HAT_COUNT && b < OldWardrobe.BALLOON_COUNT) {
               hatModel = hat != 0 ? h : 0;
               balloonModel = balloon ? b : 0;
            }
         }

         Look look = new Look(wings, wingBody, wingAccent, hat, felt, band, balloon, balloonColor, hatModel, balloonModel, aura, slippers, gloves, pet);
         return look.empty() ? null : look;
      } else {
         return null;
      }
   }

   private static String hex(int color) {
      String digits = Integer.toHexString(color & 16777215);
      return "000000".substring(digits.length()) + digits;
   }

   private static int color(String text, int from) {
      int value = 0;

      for (int i = from; i < from + 6; i++) {
         char c = text.charAt(i);
         int digit = c >= '0' && c <= '9' ? c - '0' : (c >= 'a' && c <= 'f' ? c - 'a' + 10 : -1);
         if (digit < 0) {
            return 0;
         }

         value = value << 4 | digit;
      }

      return 0xFF000000 | value;
   }
}
