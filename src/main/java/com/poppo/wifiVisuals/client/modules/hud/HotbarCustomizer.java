package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.gui.ClickGuiScreen;
import com.poppo.wifiVisuals.client.gui.DeckScreen;
import com.poppo.wifiVisuals.client.gui.HotbarKeysScreen;
import com.poppo.wifiVisuals.client.gui.Previewable;
import com.poppo.wifiVisuals.client.hud.CooldownTracker;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class HotbarCustomizer extends Module implements Previewable {
   public final BoolSetting keybinds = this.add(new BoolSetting("keybinds", true));
   public final BoolSetting editKeys = this.add(new BoolSetting("edit_keys", false));
   public final BoolSetting cooldowns = this.add(new BoolSetting("cooldowns", true));
   public final BoolSetting progressBar = this.add(new BoolSetting("progress_bar", true)).visibleIf(this.cooldowns::on);
   public final BoolSetting offhand = this.add(new BoolSetting("offhand", true));
   public final BoolSetting slotMarker = this.add(new BoolSetting("slot_marker", false));
   public final ColorSetting accent = this.add(new ColorSetting("accent", -921103, true));
   private static final int SLOT_SPACING = 20;
   private static final int URGENT = -17549;
   private static ItemStack[] sampleItems;

   private static ItemStack[] sampleItems() {
      if (sampleItems == null) {
         sampleItems = new ItemStack[]{
            new ItemStack(Items.field_8802),
            new ItemStack(Items.field_8102),
            new ItemStack(Items.field_8634),
            new ItemStack(Items.field_8463),
            new ItemStack(Items.field_8705),
            new ItemStack(Items.COBBLESTONE),
            new ItemStack(Items.field_49098),
            new ItemStack(Items.field_8176),
            new ItemStack(Items.field_8377)
         };
      }

      return sampleItems;
   }

   public HotbarCustomizer() {
      super("hotbar_customizer", Category.HUD, "hotbar");
   }

   public static void tickSettings() {
      HotbarCustomizer module = Wifi.modules().get(HotbarCustomizer.class);
      if (module != null && module.editKeys.on()) {
         module.editKeys.set(false);
         Screen parent = mc.currentScreen;
         if (parent instanceof DeckScreen || parent instanceof ClickGuiScreen) {
            mc.setScreen(new HotbarKeysScreen(parent));
         }
      }
   }

   public static void render(DrawContext ctx, float tickDelta, boolean smooth) {
      if (Wifi.modules() != null && mc.player != null && !mc.player.isSpectator() && mc.getCameraEntity() == mc.player) {
         HotbarCustomizer module = Wifi.modules().get(HotbarCustomizer.class);
         if (module != null && module.isEnabled()) {
            module.drawHotbar(ctx, tickDelta, smooth);
         }
      }
   }

   private void drawHotbar(DrawContext ctx, float tickDelta, boolean smooth) {
      if (this.keybinds.on() || this.cooldowns.on() || this.slotMarker.on()) {
         Ui.resetState();
         int center = ctx.getScaledWindowWidth() / 2;
         int height = ctx.getScaledWindowHeight();
         int y = height - (smooth ? 21 : 19);
         float timerY = mainTimerY(height, y);
         int selected = Mc.selectedSlot(mc.player.getInventory());
         ItemCooldownManager manager = mc.player.getItemCooldownManager();
         int tint = this.accent.color();

         for (int slot = 0; slot < 9; slot++) {
            this.drawItemLabels(
               ctx,
               center - 88 + slot * 20,
               y,
               timerY,
               mc.player.getInventory().getStack(slot),
               mc.options.hotbarKeys[slot],
               slot == selected,
               manager,
               tickDelta,
               tint
            );
         }

         ItemStack stack = mc.player.getOffHandStack();
         if (this.offhand.on() && !stack.isEmpty()) {
            boolean left = mc.player.getMainArm() == Arm.field_6183;
            int x = left ? center - (smooth ? 116 : 117) : center + (smooth ? 100 : 101);
            this.drawItemLabels(ctx, x, y, y - 9.0F, stack, mc.options.swapHandsKey, false, manager, tickDelta, tint);
         }
      }
   }

   private static float mainTimerY(int height, int itemY) {
      if (mc.interactionManager != null && mc.interactionManager.hasStatusBars()) {
         int extraHeartRows = Math.max(0, (int)Math.ceil((mc.player.getMaxHealth() + mc.player.getAbsorptionAmount()) / 20.0F) - 1);
         boolean extraStatus = mc.player.getArmor() > 0 || mc.player.getAir() < mc.player.getMaxAir() || mc.player.hasVehicle();
         int clearance = !extraStatus && extraHeartRows <= 0 ? 50 : Math.max(70, 60 + extraHeartRows * 10);
         return height - clearance;
      } else {
         return itemY - 9.0F;
      }
   }

   private void drawItemLabels(
      DrawContext ctx, int x, int y, float timerY, ItemStack stack, KeyBinding bind, boolean selected, ItemCooldownManager manager, float tickDelta, int tint
   ) {
      this.drawKey(ctx, x, y, bind, selected, tint);
      if (this.slotMarker.on() && selected) {
         Ui.rect(ctx, x + 4, y + 16.2F, 8.0F, 1.4F, 0.7F, tint);
      }

      if (this.cooldowns.on() && !stack.isEmpty()) {
         float seconds = CooldownTracker.secondsLeft(manager, stack, tickDelta);
         if (!(seconds <= 0.0F)) {
            float progress = this.progressBar.on() ? Mc.cooldownProgress(manager, stack, tickDelta) : 0.0F;
            drawTimer(ctx, x + 8, timerY, seconds, progress, tint);
         }
      }
   }

   private void drawKey(DrawContext ctx, int x, int y, KeyBinding bind, boolean selected, int tint) {
      if (this.keybinds.on() && !bind.isUnbound()) {
         String label = shortKey(bind);
         float size = 5.3F;
         float measured = Ui.width(Fonts.BOLD, label, size);
         if (measured > 10.0F) {
            size *= 10.0F / measured;
         }

         float w = Ui.width(Fonts.BOLD, label, size) + 3.5F;
         Ui.rect(ctx, x - 1.0F, y + 11.1F, w, 6.3F, 2.0F, -670364917);
         Ui.textCenter(ctx, Fonts.BOLD, label, x - 1.0F + w / 2.0F, y + 14.0F, size, selected ? tint : -2302756);
      }
   }

   private static String shortKey(KeyBinding bind) {
      Key key = InputUtil.fromTranslationKey(bind.getBoundKeyTranslationKey());
      if (key.getCategory() == Type.field_1672) {
         return "M" + (key.getCode() + 1);
      } else {
         return key.getCategory() == Type.field_1668 ? Keys.name(key.getCode()) : bind.getBoundKeyLocalizedText().getString();
      }
   }

   private static void drawTimer(DrawContext ctx, float center, float y, float seconds, float progress, int tint) {
      String label = CooldownTracker.format(Math.max(0.1F, seconds));
      float size = 6.1F;
      float measured = Ui.width(Fonts.BOLD, label, size);
      if (measured > 15.5F) {
         size *= 15.5F / measured;
      }

      float w = Math.max(12.0F, Ui.width(Fonts.BOLD, label, size) + 4.1F);
      float x = center - w / 2.0F;
      int color = seconds < 1.0F ? -17549 : tint;
      Ui.rect(ctx, x, y, w, 8.5F, 3.0F, -401797875);
      Ui.stroke(ctx, x, y, w, 8.5F, 3.0F, 0.65F, Colors.withAlpha(color, 0.65F));
      Ui.textCenter(ctx, Fonts.BOLD, label, center, y + (progress > 0.0F ? 3.65F : 4.2F), size, -394759);
      if (progress > 0.0F) {
         Ui.rect(ctx, x + 2.7F, y + 6.9F, w - 5.4F, 0.85F, 0.45F, Colors.withAlpha(color, 0.24F));
         Ui.rect(ctx, x + 2.7F, y + 6.9F, (w - 5.4F) * progress, 0.85F, 0.45F, color);
      }
   }

   @Override
   public float previewHeight(float width) {
      return width * 0.24F;
   }

   @Override
   public void drawPreview(DrawContext ctx, float x, float y, float width, float height) {
      float scale = Math.min(width / 190.0F, height / 30.0F);
      if (!(scale <= 0.0F)) {
         Ui.push(ctx);
         Ui.translate(ctx, x + (width - 182.0F * scale) / 2.0F, y + (height - 30.0F * scale) / 2.0F);
         Ui.scale(ctx, scale);
         Ui.rect(ctx, 0.0F, 9.0F, 182.0F, 21.0F, 4.0F, -870836200);
         int tint = this.accent.color();
         Ui.stroke(ctx, 41.0F, 9.0F, 20.0F, 21.0F, 4.0F, 1.0F, tint);

         for (int i = 0; i < sampleItems().length; i++) {
            int ix = 3 + i * 20;
            ctx.drawItem(sampleItems()[i], ix, 11);
            this.drawKey(ctx, ix, 11, mc.options.hotbarKeys[i], i == 2, tint);
         }

         if (this.cooldowns.on()) {
            drawTimer(ctx, 51.0F, 2.0F, 2.4F, this.progressBar.on() ? 0.62F : 0.0F, tint);
         }

         if (this.slotMarker.on()) {
            Ui.rect(ctx, 47.0F, 27.2F, 8.0F, 1.4F, 0.7F, tint);
         }

         Ui.pop(ctx);
      }
   }
}
