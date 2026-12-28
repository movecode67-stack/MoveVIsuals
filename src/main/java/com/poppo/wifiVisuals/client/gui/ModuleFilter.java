package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Lang;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
enum ModuleFilter {
   ALL("all"),
   ENABLED("on"),
   FAVORITED("favorite");

   private final String id;

   ModuleFilter(String id) {
      this.id = id;
   }

   String label() {
      return Lang.get("wifi.ui.filter_" + this.id);
   }

   boolean accepts(Module module) {
      return switch (this) {
         case ALL -> true;
         case ENABLED -> module.isEnabled();
         case FAVORITED -> module.isFavorite();
      };
   }
}
