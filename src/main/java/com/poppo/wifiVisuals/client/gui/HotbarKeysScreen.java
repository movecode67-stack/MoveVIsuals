package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.core.util.Lang;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class HotbarKeysScreen extends CompatScreen {
   private static final int OFFHAND = 9;
   private final Screen parent;
   private final ButtonWidget[] buttons = new ButtonWidget[10];
   private int pendingSlot = -1;
   private int top;

   public HotbarKeysScreen(Screen parent) {
      super(Lang.text("wifi.ui.hotbar.keys"));
      this.parent = parent;
   }

   protected void init() {
      int panelWidth = Math.min(330, this.width - 24);
      int left = (this.width - panelWidth) / 2;
      int gap = 5;
      int cell = (panelWidth - 2 * gap) / 3;
      int pitch = this.height < 205 ? 22 : 26;
      this.top = Math.max(48, (this.height - 5 * pitch) / 2);

      for (int slot = 0; slot < 9; slot++) {
         this.addKey(slot, left + (cell + gap) * (slot % 3), this.top + pitch * (slot / 3), cell);
      }

      this.addKey(9, left, this.top + pitch * 3, 3 * cell + 2 * gap);
      this.addDrawableChild(
         ButtonWidget.builder(ScreenTexts.DONE, button -> this.close())
            .dimensions(this.width / 2 - 60, this.top + pitch * 4 + 4, 120, 20)
            .build()
      );
   }

   private void addKey(int slot, int x, int y, int width) {
      this.buttons[slot] = (ButtonWidget)this.addDrawableChild(ButtonWidget.builder(this.label(slot), button -> {
         this.pendingSlot = slot;
         this.updateLabels();
      }).dimensions(x, y, width, 20).build());
   }

   private KeyBinding binding(int slot) {
      return slot == 9 ? this.client.options.swapHandsKey : this.client.options.hotbarKeys[slot];
   }

   private Text label(int slot) {
      KeyBinding bind = this.binding(slot);
      Text action = slot == 9 ? Lang.text("wifi.ui.hotbar.offhand") : Lang.text("wifi.ui.hotbar.slot", slot + 1);
      Text key = bind.getBoundKeyLocalizedText();
      if (bind.isUnbound()) {
         key = Text.literal("—");
      }

      if (slot == this.pendingSlot) {
         key = Text.literal("…").formatted(Formatting.field_1075);
      }

      return Lang.text("wifi.ui.hotbar.binding", action, key);
   }

   private void updateLabels() {
      for (int slot = 0; slot < this.buttons.length; slot++) {
         this.buttons[slot].setMessage(this.label(slot));
      }
   }

   private void assign(Key key) {
      KeyBinding bind = this.binding(this.pendingSlot);
      bind.setBoundKey(key);
      KeyBinding.updateKeysByCode();
      this.client.options.write();
      this.pendingSlot = -1;
      this.updateLabels();
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      if (this.pendingSlot < 0) {
         return false;
      }

      this.assign(Type.field_1672.createFromCode(button));
      return true;
   }

   @Override
   protected boolean onKey(int key, int scanCode, int modifiers) {
      if (this.pendingSlot < 0) {
         return false;
      }

      if (key == 256) {
         this.pendingSlot = -1;
         this.updateLabels();
      } else if (key != 259 && key != 261) {
         this.assign(key == -1 ? Type.field_1671.createFromCode(scanCode) : Type.field_1668.createFromCode(key));
      } else {
         this.assign(InputUtil.UNKNOWN_KEY);
      }

      return true;
   }

   public void render(DrawContext context, int mouseX, int mouseY, float delta) {
      super.render(context, mouseX, mouseY, delta);
      context.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, this.top - 31, -1);
      String hint = this.pendingSlot < 0 ? "wifi.ui.hotbar.pick_slot" : "wifi.ui.hotbar.press_key";
      context.drawCenteredTextWithShadow(this.textRenderer, Lang.text(hint), this.width / 2, this.top - 15, -3750202);
   }

   public boolean shouldPause() {
      return false;
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }
}
