package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Keys;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public class ClickGuiModule extends Module {
   public static final int DEFAULT_KEY = 79;
   public static final KeyBinding OPEN_MENU = KeyBindingHelper.registerKeyBinding(Mc.keyBinding("key.move-visuals.open_menu", 79));
   public final ModeSetting style = this.add(new ModeSetting("style", "deck", "deck", "window"));
   public final BoolSetting aurora = this.add(new BoolSetting("aurora", true)).visibleIf(() -> this.style().is("deck"));
   public final NumberSetting scale = this.add(new NumberSetting("scale", 1.0, 0.7, 1.5, 0.05));
   public final BoolSetting blur = this.add(new BoolSetting("blur", true));
   public final BoolSetting dim = this.add(new BoolSetting("dim", true));
   public final BoolSetting sounds = this.add(new BoolSetting("sounds", true));
   public final NumberSetting animSpeed = this.add(new NumberSetting("anim_speed", 1.0, 0.4, 2.5, 0.1));
   public final BoolSetting tooltips = this.add(new BoolSetting("tooltips", true));
   public final BoolSetting directServerPreview = this.add(new BoolSetting("direct_server_preview", true));

   public ClickGuiModule() {
      super("click_gui", Category.CLIENT, "gear");
      this.alwaysOn();
   }

   @Override
   public boolean bindable() {
      return true;
   }

   @Override
   public int key() {
      Key bound = KeyBindingHelper.getBoundKeyOf(OPEN_MENU);
      return bound.getCategory() == Type.field_1668 ? bound.getCode() : -1;
   }

   @Override
   public String keyName() {
      if (OPEN_MENU.isUnbound()) {
         return null;
      }

      int key = this.key();
      return key > 0 ? Keys.name(key) : OPEN_MENU.getBoundKeyLocalizedText().getString();
   }

   @Override
   public void setKey(int key) {
      OPEN_MENU.setBoundKey(Type.field_1668.createFromCode(key > 0 ? key : 79));
      KeyBinding.updateKeysByCode();
      MinecraftClient.getInstance().options.write();
   }

   public static boolean matchesKey(int key, int scancode) {
      if (OPEN_MENU.isUnbound()) {
         return false;
      }

      Key input = key == -1 ? Type.field_1671.createFromCode(scancode) : Type.field_1668.createFromCode(key);
      return input.equals(KeyBindingHelper.getBoundKeyOf(OPEN_MENU));
   }

   public static boolean matchesMouse(int button) {
      return Type.field_1672.createFromCode(button).equals(KeyBindingHelper.getBoundKeyOf(OPEN_MENU));
   }

   private ModeSetting style() {
      return this.style;
   }
}
