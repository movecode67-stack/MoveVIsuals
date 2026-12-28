package com.poppo.wifiVisuals.client.core.config;

import com.google.gson.JsonObject;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class StartConfig {
   public final String id;
   private final JsonObject modules;
   public final JsonObject server;

   StartConfig(String id, JsonObject modules, JsonObject server) {
      this.id = id;
      this.modules = modules;
      this.server = server;
   }

   JsonObject modules() {
      return this.modules.deepCopy();
   }
}
