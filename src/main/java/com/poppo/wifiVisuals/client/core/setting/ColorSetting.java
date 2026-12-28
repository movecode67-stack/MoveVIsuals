package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorSetting extends Setting<Integer> {
   private boolean followTheme;
   private final boolean defaultFollow;

   public ColorSetting(String id, int argb) {
      this(id, argb, false);
   }

   public ColorSetting(String id, int argb, boolean followTheme) {
      super(id, argb);
      this.followTheme = followTheme;
      this.defaultFollow = followTheme;
   }

   public int color(float t) {
      return this.followTheme ? Colors.withAlpha(Theme.accent(t), Colors.alpha(this.value)) : this.value;
   }

   public int color() {
      return this.color(0.0F);
   }

   public boolean followsTheme() {
      return this.followTheme;
   }

   public void setFollowTheme(boolean follow) {
      if (this.followTheme != follow) {
         this.followTheme = follow;
         Wifi.markDirty();
      }
   }

   @Override
   public void reset() {
      super.reset();
      this.setFollowTheme(this.defaultFollow);
   }

   @Override
   public JsonElement toJson() {
      JsonObject o = new JsonObject();
      o.add("argb", new JsonPrimitive(String.format("#%08X", new Object[]{this.value})));
      o.add("theme", new JsonPrimitive(this.followTheme));
      return o;
   }

   @Override
   public void fromJson(JsonElement element) {
      try {
         if (element != null && element.isJsonObject()) {
            JsonObject o = element.getAsJsonObject();
            if (o.has("argb")) {
               this.value = (int)Long.parseLong(o.get("argb").getAsString().replace("#", ""), 16);
            }

            if (o.has("theme")) {
               this.followTheme = o.get("theme").getAsBoolean();
            }
         } else if (element != null && element.isJsonPrimitive()) {
            this.value = (int)Long.parseLong(element.getAsString().replace("#", ""), 16);
         }
      } catch (RuntimeException var3) {
      }
   }
}
