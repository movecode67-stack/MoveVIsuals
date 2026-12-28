package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class ActionSetting extends Setting<Void> {
   private final Runnable action;

   public ActionSetting(String id, Runnable action) {
      super(id, null);
      this.action = action;
   }

   public void run() {
      this.action.run();
   }

   @Override
   public JsonElement toJson() {
      return JsonNull.INSTANCE;
   }

   @Override
   public void fromJson(JsonElement ignored) {
   }
}
