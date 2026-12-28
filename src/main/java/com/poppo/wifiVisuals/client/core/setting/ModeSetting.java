package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ModeSetting extends Setting<String> {
   public final List<String> modes;

   public ModeSetting(String id, String defaultValue, String... modes) {
      super(id, defaultValue);
      this.modes = List.of(modes);
   }

   protected ModeSetting(String id, String defaultValue, List<String> modes) {
      super(id, defaultValue);
      this.modes = modes;
   }

   public boolean is(String mode) {
      return this.value.equals(mode);
   }

   public int index() {
      return Math.max(0, this.modes.indexOf(this.value));
   }

   public void cycle(int dir) {
      int i = Math.floorMod(this.index() + dir, this.modes.size());
      this.set((String)this.modes.get(i));
   }

   public String modeName(String mode) {
      return Lang.get("wifi.mode." + mode);
   }

   protected String sanitize(String v) {
      return this.modes.contains(v) ? v : this.defaultValue;
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive(this.value);
   }

   @Override
   public void fromJson(JsonElement element) {
      if (element != null && element.isJsonPrimitive()) {
         this.value = this.sanitize(element.getAsString());
      }
   }
}
