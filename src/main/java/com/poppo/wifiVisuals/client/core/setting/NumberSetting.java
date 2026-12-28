package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class NumberSetting extends Setting<Double> {
   public final double min;
   public final double max;
   public final double step;
   private String unit = "";

   public NumberSetting(String id, double defaultValue, double min, double max, double step) {
      super(id, defaultValue);
      this.min = min;
      this.max = max;
      this.step = step;
   }

   public NumberSetting unit(String unit) {
      this.unit = unit;
      return this;
   }

   public String unit() {
      return this.unit;
   }

   public float f() {
      return this.value.floatValue();
   }

   public int i() {
      return (int)Math.round(this.value);
   }

   public double d() {
      return this.value;
   }

   public double normalized() {
      return (this.value - this.min) / (this.max - this.min);
   }

   public void setNormalized(double t) {
      this.set(this.min + Math.max(0.0, Math.min(1.0, t)) * (this.max - this.min));
   }

   protected Double sanitize(Double v) {
      if (v != null && !v.isNaN()) {
         double clamped = Math.max(this.min, Math.min(this.max, v));
         if (this.step > 0.0) {
            clamped = Math.round((clamped - this.min) / this.step) * this.step + this.min;
            clamped = Math.max(this.min, Math.min(this.max, clamped));
         }

         return Math.round(clamped * 1000000.0) / 1000000.0;
      } else {
         return this.defaultValue;
      }
   }

   public String format() {
      double v = this.value;
      String s;
      if (this.step >= 1.0) {
         s = String.valueOf(Math.round(v));
      } else if (this.step >= 0.1) {
         s = String.format(Locale.ROOT, "%.1f", new Object[]{v});
      } else {
         s = String.format(Locale.ROOT, "%.2f", new Object[]{v});
      }

      return this.unit.isEmpty() ? s : s + this.unit;
   }

   @Override
   public JsonElement toJson() {
      return new JsonPrimitive((Number)this.value);
   }

   @Override
   public void fromJson(JsonElement element) {
      if (element != null && element.isJsonPrimitive()) {
         this.value = this.sanitize(element.getAsDouble());
      }
   }
}
