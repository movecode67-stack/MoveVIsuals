package com.poppo.wifiVisuals.client.core.setting;

import com.google.gson.JsonElement;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.util.Lang;
import java.util.function.BooleanSupplier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public abstract class Setting<T> {
   public final String id;
   protected final T defaultValue;
   protected T value;
   private BooleanSupplier visibility = () -> true;
   private String ownerId = "";
   private String section;

   protected Setting(String id, T defaultValue) {
      this.id = id;
      this.defaultValue = defaultValue;
      this.value = defaultValue;
   }

   public T get() {
      return this.value;
   }

   public void set(T value) {
      T old = this.value;
      this.value = this.sanitize(value);
      if (old == null || !old.equals(this.value)) {
         Wifi.markDirty();
      }
   }

   public T swapRaw(T v) {
      T old = this.value;
      this.value = v;
      return old;
   }

   public void reset() {
      this.set(this.defaultValue);
   }

   public T getDefault() {
      return this.defaultValue;
   }

   protected T sanitize(T value) {
      return value;
   }

   public <S extends Setting<T>> S visibleIf(BooleanSupplier supplier) {
      this.visibility = supplier;
      return (S)this;
   }

   public <S extends Setting<T>> S section(String sectionKey) {
      this.section = sectionKey;
      return (S)this;
   }

   public String section() {
      return this.section;
   }

   public boolean isVisible() {
      return this.visibility.getAsBoolean();
   }

   public void setOwner(String ownerId) {
      this.ownerId = ownerId;
   }

   public String translationKey() {
      return "wifi.module." + this.ownerId + "." + this.id;
   }

   public String displayName() {
      String key = this.translationKey();
      return Lang.has(key) ? Lang.get(key) : Lang.get("wifi.setting." + this.id);
   }

   public String tooltip() {
      String key = this.translationKey() + ".desc";
      if (Lang.has(key)) {
         return Lang.get(key);
      }

      String generic = "wifi.setting." + this.id + ".desc";
      return Lang.has(generic) ? Lang.get(generic) : null;
   }

   public abstract JsonElement toJson();

   public abstract void fromJson(JsonElement var1);
}
