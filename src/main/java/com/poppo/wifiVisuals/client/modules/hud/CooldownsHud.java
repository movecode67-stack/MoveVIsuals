package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.hud.CooldownTracker;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class CooldownsHud extends HudModule {
   public final BoolSetting fullNames = this.add(new BoolSetting("full_names", false).section("wifi.section.content"));
   private static final float BASE_WIDTH = 104.0F;
   private static final float LABEL_SIZE = 6.6F;
   private static final float ROW_HEIGHT = 18.0F;
   private final Map<Identifier, CooldownsHud.Row> rows = new LinkedHashMap();

   public CooldownsHud() {
      super("cooldowns", "hourglass", 1, 6.0F, 150.0F);
      this.usePanelStyle();
   }

   @Override
   public boolean shouldRender() {
      return !this.rows.isEmpty() || mc.player != null && !CooldownTracker.active(0.0F).isEmpty();
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      if (!this.fullNames.on()) {
         this.size(104.0F, this.height);
      } else {
         float w = 104.0F;

         for (CooldownTracker.Entry entry : CooldownTracker.active(0.0F)) {
            w = Math.max(w, rowWidth(entry));
         }

         for (CooldownsHud.Row row : this.rows.values()) {
            w = Math.max(w, rowWidth(row.entry));
         }

         if (editor) {
            w = Math.max(w, rowWidth(new CooldownTracker.Entry(new ItemStack(Items.field_8634), null, 0.65F, 75.0F)));
         }

         this.size(Math.min(w, ctx.getScaledWindowWidth() / this.scale.f() - 4.0F), this.height);
      }
   }

   private static float rowWidth(CooldownTracker.Entry entry) {
      return 48.0F + nameWidth(entry.stack().getName()) + Ui.width(Fonts.REGULAR, CooldownTracker.format(entry.remaining()), 6.2F);
   }

   static float nameWidth(Text name) {
      return Ui.needsGameFont(Fonts.BOLD, name)
         ? mc.textRenderer.getWidth(name) * Fonts.BOLD.cap() * 6.6F / 7.0F
         : Ui.width(Fonts.BOLD, name.getString(), 6.6F);
   }

   static void drawName(DrawContext ctx, Text name, float x, float cy, float room, boolean full) {
      if (!(room <= 0.0F)) {
         float size = 6.6F;
         if (full) {
            float measured = nameWidth(name);
            if (measured > room) {
               size *= room / (measured + 0.8F);
            }
         }

         if (Ui.needsGameFont(Fonts.BOLD, name)) {
            Ui.gameTextMid(ctx, Fonts.BOLD, name, x, cy, size, full ? Float.POSITIVE_INFINITY : room, -1184275);
         } else {
            String label = name.getString();
            Ui.textMid(ctx, Fonts.BOLD, full ? label : Ui.ellipsize(Fonts.BOLD, label, size, room), x, cy, size, -1184275);
         }
      }
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      float w = this.width;
      float rowH = 18.0F;
      float gap = 3.0F;
      List<CooldownTracker.Entry> now = CooldownTracker.active(tickDelta);
      if (now.isEmpty() && editor && this.rows.isEmpty()) {
         this.drawRow(ctx, 0.0F, w, rowH, new CooldownTracker.Entry(new ItemStack(Items.field_8634), null, 0.65F, 75.0F), 1.0F);
         this.size(w, rowH);
      } else {
         for (CooldownsHud.Row r : this.rows.values()) {
            r.live = false;
         }

         for (CooldownTracker.Entry e : now) {
            CooldownsHud.Row r = (CooldownsHud.Row)this.rows.computeIfAbsent(e.group(), k -> new CooldownsHud.Row());
            r.entry = e;
            r.live = true;
         }

         float y = 0.0F;
         float total = 0.0F;
         Iterator<CooldownsHud.Row> it = this.rows.values().iterator();

         while (it.hasNext()) {
            CooldownsHud.Row r = (CooldownsHud.Row)it.next();
            float a = r.in.to(r.live ? 1.0F : 0.0F);
            if (!r.live && a < 0.02F) {
               it.remove();
            } else {
               if (!r.placed) {
                  r.y.snap(y);
                  r.placed = true;
               }

               float ry = r.y.to(y);
               this.drawRow(ctx, ry, w, rowH, r.entry, a);
               y += (rowH + gap) * Easing.outCubic(a);
               total = Math.max(total, ry + rowH);
            }
         }

         this.size(w, Math.max(rowH, total));
      }
   }

   private void drawRow(DrawContext ctx, float y, float w, float h, CooldownTracker.Entry e, float a) {
      float k = Easing.outCubic(a);
      Ui.push(ctx);
      Ui.translate(ctx, (1.0F - k) * (this.alignRight() ? 14.0F : -14.0F), y);
      Ui.pushAlpha(k);
      Glass.panel(ctx, 0.0F, 0.0F, w, h, 6.0F);
      Ui.push(ctx);
      Ui.translate(ctx, 4.0F, 2.0F);
      Ui.scale(ctx, 0.875F, 0.875F);
      ctx.drawItem(e.stack(), 0, 0);
      Ui.pop(ctx);
      String t = CooldownTracker.format(e.remaining());
      float timerWidth = Ui.width(Fonts.REGULAR, t, 6.2F);
      drawName(ctx, e.stack().getName(), 22.0F, h / 2.0F, w - 43.0F - timerWidth, this.fullNames.on());
      Ui.textRight(ctx, Fonts.REGULAR, t, w - 17.0F, h / 2.0F, 6.2F, -4342339);
      float cx = w - 9.0F;
      float cy = h / 2.0F;
      boolean last = e.remaining() >= 0.0F && e.remaining() < 1.0F;
      int ring = last ? Colors.lerp(Theme.accent(0.0F), -1, (float)(0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 90.0))) : Theme.accent(0.0F);
      Ui.ring(ctx, cx, cy, 4.6F, 1.4F, 385875967);
      Ui.arc(ctx, cx, cy, 4.6F, 1.4F, -0.25F, Math.max(0.001F, e.progress()), ring);
      Ui.popAlpha();
      Ui.pop(ctx);
   }

   @Environment(EnvType.CLIENT)
   private static final class Row {
      CooldownTracker.Entry entry;
      final Anim in = new Anim(0.0F, 9.0F);
      final Anim y = new Anim(0.0F, 12.0F);
      boolean live;
      boolean placed;
   }
}
