package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class ArmorHud extends HudModule {
   public final BoolSetting hand = this.add(new BoolSetting("hand", true).section("wifi.section.content"));
   public final BoolSetting percent = this.add(new BoolSetting("percent", true));
   private static final EquipmentSlot[] SLOTS = new EquipmentSlot[]{EquipmentSlot.field_6169, EquipmentSlot.field_6174, EquipmentSlot.field_6172, EquipmentSlot.field_6166};

   public ArmorHud() {
      super("armor_hud", "shield", 5, 112.0F, 4.0F);
      this.usePanelStyle();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      if (mc.player != null) {
         List<ItemStack> stacks = new ArrayList();
         if (this.hand.on()) {
            stacks.add(mc.player.getMainHandStack());
            stacks.add(mc.player.getEquippedStack(EquipmentSlot.field_6171));
         }

         for (EquipmentSlot s : SLOTS) {
            stacks.add(mc.player.getEquippedStack(s));
         }

         stacks.removeIf(ItemStack::isEmpty);
         float cell = 22.0F;
         float w = Math.max(1, stacks.size()) * cell + 6.0F;
         float h = this.percent.on() ? 34.0F : 26.0F;
         this.size(w, h);
         if (!stacks.isEmpty() || editor) {
            Glass.panel(ctx, 0.0F, 0.0F, w, h, 7.0F);
            float x = 3.0F;

            for (ItemStack st : stacks) {
               Ui.push(ctx);
               Ui.translate(ctx, x + 3.0F, 4.0F);
               ctx.drawItem(st, 0, 0);
               Ui.pop(ctx);
               if (st.isDamageable() && st.getMaxDamage() > 0) {
                  float f = 1.0F - (float)st.getDamage() / st.getMaxDamage();
                  int c = f > 0.5F ? Colors.lerp(-11413, -10755189, (f - 0.5F) * 2.0F) : Colors.lerp(-44176, -11413, f * 2.0F);
                  Ui.rect(ctx, x + 3.0F, 22.0F, 16.0F, 1.6F, 0.8F, 587202559);
                  Ui.rect(ctx, x + 3.0F, 22.0F, 16.0F * f, 1.6F, 0.8F, c);
                  if (this.percent.on()) {
                     Ui.textCenter(ctx, Fonts.BOLD, Math.round(f * 100.0F) + "%", x + 11.0F, 28.5F, 5.4F, c);
                  }
               } else if (st.getCount() > 1 && this.percent.on()) {
                  Ui.textCenter(ctx, Fonts.BOLD, String.valueOf(st.getCount()), x + 11.0F, 28.5F, 5.4F, -4342339);
               }

               x += cell;
            }
         }
      }
   }
}
