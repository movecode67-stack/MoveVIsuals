package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class BoolSetting extends Setting<Boolean> {
   public BoolSetting(String id, boolean defaultValue) {
      super(id, defaultValue);
   }

   public boolean on() {
      return this.value;
   }

   public void toggle() {
      this.set(!this.value);
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.value);
   }

   @Override
   public void fromJson(JsonElement element) {
      if (element != null && element.isJsonPrimitive()) {
         this.value = element.getAsBoolean();
      }
   }
}
