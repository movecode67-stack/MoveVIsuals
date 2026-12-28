package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.core.config.ConfigManager;
import com.poppo.wifiVisuals.client.core.config.ConfigProfiles;
import com.poppo.wifiVisuals.client.core.module.ModuleManager;
import com.poppo.wifiVisuals.client.hud.HudManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class Wifi {
   private static ModuleManager modules;
   private static ConfigManager config;
   private static volatile boolean dirty;
   private static long dirtySince;
   private static boolean initialised;

   private Wifi() {
   }

   public static void init() {
      modules = new ModuleManager();
      modules.registerAll();
      config = new ConfigManager(modules);
      config.load(modules);
      initialised = true;
      dirty = false;
      Events.register();
      HudManager.register();
   }

   public static ModuleManager modules() {
      return modules;
   }

   public static ConfigProfiles profiles() {
      return config.profiles();
   }

   static void finishConfigMigration() {
      config.finishMigration(modules);
   }

   public static boolean menuHintPending() {
      return initialised && config.menuHintPending();
   }

   public static void menuHintDone() {
      if (initialised) {
         config.menuHintDone();
      }
   }

   public static boolean startPickPending() {
      return initialised && config.startPickPending();
   }

   public static void startPickDone() {
      if (initialised) {
         config.startPickDone();
      }
   }

   public static void markDirty() {
      if (initialised) {
         if (!dirty) {
            dirtySince = Util.getMeasuringTimeMs();
         }

         dirty = true;
      }
   }

   public static void autosave() {
      if (dirty && Util.getMeasuringTimeMs() - dirtySince > 1500L) {
         saveNow();
      }
   }

   public static void saveNow() {
      if (initialised) {
         if (config.save(modules)) {
            dirty = false;
         } else {
            dirtySince = Util.getMeasuringTimeMs();
         }
      }
   }
}
