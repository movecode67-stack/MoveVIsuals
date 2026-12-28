package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.FileSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class SettingRows {
   static final float ROW = 16.0F;
   static final float LABEL = 6.6F;

   private SettingRows() {
   }

   private static void label(DrawContext ctx, String text, float x, float cy, float maxW, float hover) {
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, text, 6.6F, Math.max(10.0F, maxW)), x, cy, 6.6F, Colors.lerp(-5987164, -921103, hover * 0.7F));
   }

   @Environment(EnvType.CLIENT)
   public static final class Bool extends SettingRow {
      private final BoolSetting s;
      private final Anim knob;
      private final Anim hover = new Anim(14.0F);

      public Bool(BoolSetting s) {
         super(s);
         this.s = s;
         this.knob = new Anim(s.on() ? 1.0F : 0.0F, 16.0F);
      }

      @Override
      public float height(float width) {
         return 16.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float k = this.knob.to(this.s.on() ? 1.0F : 0.0F);
         float hv = this.hover.to(hoverAllowed && Ui.hover(mx, my, this.x, this.y, this.w, 16.0F) ? 1.0F : 0.0F);
         SettingRows.label(ctx, this.s.displayName(), this.x, this.y + 8.0F, this.w - 26.0F, hv);
         MenuStyle.toggle(ctx, this.x + this.w - 17.0F, this.y + 8.0F - 4.25F, 17.0F, 8.5F, k, hv);
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (button == 0 && Ui.hover(mx, my, this.x, this.y, this.w, 16.0F)) {
            this.s.toggle();
            ClickGuiScreen.click(this.s.on());
            return true;
         } else {
            return false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Color extends SettingRow {
      private static final float PICK_H = 50.0F;
      private final ColorSetting s;
      private final Anim open = new Anim(14.0F);
      private boolean expanded;
      private int drag;
      private float hue;
      private float sat;
      private float val;

      public Color(ColorSetting s) {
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

      @Override
      public float height(float width) {
         return 16.0F + this.open.get() * 90.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float o = this.open.to(this.expanded ? 1.0F : 0.0F);
         float cy = this.y + 8.0F;
         boolean hv = hoverAllowed && Ui.hover(mx, my, this.x, this.y, this.w, 16.0F);
         SettingRows.label(ctx, this.s.displayName(), this.x, cy, this.w - 40.0F, hv ? 1.0F : 0.0F);
         float sx = this.x + this.w - 18.0F;
         float sy = cy - 4.5F;
         checker(ctx, sx, sy, 18.0F, 9.0F);
         Ui.rect(ctx, sx, sy, 18.0F, 9.0F, 3.5F, this.s.color(0.0F));
         Ui.stroke(ctx, sx, sy, 18.0F, 9.0F, 3.5F, 1.0F, 788529151);
         if (this.s.followsTheme()) {
            Ui.icon(ctx, "palette", sx - 11.0F, cy - 3.5F, 7.0F, MenuStyle.windowAccentDim());
         }

         if (!(o < 0.01F)) {
            Ui.pushAlpha(o);
            float py = this.y + 16.0F + 2.0F;
            int hueColor = Colors.hsv(this.hue, 1.0F, 1.0F, 255);
            Ui.rect4(ctx, this.x, py, this.w, 50.0F, 5.0F, -1, hueColor, -16777216, -16777216);
            Ui.stroke(ctx, this.x, py, this.w, 50.0F, 5.0F, 1.0F, 587202559);
            float kx = this.x + this.sat * this.w;
            float ky = py + (1.0F - this.val) * 50.0F;
            Ui.ring(ctx, kx, ky, 3.4F, 1.5F, -1);
            Ui.ring(ctx, kx, ky, 4.8F, 0.8F, 1711276032);
            float hy = py + 50.0F + 6.0F;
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

            Ui.circle(ctx, this.x + this.hue * this.w, hy + 2.5F, 3.6F, -1);
            Ui.circle(ctx, this.x + this.hue * this.w, hy + 2.5F, 2.3F, hueColor);
            float ay = hy + 10.0F;
            checker(ctx, this.x, ay, this.w, 5.0F);
            int base = this.s.get() | 0xFF000000;
            Ui.gradH(ctx, this.x, ay, this.w, 5.0F, 2.5F, base & 16777215, base);
            Ui.circle(ctx, this.x + Colors.alpha(this.s.get()) / 255.0F * this.w, ay + 2.5F, 3.6F, -1);
            float fy = ay + 10.0F;
            boolean ft = this.s.followsTheme();
            Ui.rect(ctx, this.x, fy, 10.0F, 10.0F, 3.0F, ft ? MenuStyle.windowAccent() : 335544319);
            if (ft) {
               Ui.icon(ctx, "check", this.x + 2.0F, fy + 2.0F, 6.0F, -15395563);
            }

            Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.follow_theme"), this.x + 14.0F, fy + 5.0F, 6.2F, -5987164);
            Ui.textRight(ctx, Fonts.BOLD, String.format("#%08X", new Object[]{this.s.get()}), this.x + this.w, fy + 5.0F, 5.8F, -9342607);
            Ui.popAlpha();
         }
      }

      private static void checker(DrawContext ctx, float x, float y, float w, float h) {
         Ui.rect(ctx, x, y, w, h, Math.min(3.5F, h / 2.0F), -13948117);
         int n = (int)(w / 3.0F);

         for (int i = 0; i < n; i++) {
            if (i % 2 == 0) {
               Ui.rect(ctx, x + i * 3.0F, y, 3.0F, h / 2.0F, 0.0F, 587202559);
            } else {
               Ui.rect(ctx, x + i * 3.0F, y + h / 2.0F, 3.0F, h / 2.0F, 0.0F, 587202559);
            }
         }
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (Ui.hover(mx, my, this.x, this.y, this.w, 16.0F)) {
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

            float py = this.y + 16.0F + 2.0F;
            float hy = py + 50.0F + 6.0F;
            float ay = hy + 10.0F;
            float fy = ay + 10.0F;
            if (Ui.hover(mx, my, this.x, py, this.w, 50.0F)) {
               this.drag = 1;
            } else if (Ui.hover(mx, my, this.x - 3.0F, hy - 2.0F, this.w + 6.0F, 9.0F)) {
               this.drag = 2;
            } else {
               if (!Ui.hover(mx, my, this.x - 3.0F, ay - 2.0F, this.w + 6.0F, 9.0F)) {
                  if (Ui.hover(mx, my, this.x, fy, 90.0F, 10.0F)) {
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
            float py = this.y + 16.0F + 2.0F;
            float t = Math.max(0.0F, Math.min(1.0F, (mx - this.x) / this.w));
            int a = Colors.alpha(this.s.get());
            if (this.drag == 1) {
               this.sat = t;
               this.val = 1.0F - Math.max(0.0F, Math.min(1.0F, (my - py) / 50.0F));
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
   public static final class Mode extends SettingRow {
      private static final float SEG = 5.8F;
      private static final float ITEM = 12.0F;
      private final ModeSetting s;
      private final Anim selX = new Anim(18.0F);
      private final Anim selW = new Anim(18.0F);
      private final Anim open = new Anim(14.0F);
      private boolean expanded;
      private boolean first = true;
      private int cachedCount = -1;
      private float cachedWidth = -1.0F;
      private boolean segmentedCache;

      public Mode(ModeSetting s) {
         super(s);
         this.s = s;
      }

      private float segW(int i) {
         return Ui.width(Fonts.BOLD, this.s.modeName((String)this.s.modes.get(i)), 5.8F) + 11.0F;
      }

      private float segTotal() {
         float total = 0.0F;

         for (int i = 0; i < this.s.modes.size(); i++) {
            total += this.segW(i);
         }

         return total;
      }

      private boolean segmented() {
         int n = this.s.modes.size();
         if (n != this.cachedCount || this.w != this.cachedWidth) {
            this.cachedCount = n;
            this.cachedWidth = this.w;
            float labelW = Ui.width(Fonts.REGULAR, this.s.displayName(), 6.6F);
            this.segmentedCache = !(this.s instanceof FileSetting)
               && n >= 2
               && n <= 4
               && this.segTotal() + 3.0F <= this.w - Math.min(labelW, this.w * 0.4F) - 10.0F;
            if (n == 0) {
               this.expanded = false;
            }
         }

         return this.segmentedCache;
      }

      private float chipW() {
         float max = 0.0F;

         for (String m : this.s.modes) {
            max = Math.max(max, Ui.width(Fonts.BOLD, this.s.modeName(m), 6.0F));
         }

         return Math.min(this.w * 0.56F, Math.max(44.0F, max + 22.0F));
      }

      @Override
      public float height(float width) {
         if (this.segmented()) {
            return 16.0F;
         }

         if (OptionGallery.supports(this.s)) {
            return 16.0F;
         }

         float o = this.open.get();
         if (!Float.isFinite(o)) {
            this.open.snap(0.0F);
            o = 0.0F;
         }

         return 16.0F + o * (this.s.modes.size() * 12.0F + 6.0F);
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float cy = this.y + 8.0F;
         if (this.segmented()) {
            int n = this.s.modes.size();
            float total = this.segTotal();
            float sx = this.x + this.w - total - 1.5F;
            SettingRows.label(ctx, this.s.displayName(), this.x, cy, sx - this.x - 8.0F, 0.0F);
            Ui.rect(ctx, sx - 1.5F, cy - 5.5F, total + 3.0F, 11.0F, 4.5F, 201326591);
            float off = 0.0F;
            float curX = 0.0F;
            float curW = 0.0F;

            for (int i = 0; i < n; i++) {
               if (this.s.index() == i) {
                  curX = off;
                  curW = this.segW(i);
               }

               off += this.segW(i);
            }

            if (this.first) {
               this.selX.snap(curX);
               this.selW.snap(curW);
               this.first = false;
            }

            float px = this.selX.to(curX);
            float pw = this.selW.to(curW);
            Ui.rect(ctx, sx + px, cy - 4.0F, pw, 8.0F, 3.5F, 402653183);
            off = 0.0F;

            for (int i = 0; i < n; i++) {
               float sw = this.segW(i);
               boolean hv = hoverAllowed && Ui.hover(mx, my, sx + off, cy - 5.5F, sw, 11.0F);
               boolean cur = this.s.index() == i;
               Ui.textCenter(
                  ctx, Fonts.BOLD, this.s.modeName((String)this.s.modes.get(i)), sx + off + sw / 2.0F, cy, 5.8F, cur ? -921103 : (hv ? -5987164 : -9342607)
               );
               off += sw;
            }
         } else {
            boolean gallery = OptionGallery.supports(this.s);
            if (gallery) {
               this.expanded = false;
            }

            float o = this.open.to(this.expanded ? 1.0F : 0.0F);
            float cw = this.chipW();
            float cx = this.x + this.w - cw;
            boolean hv = hoverAllowed && Ui.hover(mx, my, cx, cy - 5.5F, cw, 11.0F);
            SettingRows.label(ctx, this.s.displayName(), this.x, cy, cx - this.x - 8.0F, 0.0F);
            Ui.rect(ctx, cx, cy - 5.5F, cw, 11.0F, 4.0F, !hv && !this.expanded ? 201326591 : 335544319);
            String cur = this.s.modes.isEmpty() ? Lang.get("wifi.ui.none") : this.s.modeName(this.s.get());
            Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, cur, 6.0F, cw - 20.0F), cx + 6.0F, cy, 6.0F, -921103);
            if (gallery) {
               Ui.icon(ctx, "layers", cx + cw - 11.0F, cy - 3.5F, 7.0F, hv ? MenuStyle.windowAccent() : -9342607);
            } else {
               Ui.push(ctx);
               Ui.translate(ctx, cx + cw - 8.0F, cy);
               Ui.rotate(ctx, (float)(o * Math.PI / 2.0));
               Ui.icon(ctx, "chevron_right", -3.0F, -3.0F, 6.0F, -9342607);
               Ui.pop(ctx);
            }

            if (o > 0.01F) {
               Ui.pushAlpha(o);
               float ly = this.y + 16.0F + 1.0F;
               float lh = this.s.modes.size() * 12.0F * o + 4.0F;
               Ui.rect(ctx, this.x, ly, this.w, lh, 5.0F, 167772159);
               Ui.stroke(ctx, this.x, ly, this.w, lh, 5.0F, 1.0F, 167772159);

               for (int i = 0; i < this.s.modes.size(); i++) {
                  String mode = (String)this.s.modes.get(i);
                  float ry = ly + 2.0F + i * 12.0F * o;
                  boolean h2 = hoverAllowed && Ui.hover(mx, my, this.x, ry, this.w, 12.0F);
                  boolean sel = this.s.is(mode);
                  if (h2) {
                     Ui.rect(ctx, this.x + 2.0F, ry, this.w - 4.0F, 12.0F, 4.0F, 201326591);
                  }

                  Ui.textMid(
                     ctx,
                     Fonts.REGULAR,
                     Ui.ellipsize(Fonts.REGULAR, this.s.modeName(mode), 6.3F, this.w - 26.0F),
                     this.x + 8.0F,
                     ry + 6.0F,
                     6.3F,
                     sel ? -921103 : -5987164
                  );
                  if (sel) {
                     Ui.icon(ctx, "check", this.x + this.w - 13.0F, ry + 6.0F - 3.0F, 6.0F, MenuStyle.windowAccent());
                  }
               }

               Ui.popAlpha();
            }
         }
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         float cy = this.y + 8.0F;
         if (this.segmented()) {
            float sx = this.x + this.w - this.segTotal() - 1.5F;
            float off = 0.0F;

            for (int i = 0; i < this.s.modes.size(); i++) {
               float sw = this.segW(i);
               if (Ui.hover(mx, my, sx + off, cy - 6.0F, sw, 12.0F)) {
                  this.s.set((String)this.s.modes.get(i));
                  ClickGuiScreen.click(true);
                  return true;
               }

               off += sw;
            }

            return false;
         } else {
            float cw = this.chipW();
            boolean gallery = OptionGallery.supports(this.s);
            if (Ui.hover(mx, my, this.x + this.w - cw, cy - 6.0F, cw, 12.0F)) {
               if (button == 1) {
                  this.s.cycle(1);
               } else if (gallery) {
                  OptionGallery.open(this.s);
               } else {
                  this.expanded = !this.expanded;
               }

               ClickGuiScreen.click(true);
               return true;
            } else {
               if (this.expanded) {
                  float ly = this.y + 16.0F + 1.0F;

                  for (int i = 0; i < this.s.modes.size(); i++) {
                     if (Ui.hover(mx, my, this.x, ly + 2.0F + i * 12.0F, this.w, 12.0F)) {
                        this.s.set((String)this.s.modes.get(i));
                        this.expanded = false;
                        ClickGuiScreen.click(true);
                        return true;
                     }
                  }
               }

               return false;
            }
         }
      }

      @Override
      public boolean mouseScrolled(float mx, float my, double amount) {
         if (Ui.hover(mx, my, this.x + this.w * 0.4F, this.y, this.w * 0.6F, 16.0F)) {
            this.s.cycle(amount > 0.0 ? -1 : 1);
            return true;
         } else {
            return false;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Number extends SettingRow {
      private final NumberSetting s;
      private final Anim fill;
      private final Anim hover = new Anim(14.0F);
      private boolean dragging;

      public Number(NumberSetting s) {
         super(s);
         this.s = s;
         this.fill = new Anim((float)s.normalized(), 18.0F);
      }

      private float sliderW() {
         return Math.min(78.0F, this.w * 0.4F);
      }

      private float sliderX() {
         return this.x + this.w - this.sliderW() - 3.0F;
      }

      @Override
      public float height(float width) {
         return 16.0F;
      }

      @Override
      public void render(DrawContext ctx, float mx, float my, boolean hoverAllowed) {
         float t = this.fill.to((float)this.s.normalized());
         float sx = this.sliderX();
         float sw = this.sliderW();
         float cy = this.y + 8.0F;
         boolean over = hoverAllowed && Ui.hover(mx, my, sx - 4.0F, this.y, sw + 8.0F, 16.0F);
         float hv = this.hover.to(!over && !this.dragging ? 0.0F : 1.0F);
         String val = this.s.format();
         float vw = Ui.width(Fonts.BOLD, val, 6.0F);
         SettingRows.label(ctx, this.s.displayName(), this.x, cy, sx - this.x - vw - 14.0F, this.hover.get() * 0.5F);
         Ui.textRight(ctx, Fonts.BOLD, val, sx - 7.0F, cy, 6.0F, Colors.lerp(-3092272, -921103, hv));
         Ui.rect(ctx, sx, cy - 0.65F, sw, 1.3F, 0.65F, Colors.withAlpha(16777215, 0.13F + 0.05F * hv));
         if (t > 0.002F) {
            Ui.rect(ctx, sx, cy - 0.65F, sw * t, 1.3F, 0.65F, Colors.withAlpha(15066597, 0.85F));
         }

         float kx = sx + sw * t;
         Ui.shadow(ctx, kx - 3.0F, cy - 3.0F, 6.0F, 6.0F, 3.0F, 4.0F + 2.0F * hv, Colors.withAlpha(0, 0.5F));
         Ui.circle(ctx, kx, cy, 2.9F + 0.6F * hv, -460552);
      }

      @Override
      public boolean mouseClicked(float mx, float my, int button) {
         if (button == 0 && Ui.hover(mx, my, this.sliderX() - 5.0F, this.y, this.sliderW() + 10.0F, 16.0F)) {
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
            this.s.setNormalized(Math.max(0.0F, Math.min(1.0F, (mx - this.sliderX()) / this.sliderW())));
         }
      }

      @Override
      public void mouseReleased() {
         this.dragging = false;
      }

      @Override
      public boolean mouseScrolled(float mx, float my, double amount) {
         if (Ui.hover(mx, my, this.x, this.y, this.w, 16.0F)) {
            double step = this.s.step > 0.0 ? this.s.step : (this.s.max - this.s.min) / 100.0;
            this.s.set(this.s.get() + Math.signum(amount) * step);
            return true;
         } else {
            return false;
         }
      }

      @Override
      public boolean isDragging() {
         return this.dragging;
      }
   }
}
