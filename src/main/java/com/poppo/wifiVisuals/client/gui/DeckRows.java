package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.FileSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class DeckRows {
   static final float ROW = 17.0F;
   static final float LABEL = 6.5F;

   private DeckRows() {
   }

   static DeckRows.Row of(Setting<?> s) {
      if (s instanceof ActionSetting a) {
         return new DeckRows.Action(a);
      } else if (s instanceof BoolSetting b) {
         return new DeckRows.Bool(b);
      } else if (s instanceof NumberSetting n) {
         return new DeckRows.Number(n);
      } else if (s instanceof ModeSetting m) {
         return new DeckRows.Mode(m);
      } else {
         return s instanceof ColorSetting c ? new DeckRows.Color(c) : null;
      }
   }

   private static void label(DrawContext ctx, String text, float x, float cy, float maxW, float lit) {
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, text, 6.5F, Math.max(10.0F, maxW)), x, cy, 6.5F, Colors.lerp(-4473925, -723724, lit));
   }

   @Environment(EnvType.CLIENT)
   static final class Action extends DeckRows.Row {
      private final ActionSetting action;

      Action(ActionSetting action) {
         super(action);
         this.action = action;
      }

      @Override
      public float height(float width) {
         return 17.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float hv = this.hover.to(hoverAllowed && Ui.hover(mx, my, this.x, this.y, this.w, 17.0F) ? 1.0F : 0.0F);
         DeckRows.label(ctx, this.action.displayName(), this.x, this.y + 8.5F, this.w - 12.0F, hv);
         Ui.icon(ctx, "chevron_right", this.x + this.w - 8.0F, this.y + 4.5F, 8.0F, Theme.accent(0.0F));
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (button == 0 && Ui.hover(mx, my, this.x, this.y, this.w, 17.0F)) {
            ClickGuiScreen.click(true);
            this.action.run();
            return true;
         } else {
            return false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Bool extends DeckRows.Row {
      private final BoolSetting s;
      private final Anim knob;

      Bool(BoolSetting s) {
         super(s);
         this.s = s;
         this.knob = new Anim(s.on() ? 1.0F : 0.0F, 15.0F);
      }

      @Override
      public float height(float width) {
         return 17.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float k = this.knob.to(this.s.on() ? 1.0F : 0.0F);
         float hv = this.hover.to(hoverAllowed && this.over(mx, my, 17.0F) ? 1.0F : 0.0F);
         this.background(ctx, 17.0F, hv);
         DeckRows.label(ctx, this.s.displayName(), this.x, this.y + 8.5F, this.w - 30.0F, Math.max(hv, k * 0.65F));
         DeckStyle.toggle(ctx, this.x + this.w - 20.0F, this.y + 8.5F - 5.0F, 20.0F, 10.0F, k, hv);
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (button == 0 && this.over(mx, my, 17.0F)) {
            this.s.toggle();
            ClickGuiScreen.click(this.s.on());
            return true;
         } else {
            return false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Color extends DeckRows.Row {
      private static final float PICK_H = 54.0F;
      private static final float EXTRA = 114.0F;
      private static final int[] PRESETS = new int[]{-1, -45715, -24765, -9923, -11870592, -1184275, -1447447, -1184275};
      private final ColorSetting s;
      private final Anim open = new Anim(14.0F);
      private boolean expanded;
      private int drag;
      private float hue;
      private float sat;
      private float val;

      Color(ColorSetting s) {
         super(s);
         this.s = s;
         this.syncFromSetting();
      }

      private void syncFromSetting() {
         float[] hsv = Colors.toHsv(this.s.get());
         this.hue = hsv[0];
         this.sat = hsv[1];
         this.val = hsv[2];
      }

      private static int preset(int i) {
         return i == 0 ? Theme.a() : (i == 1 ? Theme.b() : PRESETS[i - 2]);
      }

      private static int presetCount() {
         return PRESETS.length + 2;
      }

      @Override
      public float height(float width) {
         float o = this.open.get();
         return 17.0F + (Float.isFinite(o) ? o : 0.0F) * 114.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float o = this.open.to(this.expanded ? 1.0F : 0.0F);
         float cy = this.y + 8.5F;
         float hv = this.hover.to(hoverAllowed && this.over(mx, my, 17.0F) ? 1.0F : 0.0F);
         this.background(ctx, 17.0F, hv);
         DeckRows.label(ctx, this.s.displayName(), this.x, cy, this.w - 64.0F, Math.max(hv, o * 0.7F));
         float sw = 20.0F;
         float sh = 10.0F;
         float sx = this.x + this.w - sw;
         float sy = cy - sh / 2.0F;
         int shown = this.s.color(0.0F);
         Ui.shadow(ctx, sx, sy, sw, sh, 4.0F, 4.0F, Colors.withAlpha(shown, 0.3F * (Colors.alpha(shown) / 255.0F)));
         checker(ctx, sx, sy, sw, sh);
         Ui.rect(ctx, sx, sy, sw, sh, 4.0F, shown);
         Ui.stroke(ctx, sx, sy, sw, sh, 4.0F, 1.0F, DeckStyle.white(0.22F));
         if (this.s.followsTheme()) {
            Ui.icon(ctx, "palette", sx - 11.0F, cy - 3.5F, 7.0F, Theme.accent(0.0F));
         } else {
            Ui.textRight(ctx, Fonts.BOLD, String.format("#%06X", new Object[]{this.s.get() & 16777215}), sx - 6.0F, cy, 5.2F, -10790053);
         }

         if (!(o < 0.01F)) {
            Ui.pushAlpha(o);
            float py = this.y + 17.0F + 2.0F;
            int hueColor = Colors.hsv(this.hue, 1.0F, 1.0F, 255);
            Ui.gradH(ctx, this.x, py, this.w, 54.0F, 6.0F, -1, hueColor);
            Ui.gradV(ctx, this.x, py, this.w, 54.0F, 6.0F, 0, -16777216);
            Ui.stroke(ctx, this.x, py, this.w, 54.0F, 6.0F, 1.0F, DeckStyle.white(0.14F));
            float kx = this.x + this.sat * this.w;
            float ky = py + (1.0F - this.val) * 54.0F;
            Ui.ring(ctx, kx, ky, 4.8F, 0.8F, DeckStyle.black(0.4F));
            Ui.ring(ctx, kx, ky, 3.4F, 1.5F, -1);
            float hy = py + 54.0F + 6.0F;
            int segs = 6;

            for (int i = 0; i < segs; i++) {
               float a0 = (float)i / segs;
               float a1 = (float)(i + 1) / segs;
               Ui.gradH(
                  ctx,
                  this.x + a0 * this.w,
                  hy,
                  this.w / segs + 0.5F,
                  5.0F,
                  i != 0 && i != segs - 1 ? 0.0F : 2.5F,
                  Colors.hsv(a0, 1.0F, 1.0F, 255),
                  Colors.hsv(a1, 1.0F, 1.0F, 255)
               );
            }

            Ui.circle(ctx, this.x + this.hue * this.w, hy + 2.5F, 3.8F, -1);
            Ui.circle(ctx, this.x + this.hue * this.w, hy + 2.5F, 2.4F, hueColor);
            float ay = hy + 11.0F;
            checker(ctx, this.x, ay, this.w, 5.0F);
            int base = this.s.get() | 0xFF000000;
            Ui.gradH(ctx, this.x, ay, this.w, 5.0F, 2.5F, base & 16777215, base);
            float ax = this.x + Colors.alpha(this.s.get()) / 255.0F * this.w;
            Ui.circle(ctx, ax, ay + 2.5F, 3.8F, -1);
            Ui.circle(ctx, ax, ay + 2.5F, 2.4F, base);
            float qy = ay + 12.0F;
            int n = presetCount();
            float step = this.w / n;

            for (int i = 0; i < n; i++) {
               float cx = this.x + step * i + step / 2.0F;
               boolean hq = hoverAllowed && Ui.hover(mx, my, cx - step / 2.0F, qy - 1.0F, step, 11.0F);
               int c = preset(i);
               if (hq) {
                  Ui.circleGlow(ctx, cx, qy + 4.5F, 4.4F, 4.0F, Colors.withAlpha(c, 0.5F));
               }

               Ui.circle(ctx, cx, qy + 4.5F, hq ? 4.6F : 3.9F, c);
               if (i < 2) {
                  Ui.ring(ctx, cx, qy + 4.5F, 5.6F, 0.7F, DeckStyle.white(0.35F));
               }
            }

            float fy = qy + 15.0F;
            boolean ft = this.s.followsTheme();
            Ui.rect(ctx, this.x, fy, 10.0F, 10.0F, 3.0F, ft ? Theme.accent(0.0F) : 452984831);
            if (ft) {
               Ui.icon(ctx, "check", this.x + 2.0F, fy + 2.0F, 6.0F, -15856114);
            }

            Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.follow_theme"), this.x + 14.0F, fy + 5.0F, 6.2F, -4473925);
            Ui.textRight(ctx, Fonts.BOLD, String.format("#%08X", new Object[]{this.s.get()}), this.x + this.w, fy + 5.0F, 5.6F, -8026747);
            Ui.popAlpha();
         }
      }

      private static void checker(DrawContext ctx, float x, float y, float w, float h) {
         Ui.rect(ctx, x, y, w, h, Math.min(4.0F, h / 2.0F), -13816531);
         int n = (int)(w / 3.0F);

         for (int i = 1; i < n - 1; i++) {
            if (i % 2 == 0) {
               Ui.rect(ctx, x + i * 3.0F, y, 3.0F, h / 2.0F, 0.0F, 587202559);
            } else {
               Ui.rect(ctx, x + i * 3.0F, y + h / 2.0F, 3.0F, h / 2.0F, 0.0F, 587202559);
            }
         }
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (this.over(mx, my, 17.0F)) {
            if (button == 1) {
               this.s.reset();
               this.syncFromSetting();
            } else {
               this.expanded = !this.expanded;
               if (this.expanded) {
                  this.syncFromSetting();
               }
            }

            ClickGuiScreen.click(true);
            return true;
         } else {
            if (!this.expanded) {
               return false;
            }

            float py = this.y + 17.0F + 2.0F;
            float hy = py + 54.0F + 6.0F;
            float ay = hy + 11.0F;
            float qy = ay + 12.0F;
            float fy = qy + 15.0F;
            if (Ui.hover(mx, my, this.x, py, this.w, 54.0F)) {
               this.drag = 1;
            } else if (Ui.hover(mx, my, this.x - 3.0F, hy - 3.0F, this.w + 6.0F, 11.0F)) {
               this.drag = 2;
            } else {
               if (!Ui.hover(mx, my, this.x - 3.0F, ay - 3.0F, this.w + 6.0F, 11.0F)) {
                  if (Ui.hover(mx, my, this.x, qy - 1.0F, this.w, 11.0F)) {
                     int n = presetCount();
                     int i = Math.max(0, Math.min(n - 1, (int)((mx - this.x) / (this.w / n))));
                     int a = Colors.alpha(this.s.get());
                     this.s.set(Colors.withAlpha(preset(i), a));
                     if (this.s.followsTheme()) {
                        this.s.setFollowTheme(false);
                     }

                     this.syncFromSetting();
                     ClickGuiScreen.click(true);
                     return true;
                  }

                  if (Ui.hover(mx, my, this.x, fy, 96.0F, 10.0F)) {
                     this.s.setFollowTheme(!this.s.followsTheme());
                     ClickGuiScreen.click(this.s.followsTheme());
                     return true;
                  }

                  return false;
               }

               this.drag = 3;
            }

            this.mouseDragged(mx, my, false);
            return true;
         }
      }

      @Override
      public void mouseDragged(float mx, float my, boolean shift) {
         if (this.drag != 0) {
            float py = this.y + 17.0F + 2.0F;
            float t = Math.max(0.0F, Math.min(1.0F, (mx - this.x) / this.w));
            int a = Colors.alpha(this.s.get());
            if (this.drag == 1) {
               this.sat = t;
               this.val = 1.0F - Math.max(0.0F, Math.min(1.0F, (my - py) / 54.0F));
            } else if (this.drag == 2) {
               this.hue = Math.min(0.999F, t);
            } else {
               a = Math.round(t * 255.0F);
            }

            this.s.set(Colors.withAlpha(Colors.hsv(this.hue, this.sat, this.val, 255), a));
            if (this.s.followsTheme()) {
               this.s.setFollowTheme(false);
            }
         }
      }

      @Override
      public void mouseReleased() {
         this.drag = 0;
      }

      @Override
      public boolean isDragging() {
         return this.drag != 0;
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Mode extends DeckRows.Row {
      private static final float CHIP = 5.8F;
      private static final float CHIP_H = 12.0F;
      private static final float CHIP_GAP = 3.0F;
      private static final float LINE = 15.0F;
      private static final float ITEM = 12.5F;
      private final ModeSetting s;
      private final Spring selX = new Spring(0.0F, 340.0F, 30.0F);
      private final Spring selY = new Spring(0.0F, 340.0F, 30.0F);
      private final Spring selW = new Spring(0.0F, 340.0F, 30.0F);
      private final Anim open = new Anim(14.0F);
      private boolean expanded;
      private boolean first = true;
      private float[][] chips = new float[0][];
      private boolean inline;
      private int chipRows = 1;
      private float laidW = -1.0F;
      private int laidN = -1;

      Mode(ModeSetting s) {
         super(s);
         this.s = s;
      }

      private boolean asChips() {
         int n = this.s.modes.size();
         return !(this.s instanceof FileSetting) && n >= 2 && n <= 9;
      }

      private void layoutChips(float width) {
         int n = this.s.modes.size();
         if (width != this.laidW || n != this.laidN) {
            this.laidW = width;
            this.laidN = n;
            this.chips = new float[n][3];
            float total = 0.0F;

            for (int i = 0; i < n; i++) {
               this.chips[i][2] = Ui.width(Fonts.BOLD, this.s.modeName((String)this.s.modes.get(i)), 5.8F) + 11.0F;
               total += this.chips[i][2] + (i > 0 ? 3.0F : 0.0F);
            }

            float labelW = Ui.width(Fonts.REGULAR, this.s.displayName(), 6.5F);
            this.inline = total <= width - labelW - 10.0F;
            if (!this.inline) {
               float cx = 0.0F;
               float cy = 15.0F;
               this.chipRows = 1;

               for (int i = 0; i < n; i++) {
                  if (cx > 0.0F && cx + this.chips[i][2] > width) {
                     cx = 0.0F;
                     cy += 15.0F;
                     this.chipRows++;
                  }

                  this.chips[i][0] = cx;
                  this.chips[i][1] = cy;
                  cx += this.chips[i][2] + 3.0F;
               }
            } else {
               float cx = width - total;

               for (int i = 0; i < n; i++) {
                  this.chips[i][0] = cx;
                  this.chips[i][1] = 2.5F;
                  cx += this.chips[i][2] + 3.0F;
               }

               this.chipRows = 1;
            }
         }
      }

      private float dropW() {
         float max = 0.0F;

         for (String m : this.s.modes) {
            max = Math.max(max, Ui.width(Fonts.BOLD, this.s.modeName(m), 6.0F));
         }

         return Math.min(this.w * 0.6F, Math.max(46.0F, max + 22.0F));
      }

      @Override
      public String tooltip(float mx, float my) {
         if (this.asChips() && this.laidN == this.s.modes.size()) {
            for (int i = 0; i < this.chips.length; i++) {
               String key = this.s.translationKey() + "." + (String)this.s.modes.get(i);
               if (Ui.hover(mx, my, this.x + this.chips[i][0], this.y + this.chips[i][1], this.chips[i][2], 12.0F) && Lang.has(key)) {
                  return Lang.get(key);
               }
            }
         }

         return super.tooltip(mx, my);
      }

      @Override
      public float height(float width) {
         if (this.asChips()) {
            this.layoutChips(width);
            return this.inline ? 17.0F : 15.0F + this.chipRows * 15.0F + 2.0F;
         }

         if (OptionGallery.supports(this.s)) {
            return 17.0F;
         }

         float o = this.open.get();
         if (!Float.isFinite(o)) {
            this.open.snap(0.0F);
            o = 0.0F;
         }

         return 17.0F + o * (this.s.modes.size() * 12.5F + 6.0F);
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float cy = this.y + 8.5F;
         if (this.asChips()) {
            this.layoutChips(this.w);
            DeckRows.label(ctx, this.s.displayName(), this.x, this.inline ? cy : this.y + 8.0F, this.inline ? this.chips[0][0] - 8.0F : this.w, 0.0F);
            int cur = this.s.index();
            float tx = this.chips[cur][0];
            float ty = this.chips[cur][1];
            float tw = this.chips[cur][2];
            if (this.first) {
               this.selX.snap(tx);
               this.selY.snap(ty);
               this.selW.snap(tw);
               this.first = false;
            }

            for (float[] c : this.chips) {
               Ui.rect(ctx, this.x + c[0], this.y + c[1], c[2], 12.0F, 5.0F, 268435455);
            }

            float px = this.x + this.selX.to(tx);
            float py = this.y + this.selY.to(ty);
            float pw = Math.max(6.0F, this.selW.to(tw));
            Ui.shadow(ctx, px, py, pw, 12.0F, 5.0F, 5.0F, DeckStyle.accent(0.0F, 0.3F));
            Ui.gradH(ctx, px, py, pw, 12.0F, 5.0F, Theme.accent(0.0F), Theme.accent(0.35F));

            for (int i = 0; i < this.chips.length; i++) {
               float[] c = this.chips[i];
               boolean hv = hoverAllowed && Ui.hover(mx, my, this.x + c[0], this.y + c[1], c[2], 12.0F);
               float covered = Math.max(
                  0.0F, Math.min(1.0F, 1.0F - Math.abs(px - this.x - c[0]) / Math.max(8.0F, c[2] * 0.6F) - Math.abs(py - this.y - c[1]) / 8.4F)
               );
               int col = Colors.lerp(hv ? -723724 : -4473925, -15856114, covered);
               Ui.textCenter(ctx, Fonts.BOLD, this.s.modeName((String)this.s.modes.get(i)), this.x + c[0] + c[2] / 2.0F, this.y + c[1] + 6.0F, 5.8F, col);
            }
         } else {
            boolean gallery = OptionGallery.supports(this.s);
            if (gallery) {
               this.expanded = false;
            }

            float o = this.open.to(this.expanded ? 1.0F : 0.0F);
            float cw = this.dropW();
            float cx = this.x + this.w - cw;
            boolean hv = hoverAllowed && Ui.hover(mx, my, cx, cy - 5.5F, cw, 11.0F);
            DeckRows.label(ctx, this.s.displayName(), this.x, cy, cx - this.x - 8.0F, 0.0F);
            DeckStyle.chip(ctx, cx, cy - 5.5F, cw, 11.0F, !hv && !this.expanded ? 0.0F : 1.0F);
            String cur = this.s.modes.isEmpty() ? Lang.get("wifi.ui.none") : this.s.modeName(this.s.get());
            Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, cur, 6.0F, cw - 20.0F), cx + 6.0F, cy, 6.0F, -723724);
            if (gallery) {
               Ui.icon(ctx, "layers", cx + cw - 11.0F, cy - 3.5F, 7.0F, hv ? Theme.accent(0.0F) : -8026747);
            } else {
               Ui.push(ctx);
               Ui.translate(ctx, cx + cw - 8.0F, cy);
               Ui.rotate(ctx, (float)(o * Math.PI / 2.0));
               Ui.icon(ctx, "chevron_right", -3.0F, -3.0F, 6.0F, Colors.lerp(-8026747, Theme.accent(0.0F), o));
               Ui.pop(ctx);
            }

            if (o > 0.01F) {
               Ui.pushAlpha(o);
               float ly = this.y + 17.0F + 1.0F;
               float lh = this.s.modes.size() * 12.5F * o + 4.0F;
               Ui.rect(ctx, this.x, ly, this.w, lh, 6.0F, DeckStyle.white(0.04F));
               Ui.stroke(ctx, this.x, ly, this.w, lh, 6.0F, 1.0F, DeckStyle.white(0.05F));

               for (int i = 0; i < this.s.modes.size(); i++) {
                  String mode = (String)this.s.modes.get(i);
                  float ry = ly + 2.0F + i * 12.5F * o;
                  boolean h2 = hoverAllowed && Ui.hover(mx, my, this.x, ry, this.w, 12.5F);
                  boolean sel = this.s.is(mode);
                  if (h2) {
                     Ui.rect(ctx, this.x + 2.0F, ry, this.w - 4.0F, 12.5F, 4.0F, 268435455);
                  }

                  Ui.textMid(
                     ctx,
                     Fonts.REGULAR,
                     Ui.ellipsize(Fonts.REGULAR, this.s.modeName(mode), 6.3F, this.w - 26.0F),
                     this.x + 8.0F,
                     ry + 6.25F,
                     6.3F,
                     sel ? -723724 : -4473925
                  );
                  if (sel) {
                     Ui.icon(ctx, "check", this.x + this.w - 13.0F, ry + 6.25F - 3.0F, 6.0F, Theme.accent(0.0F));
                  }
               }

               Ui.popAlpha();
            }
         }
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         float cy = this.y + 8.5F;
         if (this.asChips()) {
            this.layoutChips(this.w);

            for (int i = 0; i < this.chips.length; i++) {
               float[] c = this.chips[i];
               if (Ui.hover(mx, my, this.x + c[0] - 1.0F, this.y + c[1] - 1.0F, c[2] + 2.0F, 14.0F)) {
                  if (this.s.index() != i) {
                     this.s.set((String)this.s.modes.get(i));
                     ClickGuiScreen.click(true);
                  }

                  return true;
               }
            }

            return false;
         } else {
            float cw = this.dropW();
            boolean gallery = OptionGallery.supports(this.s);
            if (!Ui.hover(mx, my, this.x + this.w - cw, cy - 6.0F, cw, 12.0F) && (!gallery || button != 0 || !this.over(mx, my, 17.0F))) {
               if (this.expanded) {
                  float ly = this.y + 17.0F + 1.0F;

                  for (int i = 0; i < this.s.modes.size(); i++) {
                     if (Ui.hover(mx, my, this.x, ly + 2.0F + i * 12.5F, this.w, 12.5F)) {
                        this.s.set((String)this.s.modes.get(i));
                        this.expanded = false;
                        ClickGuiScreen.click(true);
                        return true;
                     }
                  }
               }

               return false;
            } else {
               if (button == 1) {
                  this.s.cycle(1);
               } else if (gallery) {
                  OptionGallery.open(this.s);
               } else {
                  this.expanded = !this.expanded;
               }

               ClickGuiScreen.click(true);
               return true;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Number extends DeckRows.Row {
      private static final float H = 27.0F;
      private final NumberSetting s;
      private final Anim fill;
      private boolean dragging;

      Number(NumberSetting s) {
         super(s);
         this.s = s;
         this.fill = new Anim(this.norm(), 20.0F);
      }

      private float norm() {
         float n = (float)this.s.normalized();
         return Float.isFinite(n) ? Math.max(0.0F, Math.min(1.0F, n)) : 0.0F;
      }

      @Override
      public float height(float width) {
         return 27.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float t = Math.max(0.0F, Math.min(1.0F, this.fill.to(this.norm())));
         float hv = this.hover.to((!hoverAllowed || !this.over(mx, my, 27.0F)) && !this.dragging ? 0.0F : 1.0F);
         this.background(ctx, 27.0F, hv);
         float cy = this.y + 8.5F;
         String val = this.s.format();
         float vw = Ui.width(Fonts.BOLD, val, 5.9F) + 10.0F;
         DeckRows.label(ctx, this.s.displayName(), this.x, cy, this.w - vw - 8.0F, hv * 0.7F);
         DeckStyle.chip(ctx, this.x + this.w - vw, cy - 5.5F, vw, 11.0F, hv);
         Ui.textCenter(ctx, Fonts.BOLD, val, this.x + this.w - vw / 2.0F, cy, 5.9F, this.dragging ? Theme.accent(0.0F) : Colors.lerp(-4473925, -723724, hv));
         float ty = this.y + 19.0F;
         float th = 3.0F;
         Ui.rect(ctx, this.x, ty, this.w, th, th / 2.0F, DeckStyle.white(0.09F + 0.03F * hv));
         if (t > 0.004F) {
            float fw = Math.max(th, this.w * t);
            Ui.shadow(ctx, this.x, ty, fw, th, th / 2.0F, 4.0F, DeckStyle.accent(0.0F, 0.16F + 0.2F * hv));
            Ui.gradH(ctx, this.x, ty, fw, th, th / 2.0F, Theme.accent(0.0F), Theme.accent(0.35F));
         }

         float kx = this.x + this.w * t;
         float ky = ty + th / 2.0F;
         float kr = 3.2F + 0.9F * hv + (this.dragging ? 0.5F : 0.0F);
         Ui.circleGlow(ctx, kx, ky, kr, 4.0F + 3.0F * hv, DeckStyle.accent(0.35F, 0.2F + 0.3F * hv));
         Ui.circle(ctx, kx, ky, kr, -1);
         Ui.circle(ctx, kx, ky, kr * 0.42F, Theme.accent(0.35F));
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (!this.over(mx, my, 27.0F)) {
            return false;
         } else if (button == 1) {
            this.s.reset();
            ClickGuiScreen.click(true);
            return true;
         } else if (button == 0 && my >= this.y + 12.0F) {
            this.dragging = true;
            this.mouseDragged(mx, my, false);
            return true;
         } else {
            return false;
         }
      }

      @Override
      public void mouseDragged(float mx, float my, boolean shift) {
         if (this.dragging) {
            this.s.setNormalized(Math.max(0.0F, Math.min(1.0F, (mx - this.x) / this.w)));
         }
      }

      @Override
      public void mouseReleased() {
         this.dragging = false;
      }

      @Override
      public boolean isDragging() {
         return this.dragging;
      }
   }

   @Environment(EnvType.CLIENT)
   abstract static class Row extends SettingRow {
      final Anim reveal;
      final Anim hover = new Anim(14.0F);

      Row(Setting<?> setting) {
         super(setting);
         this.reveal = new Anim(setting.isVisible() ? 1.0F : 0.0F, 13.0F);
      }

      void background(DrawContext ctx, float h, float hv) {
         if (hv > 0.01F) {
            Ui.rect(ctx, this.x - 5.0F, this.y + 0.5F, this.w + 10.0F, h - 1.0F, 5.0F, DeckStyle.white(0.04F * hv));
         }
      }

      boolean over(float mx, float my, float h) {
         return Ui.hover(mx, my, this.x - 5.0F, this.y, this.w + 10.0F, h);
      }
   }
}
