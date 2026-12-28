package com.poppo.wifiVisuals.client.core.util;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvent;

@Environment(EnvType.CLIENT)
public final class Sounds {
   private static final Map<String, SoundEvent> OWN = new HashMap();
   private static final Map<String, SoundEvent> VANILLA = new HashMap();
   private static boolean playingOwn;

   private Sounds() {
   }

   public static SoundEvent own(String key) {
      return (SoundEvent)OWN.computeIfAbsent(key, k -> SoundEvent.of(WifiVisualsClient.id(k)));
   }

   public static SoundEvent vanilla(String id) {
      return (SoundEvent)VANILLA.computeIfAbsent(id, k -> SoundEvent.of(Identifier.ofVanilla(k)));
   }

   public static void play(SoundEvent sound, float pitch, float volume) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (Scene.preview()) {
         if (Stage.muted()) {
            return;
         }

         volume *= 0.6F;
      }

      if (sound != null && !(volume <= 0.0F) && mc.getSoundManager() != null) {
         playingOwn = true;

         try {
            mc.getSoundManager().play(Mc.uiSound(sound, Math.max(0.5F, Math.min(2.0F, pitch)), volume));
         } finally {
            playingOwn = false;
         }
      }
   }

   public static void play(String ownKey, float pitch, float volume) {
      play(own(ownKey), pitch, volume);
   }

   public static void playLoud(String ownKey, float pitch, float volume) {
      if (!(volume <= 0.0F)) {
         int dot = ownKey.indexOf(46);
         Identifier file = dot > 0 ? WifiVisualsClient.id("sounds/" + ownKey.substring(0, dot) + "/" + ownKey.substring(dot + 1) + ".ogg") : null;
         if (file == null || !CustomSounds.playResource(file, Math.max(0.5F, Math.min(2.0F, pitch)), volume)) {
            play(ownKey, pitch, Math.min(1.0F, volume));
         }
      }
   }

   public static boolean playingOwn() {
      return playingOwn;
   }

   public static float semitones(float base, float semis) {
      float p = base * (float)Math.pow(2.0, semis / 12.0);

      while (p > 2.0F) {
         p *= 0.5F;
      }

      while (p < 0.5F) {
         p *= 2.0F;
      }

      return p;
   }
}
