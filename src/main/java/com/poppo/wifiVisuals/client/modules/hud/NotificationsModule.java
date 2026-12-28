package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.hud.Notifications;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class NotificationsModule extends HudModule {
   public final BoolSetting toggles = this.add(new BoolSetting("toggles", true).section("wifi.section.content"));
   public final NumberSetting duration = this.add(new NumberSetting("duration", 2.2, 1.0, 6.0, 0.1).unit("s"));

   public NotificationsModule() {
      super("notifications", "bell", 3, 6.0F, 6.0F);
      this.usePanelStyle();
   }

   @Override
   public boolean shouldRender() {
      return !Notifications.list().isEmpty();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      float w = 140.0F;
      float h = 30.0F;
      float gap = 5.0F;
      List<Notifications.Toast> list = Notifications.list();
      long now = System.currentTimeMillis();
      long life = (long)(this.duration.d() * 1000.0);
      boolean bottom = this.alignBottom();
      float dt = Frame.delta();
      if (editor && list.isEmpty()) {
         this.drawToast(ctx, 0.0F, 0.0F, w, h, "Wet Floor", Lang.get("wifi.ui.enabled"), "drop", true, 0.6F, 1.0F);
         this.size(w, h);
      } else {
         float total = list.size() * (h + gap) - gap;
         this.size(w, Math.max(h, total));
         int idx = 0;
         Iterator<Notifications.Toast> it = list.iterator();

         while (it.hasNext()) {
            Notifications.Toast t = (Notifications.Toast)it.next();
            long age = now - t.created;
            if (age > life) {
               t.removing = true;
            }

            t.anim = t.anim + (t.removing ? -dt : dt) * 4.2F;
            if (t.anim <= 0.0F && t.removing) {
               it.remove();
            } else {
               t.anim = Math.min(1.0F, Math.max(0.0F, t.anim));
               int order = list.size() - 1 - idx;
               float targetY = bottom ? total - h - order * (h + gap) : order * (h + gap);
               if (Float.isNaN(t.y)) {
                  t.y = targetY;
               }

               t.y = t.y + (targetY - t.y) * (1.0F - (float)Math.exp(-14.0F * dt));
               float progress = Math.min(1.0F, (float)age / (float)life);
               this.drawToast(ctx, 0.0F, t.y, w, h, t.title, t.subtitle, t.icon, t.positive, progress, t.anim);
               idx++;
            }
         }
      }
   }

   private void drawToast(
      DrawContext ctx, float x, float y, float w, float h, String title, String sub, String icon, boolean positive, float progress, float anim
   ) {
      float a = Easing.outCubic(anim);
      float slide = (1.0F - a) * (w * 0.6F) * (this.alignRight() ? 1 : -1);
      Ui.pushAlpha(a);
      Ui.push(ctx);
      Ui.translate(ctx, x + slide, y);
      Glass.panel(ctx, 0.0F, 0.0F, w, h, 8.0F);
      int a0 = Theme.accent(0.0F);
      int a1 = Theme.accent(0.5F);
      if (positive) {
         Ui.shadow(ctx, 6.0F, 6.0F, 18.0F, 18.0F, 6.0F, 6.0F, Colors.withAlpha(a0, 0.3F));
         Ui.rect4(ctx, 6.0F, 6.0F, 18.0F, 18.0F, 6.0F, a0, a1, a1, a0);
         Ui.icon(ctx, icon, 10.0F, 10.0F, 10.0F, -15263977);
      } else {
         Ui.rect(ctx, 6.0F, 6.0F, 18.0F, 18.0F, 6.0F, 385875967);
         Ui.icon(ctx, icon, 10.0F, 10.0F, 10.0F, -6842473);
      }

      Ui.text(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, title, 7.6F, w - 38.0F), 30.0F, 13.2F, 7.6F, -1184275);
      Ui.text(ctx, Fonts.REGULAR, sub, 30.0F, 22.4F, 6.4F, positive ? Colors.mixWhite(a0, 0.25F) : -6842473);
      Ui.rect(ctx, 8.0F, h - 2.2F, w - 16.0F, 1.2F, 0.6F, 352321535);
      Ui.gradH(ctx, 8.0F, h - 2.2F, (w - 16.0F) * (1.0F - progress), 1.2F, 0.6F, a0, a1);
      Ui.pop(ctx);
      Ui.popAlpha();
   }
}
