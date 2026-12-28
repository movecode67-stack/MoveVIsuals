package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class ModuleListHud extends HudModule {
   public final ModeSetting style = this.add(new ModeSetting("style", "glass", "glass", "minimal", "bar").section("wifi.section.style"));
   public final BoolSetting suffixes = this.add(new BoolSetting("suffixes", true));
   public final BoolSetting hideHud = this.add(new BoolSetting("hide_hud", true));
   public final BoolSetting icons = this.add(new BoolSetting("icons", false));

   public ModuleListHud() {
      super("module_list", "list", 1, 6.0F, 6.0F);
      this.usePanelStyle();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      List<Module> list = new ArrayList();

      for (Module m : Wifi.modules().all()) {
         if (!m.isHiddenInList() && (!this.hideHud.on() || !(m instanceof HudModule))) {
            float a = m.listAnim.to(m.isEnabled() ? 1.0F : 0.0F);
            if (a > 0.005F) {
               list.add(m);
            }
         }
      }

      float size = 7.2F;
      float rowH = 11.5F;
      list.sort(Comparator.comparingDouble(mx -> -this.width(mx, size)));
      if (list.isEmpty() && editor) {
         this.size(80.0F, rowH);
         Ui.textRight(ctx, Fonts.BOLD, "Module List", 80.0F, rowH / 2.0F, size, -6842473);
      } else {
         float maxW = 0.0F;

         for (Module m : list) {
            maxW = Math.max(maxW, this.width(m, size));
         }

         boolean right = this.alignRight();
         float y = 0.0F;
         float total = list.size();
         int i = 0;

         for (Module m : list) {
            float a = Easing.outCubic(m.listAnim.get());
            float w = this.width(m, size);
            float x = right ? maxW - w : 0.0F;
            float slide = (1.0F - a) * (w + 8.0F) * (right ? 1 : -1);
            float rh = rowH * a;
            Ui.pushAlpha(a);
            Ui.push(ctx);
            Ui.translate(ctx, slide, 0.0F);
            int c = Theme.accent(i / Math.max(6.0F, total) * 0.9F);
            if (this.style.is("glass")) {
               float op = Theme.glassOpacity();
               if (this.liquidGlass()) {
                  Glass.panel(ctx, x, y, w, rowH, 3.0F, false, true);
               } else {
                  Ui.rect(ctx, x, y, w, rowH, 3.0F, Colors.withAlpha(1052688, 0.72F * op));
               }

               Ui.rect(ctx, right ? x + w - 1.6F : x, y + 2.0F, 1.6F, rowH - 4.0F, 0.8F, c);
               Ui.shadow(ctx, right ? x + w - 1.6F : x, y + 2.0F, 1.6F, rowH - 4.0F, 0.8F, 4.0F, Colors.withAlpha(c, 0.5F));
            } else if (this.style.is("bar")) {
               if (this.liquidGlass()) {
                  Glass.panel(ctx, x, y, w, rowH, 2.0F, false, true);
               } else {
                  Ui.rect(ctx, x, y, w, rowH, 0.0F, Colors.withAlpha(1052688, 0.55F * Theme.glassOpacity()));
               }

               Ui.rect(ctx, right ? x + w - 1.0F : x, y, 1.0F, rowH, 0.0F, c);
            }

            float tx = x + (right ? 5 : 6);
            if (this.icons.on()) {
               Ui.icon(ctx, m.icon, tx, y + 2.5F, 6.5F, c);
               tx += 9.0F;
            }

            float nameW = Ui.textMid(ctx, Fonts.BOLD, m.displayName(), tx, y + rowH / 2.0F, size, c);
            String sfx = this.suffixes.on() ? m.suffix() : null;
            if (sfx != null) {
               Ui.textMid(ctx, Fonts.REGULAR, sfx, tx + nameW + 3.5F, y + rowH / 2.0F, size * 0.92F, -6842473);
            }

            Ui.pop(ctx);
            Ui.popAlpha();
            y += rh;
            i++;
         }

         this.size(Math.max(maxW, 10.0F), Math.max(y, rowH));
      }
   }

   private float width(Module m, float size) {
      float w = Ui.width(Fonts.BOLD, m.displayName(), size) + 11.0F;
      if (this.icons.on()) {
         w += 9.0F;
      }

      String sfx = this.suffixes.on() ? m.suffix() : null;
      if (sfx != null) {
         w += Ui.width(Fonts.REGULAR, sfx, size * 0.92F) + 3.5F;
      }

      return w;
   }
}
