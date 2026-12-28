package com.poppo.wifiVisuals.client.core.util;

import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class Keys {
   private Keys() {
   }

   public static String name(int key) {
      if (key <= 0) {
         return "-";
      }

      switch (key) {
         case 32:
            return "Space";
         case 96:
            return "`";
         case 258:
            return "Tab";
         case 260:
            return "Ins";
         case 261:
            return "Del";
         case 262:
            return "→";
         case 263:
            return "←";
         case 264:
            return "↓";
         case 265:
            return "↑";
         case 266:
            return "PgUp";
         case 267:
            return "PgDn";
         case 268:
            return "Home";
         case 269:
            return "End";
         case 280:
            return "Caps";
         case 340:
            return "LShift";
         case 341:
            return "LCtrl";
         case 342:
            return "LAlt";
         case 344:
            return "RShift";
         case 345:
            return "RCtrl";
         case 346:
            return "RAlt";
         default:
            if (key >= 290 && key <= 314) {
               return "F" + (key - 290 + 1);
            } else if (key >= 320 && key <= 329) {
               return "Num" + (key - 320);
            } else {
               try {
                  String s = Type.field_1668.createFromCode(key).getLocalizedText().getString();
                  if (s.length() == 1) {
                     return s.toUpperCase(Locale.ROOT);
                  } else {
                     return s.length() > 8 ? s.substring(0, 8) : s;
                  }
               } catch (RuntimeException e) {
                  return "#" + key;
               }
            }
      }
   }
}
