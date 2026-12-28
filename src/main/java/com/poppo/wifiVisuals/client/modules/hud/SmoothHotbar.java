package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Arm;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class SmoothHotbar extends Module {
   public final BoolSetting glass = this.add(new BoolSetting("glass", true));
   public final BoolSetting glow = this.add(new BoolSetting("glow", true));
   public final ModeSetting surface = this.add(new ModeSetting("hud_surface", "hud_theme", "hud_theme", "hud_normal", "hud_liquid").section("wifi.section.hud"));
   private final Spring slider = new Spring(0.0F, 420.0F, 30.0F);
   private boolean init;

   public SmoothHotbar() {
      super("smooth_hotbar", Category.HUD, "hotbar");
      this.surface.visibleIf(this.glass::on);
   }

   public boolean canReplace() {
      return mc.player != null && mc.interactionManager != null && !mc.player.isSpectator();
   }

   public void renderHotbar(DrawContext ctx, float tickDelta) {
      PlayerEntity p = mc.player;
      if (p != null) {
         int sw = ctx.getScaledWindowWidth();
         int sh = ctx.getScaledWindowHeight();
         float w = 184.0F;
         float h = 24.0F;
         float x = sw / 2.0F - w / 2.0F;
         float y = sh - h - 1.0F;
         int sel = Mc.selectedSlot(p.getInventory());
         if (!this.init) {
            this.slider.snap(sel);
            this.init = true;
         }

         float s = this.slider.to(sel);
         boolean liquid = this.surface.is("hud_theme") ? Theme.liquidHud() : this.surface.is("hud_liquid");
         if (this.glass.on()) {
            Glass.panel(ctx, x, y, w, h, 8.0F, true, liquid);
         } else {
            Ui.rect(ctx, x, y, w, h, 8.0F, 1711276032);
         }

         int a0 = Theme.accent(0.0F);
         int a1 = Theme.accent(0.5F);
         float sx = x + 2.0F + s * 20.0F;
         if (this.glow.on()) {
            Ui.shadow(ctx, sx, y + 2.0F, 20.0F, 20.0F, 6.0F, 7.0F, Colors.withAlpha(a0, 0.35F));
         }

         Ui.rect(ctx, sx, y + 2.0F, 20.0F, 20.0F, 6.0F, Colors.withAlpha(a0, 0.14F));
         Ui.stroke4(ctx, sx, y + 2.0F, 20.0F, 20.0F, 6.0F, 1.2F, a0, a1, a1, a0);

         for (int i = 0; i < 9; i++) {
            ItemStack stack = p.getInventory().getStack(i);
            if (!stack.isEmpty()) {
               int ix = (int)(x + 4.0F + i * 20);
               int iy = (int)(y + 4.0F);
               ctx.drawItem(p, stack, ix, iy, i + 1);
               Gui.stackOverlay(ctx, stack, ix, iy);
            }
         }

         ItemStack off = p.getOffHandStack();
         if (!off.isEmpty()) {
            boolean left = p.getMainArm() == Arm.field_6183;
            float ox = left ? x - 28.0F : x + w + 4.0F;
            if (this.glass.on()) {
               Glass.panel(ctx, ox, y, 24.0F, h, 8.0F, true, liquid);
            } else {
               Ui.rect(ctx, ox, y, 24.0F, h, 8.0F, 1711276032);
            }

            ctx.drawItem(p, off, (int)ox + 4, (int)y + 4, 10);
            Gui.stackOverlay(ctx, off, (int)ox + 4, (int)y + 4);
         }
      }
   }
}
