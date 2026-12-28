package com.poppo.wifiVisuals.client.core.setting;

import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class KillSoundSetting extends ModeSetting {
   private static final String FILE = "file:";
   private static final List<String> BUILT_IN = List.of(
      new String[]{
         "vine_boom",
         "stationary",
         "knife",
         "fortnite",
         "announcer",
         "shocked",
         "bone_crack",
         "gunshot",
         "enrique",
         "scream",
         "undertale",
         "confirm",
         "impact",
         "orb",
         "crit",
         "gong",
         "anvil",
         "coins",
         "levelup",
         "laser",
         "bassdrop",
         "shine",
         "boom",
         "bell",
         "thunder",
         "shatter",
         "ascend",
         "ko",
         "glitch",
         "firework",
         "magic",
         "void",
         "slash",
         "smite",
         "seraph",
         "crystal",
         "assassin",
         "none"
      }
   );
   private List<String> uploaded = List.of();

   public KillSoundSetting() {
      super("sound", "auto", new ArrayList());
      this.populate();
      this.section("wifi.section.sound");
   }

   public void refresh() {
      List<String> files = CustomSounds.files();
      if (!this.uploaded.equals(files)) {
         this.uploaded = files;
         this.populate();
      }
   }

   private void populate() {
      this.modes.clear();
      this.modes.add("auto");

      for (String file : this.uploaded) {
         this.modes.add("file:" + file);
      }

      this.modes.addAll(BUILT_IN);
   }

   public String availableChoice() {
      String choice = this.get();
      if (!choice.startsWith("file:")) {
         return choice;
      }

      this.refresh();
      return this.modes.contains(choice) ? choice : "auto";
   }

   public static String fileName(String choice) {
      if (choice != null && choice.startsWith("file:")) {
         String name = choice.substring("file:".length());
         if (name.indexOf(47) < 0 && name.indexOf(92) < 0 && name.indexOf(58) < 0 && name.indexOf(0) < 0) {
            String lower = name.toLowerCase(Locale.ROOT);
            return name.length() <= 4 || !lower.endsWith(".ogg") && !lower.endsWith(".wav") ? null : name;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @Override
   public String modeName(String choice) {
      String file = fileName(choice);
      return file == null ? super.modeName(choice) : file.substring(0, file.length() - 4);
   }

   @Override
   protected String sanitize(String choice) {
      return fileName(choice) == null ? super.sanitize(choice) : choice;
   }
}
