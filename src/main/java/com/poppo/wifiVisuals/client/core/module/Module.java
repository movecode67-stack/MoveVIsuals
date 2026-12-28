package com.poppo.wifiVisuals.client.core.module;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.hud.Notifications;
import com.poppo.wifiVisuals.client.license.License;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public abstract class Module {
   protected static final MinecraftClient mc = MinecraftClient.getInstance();
   public final String id;
   public final Category category;
   public final String icon;
   private final List<Setting<?>> settings = new ArrayList();
   private boolean enabled;
   private boolean favorite;
   private int key = -1;
   private boolean alwaysOn;
   private boolean hiddenInList;
   public final Anim listAnim = new Anim(0.0F, 10.0F);

   protected Module(String id, Category category, String icon) {
      this.id = id;
      this.category = category;
      this.icon = icon;
   }

   protected <S extends Setting<?>> S add(S setting) {
      setting.setOwner(this.id);
      this.settings.add(setting);
      return setting;
   }

   public List<Setting<?>> settings() {
      return Collections.unmodifiableList(this.settings);
   }

   public Setting<?> setting(String id) {
      for (Setting<?> s : this.settings) {
         if (s.id.equals(id)) {
            return s;
         }
      }

      return null;
   }

   public String displayName() {
      return Lang.get("wifi.module." + this.id);
   }

   public String description() {
      return Lang.get("wifi.module." + this.id + ".desc");
   }

   public boolean isEnabled0() {
      return this.enabled || this.alwaysOn;
   }

   public boolean isFavorite() {
      return this.favorite;
   }

   public void toggleFavorite() {
      this.favorite = !this.favorite;
      Wifi.markDirty();
   }

   public void loadFavorite(boolean favorite) {
      this.favorite = favorite;
   }

   public void toggle() {
      this.setEnabled(!this.enabled);
   }

   public void setEnabled(boolean value) {
      this.setEnabled(value, true);
   }

   public void setEnabled(boolean value, boolean notify) {
      if (!this.alwaysOn && this.enabled != value) {
         this.enabled = value;

         try {
            if (value) {
               this.onEnable();
            } else {
               this.onDisable();
            }
         } catch (RuntimeException e) {
            WifiVisualsClient.LOGGER.error("Module {} failed to {}", new Object[]{this.id, value ? "enable" : "disable", e});
         }

         if (notify) {
            Notifications.moduleToggled(this);
         }

         Wifi.markDirty();
      }
   }

   public void loadEnabled(boolean value) {
      this.enabled = value;
   }

   protected Module alwaysOn() {
      this.alwaysOn = true;
      this.enabled = true;
      return this;
   }

   public boolean isAlwaysOn() {
      return this.alwaysOn;
   }

   protected Module hiddenInList() {
      this.hiddenInList = true;
      return this;
   }

   public boolean isHiddenInList() {
      return this.hiddenInList || this.alwaysOn;
   }

   public int key() {
      return this.key;
   }

   public boolean bindable() {
      return !this.alwaysOn;
   }

   public String keyName() {
      return this.key() > 0 ? Keys.name(this.key()) : null;
   }

   public void setKey(int key) {
      this.key = key;
      Wifi.markDirty();
   }

   public void loadKey(int key) {
      this.key = key;
   }

   public String suffix() {
      return null;
   }

   public void onEnable() {
   }

   public void onDisable() {
   }

   public void onProfileChanged() {
   }

   public void onTick() {
   }

   public void renderBeforeTranslucent(float tickDelta) {
   }

   public void renderWorld(float tickDelta) {
   }

   public void renderAfterPost(float tickDelta) {
   }

   public void onAttack(Entity target) {
   }

   public Play preview() {
      return null;
   }

   protected static boolean inWorld() {
      return mc.player != null && mc.world != null;
   }

   public boolean isEnabled() {
      return License.gate(this.isEnabled0(), this.alwaysOn);
   }
}
