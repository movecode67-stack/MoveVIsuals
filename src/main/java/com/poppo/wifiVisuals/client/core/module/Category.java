package com.poppo.wifiVisuals.client.core.module;

import com.poppo.wifiVisuals.client.core.util.Lang;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum Category {
   AMBIENCE("ambience", "cat_ambience"),
   WORLD("world", "cat_world"),
   ENTITY("entity", "cat_entity"),
   HUD("hud", "cat_hud"),
   CAMERA("camera", "cat_camera"),
   CLIENT("client", "cat_client");

   public final String id;
   public final String icon;

   Category(String id, String icon) {
      this.id = id;
      this.icon = icon;
   }

   public String displayName() {
      return Lang.get("wifi.category." + this.id);
   }

   public String description() {
      return Lang.get("wifi.category." + this.id + ".desc");
   }
}
