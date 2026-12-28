package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Keys;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.core.util.Spring;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.Previews;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.IntConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class DeckScreen extends CompatScreen {
   private static final float BASE_W = 960.0F;
   private static final float BASE_H = 540.0F;
   private static final float MARGIN = 46.0F;
   private static final float BAR_Y = 15.0F;
   private static final float BAR_H = 24.0F;
   private static final float HEAD_Y = 66.0F;
   private static final float GRID_TOP = 98.0F;
   private static final float TW = 138.0F;
   private static final float TH = 98.0F;
   private static final float GAP = 10.0F;
   private static final float TILE_R = 11.0F;
   private static final float DOCK_H = 40.0F;
   private static final float DOCK_ITEM = 26.0F;
   private static final float DOCK_GAP = 7.0F;
   private static final float DOCK_PAD = 9.0F;
   private static final float DOCK_BOTTOM = 14.0F;
   private static final float DRAWER_W = 250.0F;
   private static final float DRAWER_TOP = 52.0F;
   private static final float PAD = 14.0F;
   private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
   private static Category lastCategory = Category.AMBIENCE;
   private final ConfigProfilesPanel configs = new ConfigProfilesPanel();
   private boolean configsOpen;
   private static ModuleFilter lastFilter = ModuleFilter.ALL;
   private Category category = lastCategory;
   private ModuleFilter filter = lastFilter;
   private String search = "";
   private final SearchEdit searchEdit = new SearchEdit();
   private boolean searchFocused;
   private Module binding;
   private final Anim open = new Anim(0.0F, 9.0F);
   private boolean closing;
   private final long openedNanos = System.nanoTime();
   private static final long OPEN_CHAR_GRACE_NANOS = 150000000L;
   private float s = 1.0F;
   private float lw = 960.0F;
   private float lh = 540.0F;
   private float mx;
   private float my;
   private final List<DeckScreen.Hit> hits = new ArrayList();
   private float clickX;
   private float clickY;
   private final Map<Module, DeckScreen.Tile> tiles = new HashMap();
   private int cols = 5;
   private float gridX = 46.0F;
   private float gridW = 730.0F;
   private float gridBottom = 400.0F;
   private final Anim scroll = new Anim(0.0F, 16.0F);
   private float scrollTarget;
   private float scrollMax;
   private float scrollShown;
   private final Anim scrollBar = new Anim(0.0F, 9.0F);
   private final Spring headX = new Spring(46.0F, 230.0F, 27.0F);
   private final Spring headW = new Spring(730.0F, 230.0F, 27.0F);
   private boolean headSnapped;
   private final Anim titleFade = new Anim(0.0F, 9.0F);
   private final Spring filterX = new Spring(0.0F, 340.0F, 30.0F);
   private final Spring filterW = new Spring(0.0F, 340.0F, 30.0F);
   private boolean filterSnapped;
   private final Anim emptyFade = new Anim(0.0F, 8.0F);
   private final Anim searchFocus = new Anim(0.0F, 14.0F);
   private final Spring searchW = new Spring(190.0F, 260.0F, 26.0F);
   private final Anim statusW = new Anim(0.0F, 12.0F);
   private final Anim bindHint = new Anim(0.0F, 12.0F);
   private Module drawer;
   private Module drawerShown;
   private Previewable drawerPreview;
   private final Spring drawerPos = new Spring(0.0F, 200.0F, 25.0F);
   private final Anim drawerFade = new Anim(0.0F, 10.0F);
   private final Anim liveFade = new Anim(0.0F, 8.0F);
   private final Anim drawerScroll = new Anim(0.0F, 16.0F);
   private float drawerScrollTarget;
   private float drawerScrollMax;
   private final List<DeckScreen.Group> groups = new ArrayList();
   private float drawerX = 960.0F;
   private float drawerH = 400.0F;
   private float listTop;
   private float listBottom;
   private SettingRow dragRow;
   private final Anim headSwitch = new Anim(0.0F, 15.0F);
   private final Anim closeHover = new Anim(14.0F);
   private final Anim keyHover = new Anim(14.0F);
   private final Anim editHover = new Anim(14.0F);
   private final Anim stateHover = new Anim(14.0F);
   private final Map<String, Anim> dockScale = new HashMap();
   private final Spring dockCenter = new Spring(480.0F, 200.0F, 25.0F);
   private boolean dockSnapped;
   private final Spring pillX = new Spring(0.0F, 250.0F, 23.0F);
   private final Spring pillSize = new Spring(26.0F, 250.0F, 23.0F);
   private boolean pillSnapped;
   private final Anim pillAlpha = new Anim(1.0F, 12.0F);
   private final Spring tipX = new Spring(0.0F, 300.0F, 28.0F);
   private final Anim tipFade = new Anim(0.0F, 14.0F);
   private String tipText = "";
   private float dockLeft;
   private float dockRight = 480.0F;
   private float dockTop = 540.0F;
   private final Anim auroraX = new Anim(0.0F, 2.5F);
   private final Anim auroraY = new Anim(0.0F, 2.5F);
   private final Spring glowX = new Spring(480.0F, 90.0F, 17.0F);
   private final Spring glowY = new Spring(270.0F, 90.0F, 17.0F);
   private String hoverTip;
   private float hoverTime;

   public DeckScreen() {
      super(Text.literal("MoveVisuals"));
   }

   private ClickGuiModule cfg() {
      return Wifi.modules().get(ClickGuiModule.class);
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
      ClickGuiModule c = this.cfg();
      if (c.blur.on() && this.client != null && this.client.world != null && !LivePreview.active()) {
         this.blur(ctx, delta);
      }

      if (c.dim.on()) {
         float a = Easing.outCubic(this.open.get()) * (1.0F - this.liveFade.get());
         Ui.gradV(ctx, 0.0F, 0.0F, this.width, this.height, 0.0F, Colors.withAlpha(394758, 0.5F * a), Colors.withAlpha(197640, 0.74F * a));
      }
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      int galleryX = mouseX;
      int galleryY = mouseY;
      if (OptionGallery.active()) {
         mouseX = -10000;
         mouseY = -10000;
      }

      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      ClickGuiModule c = this.cfg();
      if (!c.style.is("deck")) {
         if (this.client != null) {
            this.client.setScreen(new ClickGuiScreen());
         }
      } else {
         this.open.setSpeed(9.0F * c.animSpeed.f());
         float p = this.open.to(this.closing ? 0.0F : 1.0F);
         if (this.closing && p < 0.02F) {
            this.closeNow();
         } else {
            float e = Easing.outCubic(p);
            this.s = c.scale.f() * Math.min(this.width / 960.0F, this.height / 540.0F);
            this.s = Math.max(0.3F, Math.min(this.s, Math.min(this.width / 560.0F, this.height / 340.0F)));
            this.lw = this.width / this.s;
            this.lh = this.height / this.s;
            this.mx = mouseX / this.s;
            this.my = mouseY / this.s;
            this.hits.clear();
            this.hoverTip = null;
            Ui.push(ctx);
            Ui.scale(ctx, this.s, this.s);
            if (this.closing) {
               float k = 0.985F + 0.015F * e;
               Ui.translate(ctx, this.lw / 2.0F, this.lh / 2.0F);
               Ui.scale(ctx, k, k);
               Ui.translate(ctx, -this.lw / 2.0F, -this.lh / 2.0F);
            }

            Ui.pushAlpha(e);
            this.layout();
            Module liveMod = LivePreview.module();
            if (liveMod != null && this.drawer != liveMod) {
               if (this.drawer != null && LivePreview.supports(this.drawer)) {
                  LivePreview.start(this.drawer);
               } else {
                  LivePreview.stop();
               }
            }

            float lv = Easing.smooth(this.liveFade.to(LivePreview.active() ? 1.0F : 0.0F));
            if (LivePreview.active()) {
               LivePreview.frame(Math.max(0.15F, this.drawerX * this.s / Math.max(1.0F, this.width) / 2.0F));
            }

            if (lv < 0.99F) {
               Ui.pushAlpha(1.0F - lv);
               this.drawAurora(ctx);
               if (this.configsOpen) {
                  this.configs.draw(ctx, 46.0F, 66.0F, this.lw - 92.0F, this.lh - 66.0F - 70.0F, this.mx, this.my, true);
               } else {
                  this.drawHeader(ctx);
                  this.drawGrid(ctx);
               }

               this.drawTopBar(ctx, e);
               Ui.popAlpha();
            }

            this.drawDrawer(ctx);
            if (lv < 0.99F) {
               Ui.pushAlpha(1.0F - lv);
               this.drawDock(ctx, p);
               Ui.popAlpha();
            }

            if (lv > 0.01F) {
               this.drawLive(ctx, lv);
            }

            this.drawTooltip(ctx);
            Ui.popAlpha();
            Ui.pop(ctx);
            OptionGallery.render(ctx, this.width, this.height, galleryX, galleryY);
         }
      }
   }

   private void layout() {
      float inset = this.drawer != null ? 268.0F : 0.0F;
      float avail = this.lw - inset - 92.0F;
      this.cols = Math.max(1, Math.min(6, (int)Math.floor((avail + 10.0F) / 148.0F)));
      this.gridW = this.cols * 138.0F + (this.cols - 1) * 10.0F;
      this.gridX = 46.0F + Math.max(0.0F, (avail - this.gridW) / 2.0F);
      this.gridBottom = this.lh - 14.0F - 40.0F - 16.0F;
   }

   private void hit(float x, float y, float w, float h, IntConsumer action) {
      if (w > 0.0F && h > 0.0F) {
         this.hits.add(new DeckScreen.Hit(x, y, w, h, action));
      }
   }

   private static float sin(float v) {
      return (float)Math.sin(v);
   }

   private void drawAurora(DrawContext ctx) {
      float gx = this.glowX.to(this.mx);
      float gy = this.glowY.to(this.my);
      if (this.cfg().aurora.on()) {
         float t = Frame.timeF();
         float big = Math.max(this.lw, this.lh);
         float ox = this.auroraX.to((this.mx / this.lw - 0.5F) * -30.0F);
         float oy = this.auroraY.to((this.my / this.lh - 0.5F) * -20.0F);
         blob(ctx, this.lw * (0.18F + 0.07F * sin(t * 0.21F)) + ox, this.lh * (0.24F + 0.1F * sin(t * 0.17F + 1.3F)) + oy, big * 0.21F, Theme.a(), 0.22F);
         blob(
            ctx,
            this.lw * (0.84F + 0.06F * sin(t * 0.19F + 2.1F)) + ox * 1.6F,
            this.lh * (0.76F + 0.08F * sin(t * 0.23F)) + oy * 1.6F,
            big * 0.23F,
            Theme.b(),
            0.2F
         );
         blob(
            ctx,
            this.lw * (0.56F + 0.12F * sin(t * 0.11F + 2.0F)) + ox * 0.6F,
            this.lh * (0.06F + 0.06F * sin(t * 0.15F + 0.6F)) + oy * 0.6F,
            big * 0.16F,
            Theme.mix(0.5F),
            0.15F
         );
         blob(
            ctx,
            this.lw * (0.1F + 0.05F * sin(t * 0.13F + 4.0F)) + ox * 1.2F,
            this.lh * (0.92F + 0.05F * sin(t * 0.18F + 3.0F)) + oy * 1.2F,
            big * 0.15F,
            Theme.b(),
            0.11F
         );
         Ui.circleGlow(ctx, gx, gy, 6.0F, 80.0F, DeckStyle.accent(0.0F, 0.085F));
      }
   }

   private static void blob(DrawContext ctx, float cx, float cy, float r, int color, float alpha) {
      Ui.circleGlow(ctx, cx, cy, r * 0.3F, Math.min(480.0F, r), Colors.withAlpha(color, alpha));
   }

   private void drawTopBar(DrawContext ctx, float e) {
      Ui.push(ctx);
      Ui.translate(ctx, 0.0F, (1.0F - e) * -16.0F);
      float cy = 27.0F;
      float bx = 46.0F;
      MenuStyle.logo(ctx, bx - 1.0F, 13.0F, 28.0F);
      Ui.textMid(ctx, Fonts.DISPLAY, "Move", bx + 24.0F + 8.0F, cy - 3.6F, 11.5F, -723724);
      MenuStyle.caps(ctx, Fonts.BOLD, "VISUALS", bx + 24.0F + 8.4F, cy + 7.4F, 4.3F, 1.55F, -4473925);
      float vx = bx + 24.0F + 8.0F + Ui.width(Fonts.DISPLAY, "Move", 11.5F) + 6.0F;
      float vcy = cy - 3.6F;
      float vw = MenuStyle.versionTagWidth();
      boolean hv = vw > 0.0F && Ui.hover(this.mx, this.my, vx, vcy - 4.5F, vw, 9.0F);
      MenuStyle.versionTag(ctx, vx, vcy, Theme.accent(0.0F), hv);
      if (hv) {
         this.hoverTip = MenuStyle.versionTip();
      }

      float langX = vx + vw + 10.0F;
      LanguageSwitch.draw(ctx, langX, cy - 10.0F, 56.0F, 20.0F, this.mx, this.my);
      this.hit(langX, cy - 10.0F, 56.0F, 20.0F, b -> {
         if (b == 0) {
            Lang.choose(this.clickX < langX + 28.0F);

            for (DeckScreen.Tile t : this.tiles.values()) {
               t.description = null;
            }

            if (this.drawer != null) {
               this.rebuildGroups(this.drawer);
            }
         }
      });
      float f = this.searchFocus.to(this.searchFocused ? 1.0F : 0.0F);
      float maxSearch = Math.max(145.0F, this.lw - 416.0F);
      float sw = Math.min(maxSearch, this.searchW.to(!this.searchFocused && this.search.isEmpty() ? 190.0F : 240.0F));
      float sh = 22.0F;
      float sx = this.lw / 2.0F - sw / 2.0F;
      float sy = cy - sh / 2.0F;
      boolean hs = Ui.hover(this.mx, this.my, sx, sy, sw, sh);
      if (f > 0.01F) {
         Ui.shadow(ctx, sx, sy, sw, sh, sh / 2.0F, 9.0F, DeckStyle.accent(0.0F, 0.26F * f));
      }

      DeckStyle.glass(ctx, sx, sy, sw, sh, sh / 2.0F, 0.86F, 0.6F);
      Ui.stroke(ctx, sx, sy, sw, sh, sh / 2.0F, 1.0F, Colors.lerp(DeckStyle.white(hs ? 0.1F : 0.0F), DeckStyle.accent(0.0F, 0.75F), f));
      Ui.icon(ctx, "search", sx + 8.0F, cy - 4.0F, 8.0F, Colors.lerp(-8026747, Theme.accent(0.0F), f));
      boolean blink = this.searchFocused && !this.searchEdit.selected() && Frame.time() % 1.0 < 0.55;
      if (this.search.isEmpty()) {
         float hint = this.searchFocused ? 0.0F : Ui.width(Fonts.BOLD, "Ctrl F", 5.0F) + 16.0F;
         String ph = Ui.ellipsize(Fonts.REGULAR, Lang.get("wifi.ui.search"), 6.5F, sw - 26.0F - hint);
         Ui.textMid(ctx, Fonts.REGULAR, ph, sx + 21.0F, cy, 6.5F, -8026747);
         if (!this.searchFocused) {
            float kw = Ui.width(Fonts.BOLD, "Ctrl F", 5.0F) + 8.0F;
            Ui.rect(ctx, sx + sw - kw - 6.0F, cy - 5.0F, kw, 10.0F, 3.5F, 268435455);
            Ui.textCenter(ctx, Fonts.BOLD, "Ctrl F", sx + sw - 6.0F - kw / 2.0F, cy, 5.0F, -8026747);
         }

         if (blink) {
            Ui.rect(ctx, sx + 21.0F, cy - 4.5F, 0.8F, 9.0F, 0.0F, Theme.accent(0.0F));
         }
      } else {
         String shown = Ui.ellipsize(Fonts.REGULAR, this.search, 6.8F, sw - 42.0F);
         this.searchEdit.highlight(ctx, shown, sx + 21.0F, cy, 6.8F);
         float tw = Ui.textMid(ctx, Fonts.REGULAR, shown, sx + 21.0F, cy, 6.8F, -723724);
         if (blink) {
            Ui.rect(ctx, sx + 22.0F + tw, cy - 4.5F, 0.8F, 9.0F, 0.0F, Theme.accent(0.0F));
         }

         boolean hc = Ui.hover(this.mx, this.my, sx + sw - 18.0F, sy, 18.0F, sh);
         Ui.circle(ctx, sx + sw - 11.0F, cy, 5.5F, hc ? 452984831 : 268435455);
         Ui.icon(ctx, "close", sx + sw - 13.5F, cy - 2.5F, 5.0F, hc ? -723724 : -8026747);
      }

      this.hit(sx, sy, sw, sh, b -> {
         this.configsOpen = false;
         this.searchFocused = true;
      });
      if (!this.search.isEmpty()) {
         this.hit(sx + sw - 18.0F, sy, 18.0F, sh, b -> {
            this.setSearch("");
            this.searchFocused = true;
         });
      }

      String on = Integer.toString(Wifi.modules().enabledCount());
      String total = " / " + Wifi.modules().toggleableCount();
      String fps = Integer.toString(this.client != null ? this.client.getCurrentFps() : 0);
      String time = LocalTime.now().format(CLOCK);
      float modulesW = Math.max(26.0F, Ui.width(Fonts.BOLD, on + total, 7.0F)) + 23.0F;
      float fpsW = Math.max(Ui.width(Fonts.BOLD, fps, 7.0F), Ui.width(Fonts.BOLD, "000", 7.0F)) + 37.0F;
      float timeW = Ui.width(Fonts.BOLD, "00:00", 6.8F) + 29.0F;
      float want = modulesW + fpsW + timeW;
      if (this.statusW.get() <= 0.0F) {
         this.statusW.snap(want);
      }

      float stw = this.statusW.to(want);
      float stx = this.lw - 46.0F - stw;
      float r = sh / 2.0F;
      Ui.shadow(ctx, stx, sy + 2.0F, stw, sh, r, 9.0F, DeckStyle.black(0.32F));
      Ui.gradV(ctx, stx, sy, stw, sh, r, -131388629, -267053803);
      Ui.stroke(ctx, stx, sy, stw, sh, r, 1.0F, DeckStyle.white(0.15F));
      Ui.pushScissor(ctx, stx + 2.0F, sy, stw - 4.0F, sh);
      boolean statusHover = Ui.hover(this.mx, this.my, stx, sy, modulesW, sh);
      boolean enabledFilter = this.filter == ModuleFilter.ENABLED;
      Ui.rect(
         ctx,
         stx + 4.0F,
         sy + 3.0F,
         modulesW - 7.0F,
         sh - 6.0F,
         8.0F,
         !enabledFilter && !statusHover ? 134217728 : DeckStyle.accent(0.0F, enabledFilter ? 0.18F : 0.12F)
      );
      Ui.circleGlow(ctx, stx + 12.0F, cy, 2.0F, 5.0F, DeckStyle.accent(0.0F, 0.42F));
      Ui.circle(ctx, stx + 12.0F, cy, 1.8F, Theme.accent(0.0F));
      float tx = stx + 19.0F;
      tx += Ui.textMid(ctx, Fonts.BOLD, on, tx, cy, 7.0F, -723724);
      Ui.textMid(ctx, Fonts.BOLD, total, tx, cy, 6.4F, -4473925);
      float split = stx + modulesW;
      Ui.rect(ctx, split, cy - 5.0F, 0.8F, 10.0F, 0.4F, DeckStyle.white(0.18F));
      Ui.icon(ctx, "gauge", split + 8.0F, cy - 3.5F, 7.0F, Theme.accent(0.14F));
      tx = split + 19.0F;
      tx += Ui.textMid(ctx, Fonts.BOLD, fps, tx, cy, 7.0F, -723724);
      Ui.textMid(ctx, Fonts.BOLD, "FPS", tx + 3.0F, cy + 0.25F, 5.2F, -4473925);
      split += fpsW;
      Ui.rect(ctx, split, cy - 5.0F, 0.8F, 10.0F, 0.4F, DeckStyle.white(0.18F));
      Ui.icon(ctx, "clock", split + 8.0F, cy - 3.5F, 7.0F, -4473925);
      Ui.textMid(ctx, Fonts.BOLD, time, split + 19.0F, cy, 6.8F, -723724);
      Ui.popScissor(ctx);
      if (statusHover) {
         this.hoverTip = Lang.get("wifi.ui.status_modules");
      }

      this.hit(stx, sy, modulesW, sh, b -> {
         if (b == 0) {
            this.setFilter(enabledFilter ? ModuleFilter.ALL : ModuleFilter.ENABLED);
         }
      });
      float bh = this.bindHint.to(this.binding != null ? 1.0F : 0.0F);
      if (bh > 0.01F) {
         String txt = Lang.get("wifi.ui.press_key");
         float bw = Ui.width(Fonts.REGULAR, txt, 6.4F) + 30.0F;
         float hx = this.lw / 2.0F - bw / 2.0F;
         float hy = 47.0F - (1.0F - bh) * 5.0F;
         Ui.pushAlpha(bh);
         DeckStyle.glass(ctx, hx, hy, bw, 18.0F, 9.0F, 0.94F, 0.8F);
         Ui.stroke(ctx, hx, hy, bw, 18.0F, 9.0F, 1.0F, DeckStyle.accent(0.0F, 0.6F));
         Ui.icon(ctx, "keyboard", hx + 8.0F, hy + 5.0F, 8.0F, Theme.accent(0.0F));
         Ui.textMid(ctx, Fonts.REGULAR, txt, hx + 21.0F, hy + 9.0F, 6.4F, -723724);
         Ui.popAlpha();
      }

      Ui.pop(ctx);
   }

   private boolean searching() {
      return !this.search.isEmpty();
   }

   private void drawHeader(DrawContext ctx) {
      if (!this.headSnapped) {
         this.headX.snap(this.gridX);
         this.headW.snap(this.gridW);
         this.headSnapped = true;
      }

      float hx = this.headX.to(this.gridX);
      float hw = this.headW.to(this.gridW);
      float tf = Easing.outCubic(this.titleFade.to(1.0F));
      int total = 0;
      int on = 0;

      for (Module mod : Wifi.modules().in(this.category)) {
         if (!mod.isAlwaysOn()) {
            total++;
            if (mod.isEnabled()) {
               on++;
            }
         }
      }

      boolean favorites = this.filter == ModuleFilter.FAVORITED;
      String title = this.searching() ? Lang.get("wifi.ui.results") : (favorites ? this.filter.label() : this.category.displayName());
      String sub = !this.searching() && !favorites ? this.category.description() : Lang.get("wifi.ui.results_count", this.visibleModules().size());
      Ui.push(ctx);
      Ui.translate(ctx, 0.0F, (1.0F - tf) * 7.0F);
      Ui.pushAlpha(tf);
      String icon = this.searching() ? "search" : (favorites ? "star" : this.category.icon);
      float right = hx + hw;
      float cy = 70.0F;
      ModuleFilter[] filters = ModuleFilter.values();
      String[] labels = new String[filters.length];
      float[] widths = new float[filters.length];
      float segW = 4.0F;
      float tx = 2.0F;

      for (int i = 0; i < filters.length; i++) {
         labels[i] = filters[i].label();
         widths[i] = Ui.width(Fonts.BOLD, labels[i], 6.0F) + 12.0F;
         if (i < this.filter.ordinal()) {
            tx += widths[i];
         }

         segW += widths[i];
      }

      float segX = right - segW;
      float segH = 16.0F;
      String cnt = on + " / " + total;
      float cntW = Ui.width(Fonts.BOLD, cnt, 6.2F) + 21.0F;
      float room = hw - 22.0F - Ui.width(Fonts.DISPLAY, title, 17.0F) - 14.0F;
      boolean stacked = room < segW;
      if (stacked) {
         cy = 84.0F;
      }

      boolean showCount = !stacked && !this.searching() && !favorites && total > 0 && room >= segW + 8.0F + cntW;
      float subMax = stacked ? Math.max(0.0F, hw - segW - 7.0F) : hw;
      Ui.iconGlow(ctx, icon, hx, 58.0F, 16.0F, Theme.accent(0.0F), DeckStyle.accent(0.0F, 0.35F));
      Ui.textMid(ctx, Fonts.DISPLAY, Ui.ellipsize(Fonts.DISPLAY, title, 17.0F, Math.max(40.0F, hw - 22.0F)), hx + 22.0F, 66.0F, 17.0F, -723724);
      if (subMax > 32.0F) {
         Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, sub, 6.5F, subMax), hx + 0.5F, 83.0F, 6.5F, -8026747);
      }

      Ui.popAlpha();
      Ui.pop(ctx);
      Ui.rect(ctx, segX, cy - segH / 2.0F, segW, segH, 6.0F, 268435455);
      Ui.stroke(ctx, segX, cy - segH / 2.0F, segW, segH, 6.0F, 1.0F, DeckStyle.white(0.05F));
      float tw = widths[this.filter.ordinal()];
      if (!this.filterSnapped) {
         this.filterX.snap(tx);
         this.filterW.snap(tw);
         this.filterSnapped = true;
      }

      float px = this.filterX.to(tx);
      float pw = Math.max(8.0F, this.filterW.to(tw));
      Ui.shadow(ctx, segX + px, cy - 6.0F, pw, 12.0F, 4.5F, 5.0F, DeckStyle.accent(0.0F, 0.28F));
      Ui.gradH(ctx, segX + px, cy - 6.0F, pw, 12.0F, 4.5F, Theme.accent(0.0F), Theme.accent(0.35F));
      float left = segX + 2.0F;

      for (int i = 0; i < filters.length; i++) {
         float cell = widths[i];
         float center = left + cell / 2.0F;
         boolean hovered = Ui.hover(this.mx, this.my, left, cy - segH / 2.0F, cell, segH);
         boolean highlighted = center >= segX + px && center < segX + px + pw;
         Ui.textCenter(ctx, Fonts.BOLD, labels[i], center, cy, 6.0F, highlighted ? -15856114 : (hovered ? -723724 : -4473925));
         ModuleFilter target = filters[i];
         this.hit(left, cy - segH / 2.0F, cell, segH, b -> {
            if (b == 0) {
               this.setFilter(target);
            }
         });
         left += cell;
      }

      if (showCount) {
         float cw = cntW;
         float cx = segX - 8.0F - cw;
         Ui.rect(ctx, cx, cy - segH / 2.0F, cw, segH, 8.0F, 268435455);
         if (on > 0) {
            Ui.circleGlow(ctx, cx + 8.5F, cy, 2.0F, 4.0F, DeckStyle.accent(0.0F, 0.6F));
         }

         Ui.circle(ctx, cx + 8.5F, cy, 2.0F, on > 0 ? Theme.accent(0.0F) : -10790053);
         Ui.textMid(ctx, Fonts.BOLD, cnt, cx + 14.5F, cy, 6.2F, -723724);
      }
   }

   private List<Module> visibleModules() {
      List<Module> out = new ArrayList();
      String q = this.search.toLowerCase(Locale.ROOT);

      for (Module mod : !this.searching() && this.filter != ModuleFilter.FAVORITED ? Wifi.modules().in(this.category) : Wifi.modules().all()) {
         if (this.filter.accepts(mod) && (!this.searching() || matches(mod, q))) {
            out.add(mod);
         }
      }

      return out;
   }

   private static boolean matches(Module mod, String q) {
      if (mod.displayName().toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      }

      if (mod.id.replace('_', ' ').contains(q)) {
         return true;
      }

      if (mod.description().toLowerCase(Locale.ROOT).contains(q)) {
         return true;
      }

      for (Setting<?> st : mod.settings()) {
         if (st.displayName().toLowerCase(Locale.ROOT).contains(q)) {
            return true;
         }
      }

      return false;
   }

   private boolean overDrawer(float x, float y) {
      return this.drawer != null && Ui.hover(x, y, this.drawerX, 52.0F, 250.0F, this.drawerH);
   }

   private boolean overDock(float x, float y) {
      return Ui.hover(x, y, this.dockLeft, this.dockTop, this.dockRight - this.dockLeft, 40.0F);
   }

   private void drawGrid(DrawContext ctx) {
      List<Module> mods = this.visibleModules();

      for (DeckScreen.Tile t : this.tiles.values()) {
         t.live = false;
      }

      int rows = (mods.size() + this.cols - 1) / this.cols;
      float contentH = rows * 98.0F + Math.max(0, rows - 1) * 10.0F;
      float viewH = this.gridBottom - 98.0F;
      this.scrollMax = Math.max(0.0F, contentH - viewH + 6.0F);
      this.scrollTarget = clamp(this.scrollTarget, this.scrollMax);
      float sc = this.scroll.to(this.scrollTarget);
      float dt = Frame.delta() * this.cfg().animSpeed.f();
      int fresh = 0;

      for (int i = 0; i < mods.size(); i++) {
         Module mod = (Module)mods.get(i);
         DeckScreen.Tile t = (DeckScreen.Tile)this.tiles.computeIfAbsent(mod, k -> new DeckScreen.Tile(k.isEnabled() && !k.isAlwaysOn()));
         t.live = true;
         t.tx = this.gridX + i % this.cols * 148.0F;
         t.ty = i / this.cols * 108.0F;
         if (!t.placed) {
            t.x.snap(t.tx);
            t.y.snap(t.ty);
            t.appear.snap(0.0F);
            t.delay = 0.04F + fresh++ * 0.022F;
            t.placed = true;
         }
      }

      boolean pointer = this.my >= 92.0F
         && this.my <= this.gridBottom + 6.0F
         && !this.overDrawer(this.mx, this.my)
         && !this.overDock(this.mx, this.my)
         && this.dragRow == null
         && this.binding == null
         && !this.closing;
      Ui.pushScissor(ctx, 0.0F, 84.0F, this.lw, viewH + 28.0F);

      for (Entry<Module, DeckScreen.Tile> en : this.tiles.entrySet()) {
         DeckScreen.Tile t = (DeckScreen.Tile)en.getValue();
         if (!t.live && t.placed) {
            t.appear.setSpeed(22.0F);
            if (t.appear.to(0.0F) < 0.02F) {
               t.placed = false;
            } else {
               this.drawTile(ctx, (Module)en.getKey(), t, sc, false);
            }
         }
      }

      for (Module mod : mods) {
         DeckScreen.Tile t = (DeckScreen.Tile)this.tiles.get(mod);
         t.x.to(t.tx);
         t.y.to(t.ty);
         if (t.delay > 0.0F) {
            t.delay -= dt;
            if (t.appear.get() <= 0.001F) {
               continue;
            }
         }

         t.appear.setSpeed(10.0F);
         t.appear.to(1.0F);
         this.drawTile(ctx, mod, t, sc, pointer);
      }

      Ui.popScissor(ctx);
      float ef = this.emptyFade.to(mods.isEmpty() ? 1.0F : 0.0F);
      if (ef > 0.01F) {
         Ui.pushAlpha(ef);
         float cx = this.gridX + this.gridW / 2.0F;
         float cy = 98.0F + Math.min(90.0F, viewH / 2.0F);
         Ui.circleGlow(ctx, cx, cy - 10.0F, 14.0F, 26.0F, DeckStyle.accent(0.0F, 0.12F));
         Ui.icon(ctx, this.searching() ? "search" : "layers", cx - 11.0F, cy - 21.0F, 22.0F, -8026747);
         String key = this.searching() ? "wifi.ui.no_results" : (this.filter == ModuleFilter.FAVORITED ? "wifi.ui.no_favorites" : "wifi.ui.none_enabled");
         Ui.textCenter(ctx, Fonts.BOLD, Lang.get(key), cx, cy + 14.0F, 7.2F, -4473925);
         Ui.popAlpha();
      }

      if (Math.abs(sc - this.scrollShown) > 0.05F) {
         this.scrollBar.snap(1.0F);
      }

      this.scrollShown = sc;
      float sb = this.scrollBar.to(0.0F);
      if (this.scrollMax > 0.0F && sb > 0.01F) {
         float trackH = viewH - 8.0F;
         float barH = Math.max(18.0F, trackH * viewH / (contentH + 6.0F));
         float barY = 102.0F + (trackH - barH) * (sc / this.scrollMax);
         Ui.rect(ctx, this.headX.get() + this.headW.get() + 9.0F, barY, 2.4F, barH, 1.2F, DeckStyle.accent(0.0F, 0.75F * Math.min(1.0F, sb * 2.5F)));
      }
   }

   private void drawTile(DrawContext ctx, Module mod, DeckScreen.Tile t, float sc, boolean pointer) {
      float X = t.x.get();
      float Y = 98.0F + t.y.get() - sc;
      float ap = t.appear.get();
      boolean enabled = mod.isEnabled() && !mod.isAlwaysOn();
      if (!(Y + 98.0F < 68.0F) && !(Y > this.gridBottom + 30.0F)) {
         boolean hov = pointer && t.live && Ui.hover(this.mx, this.my, X, Y, 138.0F, 98.0F);
         float hv = t.hover.to(hov ? 1.0F : 0.0F);
         float en = t.on.to(enabled ? 1.0F : 0.0F);
         float pr = t.press.to(0.0F);
         t.pulse = Math.max(0.0F, t.pulse - Frame.delta() * 2.4F);
         boolean sel = this.drawer == mod;
         float edge = Easing.clamp01(1.0F - (98.0F - Y) / 88.2F) * Easing.clamp01(1.0F - (Y + 98.0F - this.gridBottom) / 88.2F);
         float alpha = Easing.clamp01(ap * 1.4F) * edge;
         if (!(alpha < 0.01F)) {
            float scale = (0.9F + 0.1F * Easing.outBack(ap)) * (1.0F + 0.02F * hv) * (1.0F - 0.045F * pr);
            float lift = -1.8F * hv + (1.0F - Easing.outCubic(ap)) * 12.0F;
            Ui.push(ctx);
            Ui.translate(ctx, X + 69.0F, Y + 49.0F + lift);
            Ui.scale(ctx, scale, scale);
            Ui.translate(ctx, -69.0F, -49.0F);
            Ui.pushAlpha(alpha);
            DeckStyle.tileBackdrop(ctx, 0.0F, 0.0F, 138.0F, 98.0F, 11.0F, hv, en, t.pulse);
            float nx = 0.0F;
            float ny = 0.0F;
            if (hv > 0.01F) {
               float var37 = Math.max(-1.0F, Math.min(1.0F, (this.mx - (X + 69.0F)) / 69.0F));
               float var38 = Math.max(-1.0F, Math.min(1.0F, (this.my - (Y + 49.0F)) / 49.0F));
               float sum = Math.max(1.0F, Math.abs(var37) + Math.abs(var38));
               nx = var37 / sum;
               ny = var38 / sum;
               float k = 0.085F * hv;
               Ui.rect4(
                  ctx,
                  0.0F,
                  0.0F,
                  138.0F,
                  98.0F,
                  11.0F,
                  DeckStyle.white(k * lean(nx, ny, -1, -1)),
                  DeckStyle.white(k * lean(nx, ny, 1, -1)),
                  DeckStyle.white(k * lean(nx, ny, 1, 1)),
                  DeckStyle.white(k * lean(nx, ny, -1, 1))
               );
            }

            Ui.stroke(ctx, 0.0F, 0.0F, 138.0F, 98.0F, 11.0F, 1.0F, DeckStyle.white(0.075F + 0.035F * hv));
            if (hv > 0.01F) {
               float k = 0.3F * hv;
               Ui.stroke4(
                  ctx,
                  0.0F,
                  0.0F,
                  138.0F,
                  98.0F,
                  11.0F,
                  1.0F,
                  DeckStyle.white(k * lean(nx, ny, -1, -1)),
                  DeckStyle.white(k * lean(nx, ny, 1, -1)),
                  DeckStyle.white(k * lean(nx, ny, 1, 1)),
                  DeckStyle.white(k * lean(nx, ny, -1, 1))
               );
            }

            if (en > 0.01F) {
               Ui.stroke4(
                  ctx,
                  0.0F,
                  0.0F,
                  138.0F,
                  98.0F,
                  11.0F,
                  1.0F,
                  DeckStyle.accent(0.0F, 0.85F * en),
                  DeckStyle.accent(0.2F, 0.55F * en),
                  DeckStyle.accent(0.4F, 0.25F * en),
                  DeckStyle.accent(0.2F, 0.55F * en)
               );
            }

            if (sel) {
               Ui.stroke(ctx, 0.0F, 0.0F, 138.0F, 98.0F, 11.0F, 1.3F, Theme.accent(0.0F));
            }

            float is = 26.0F;
            float iy = 10.0F;
            int idle = Colors.lerp(-8026747, -723724, mod.isAlwaysOn() ? 0.55F + 0.45F * hv : hv * 0.7F);
            DeckStyle.tileIcon(ctx, 10.0F, iy, mod.icon, idle, en);
            if (!mod.isAlwaysOn()) {
               DeckStyle.toggle(ctx, 106.0F, iy + (is - 11.0F) / 2.0F, 22.0F, 11.0F, en, hv);
            } else {
               Ui.icon(ctx, "chevron_right", 120.0F, iy + (is - 8.0F) / 2.0F, 8.0F, Colors.lerp(-10790053, -4473925, hv));
            }

            float lit = Math.max(en, hv);
            Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, mod.displayName(), 7.4F, 118.0F), 10.0F, 48.0F, 7.4F, Colors.lerp(-2960686, -723724, lit));
            if (t.description == null) {
               t.description = Ui.wrap(Fonts.REGULAR, mod.description(), 5.7F, 118.0F);
            }

            for (int i = 0; i < Math.min(2, t.description.size()); i++) {
               String line = (String)t.description.get(i);
               if (i == 1 && t.description.size() > 2) {
                  line = line + " " + (String)t.description.get(2);
               }

               Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, line, 5.7F, 118.0F), 10.0F, 59.5F + i * 8.0F, 5.7F, -8026747);
            }

            float by = 76.0F;
            boolean bindingThis = this.binding == mod;
            if (bindingThis || mod.key() > 0 && !mod.isAlwaysOn()) {
               String key = bindingThis ? "..." : Keys.name(mod.key());
               float kw = Ui.width(Fonts.BOLD, key, 5.2F) + 19.0F;
               if (bindingThis) {
                  float pulse = 0.55F + 0.45F * sin(Frame.timeF() * 6.0F);
                  Ui.shadow(ctx, 10.0F, by, kw, 13.0F, 4.5F, 5.0F, DeckStyle.accent(0.0F, 0.4F * pulse));
                  Ui.rect(ctx, 10.0F, by, kw, 13.0F, 4.5F, DeckStyle.accent(0.0F, 0.22F));
                  Ui.stroke(ctx, 10.0F, by, kw, 13.0F, 4.5F, 1.0F, Theme.accent(0.0F));
               } else {
                  DeckStyle.chip(ctx, 10.0F, by, kw, 13.0F, 0.0F);
               }

               Ui.icon(ctx, "keyboard", 14.0F, by + 3.5F, 6.0F, bindingThis ? Theme.accent(0.0F) : -8026747);
               Ui.textMid(ctx, Fonts.BOLD, key, 23.0F, by + 6.5F, 5.2F, bindingThis ? Theme.accent(0.0F) : -4473925);
            }

            float gx = 113.0F;
            float gy = 75.0F;
            boolean overGear = hov && Ui.hover(this.mx, this.my, X + gx - 2.0F, Y + gy - 2.0F, 19.0F, 19.0F);
            float gh = t.gear.to(overGear ? 1.0F : 0.0F);
            Ui.rect(ctx, gx, gy, 15.0F, 15.0F, 5.5F, sel ? DeckStyle.accent(0.0F, 0.2F) : Colors.lerp(DeckStyle.white(0.05F + 0.03F * hv), 452984831, gh));
            Ui.icon(ctx, "gear", gx + 3.5F, gy + 3.5F, 8.0F, sel ? Theme.accent(0.0F) : Colors.lerp(Colors.lerp(-8026747, -4473925, hv), -723724, gh));
            float fx = gx - 20.0F;
            boolean overFavorite = hov && Ui.hover(this.mx, this.my, X + fx - 2.0F, Y + gy - 2.0F, 19.0F, 19.0F);
            Ui.rect(ctx, fx, gy, 15.0F, 15.0F, 5.5F, overFavorite ? 452984831 : 268435455);
            Ui.icon(ctx, "star", fx + 3.5F, gy + 3.5F, 8.0F, mod.isFavorite() ? Theme.accent(0.0F) : (overFavorite ? -723724 : -8026747));
            if (overFavorite) {
               this.hoverTip = Lang.get(mod.isFavorite() ? "wifi.ui.unfavorite" : "wifi.ui.favorite");
            }

            Ui.popAlpha();
            Ui.pop(ctx);
            if (t.live && alpha > 0.5F) {
               float y0 = Math.max(Y, 92.0F);
               float y1 = Math.min(Y + 98.0F, this.gridBottom + 6.0F);
               this.hit(X, y0, 138.0F, y1 - y0, b -> this.tileClick(mod, t, b));
               float g0 = Math.max(Y + gy - 2.0F, 92.0F);
               float g1 = Math.min(Y + gy + 17.0F, this.gridBottom + 6.0F);
               this.hit(X + gx - 2.0F, g0, 19.0F, g1 - g0, b -> this.openDrawer(mod));
               this.hit(X + fx - 2.0F, g0, 19.0F, g1 - g0, b -> {
                  if (b == 0) {
                     mod.toggleFavorite();
                     ClickGuiScreen.click(mod.isFavorite());
                  }
               });
            }
         }
      } else {
         t.hover.snap(0.0F);
         t.on.snap(enabled ? 1.0F : 0.0F);
      }
   }

   private static float lean(float nx, float ny, int u, int v) {
      return 0.5F + 0.5F * (nx * u + ny * v);
   }

   private void tileClick(Module mod, DeckScreen.Tile t, int button) {
      if (button == 0 && !mod.isAlwaysOn()) {
         mod.toggle();
         t.pulse = 1.0F;
         t.press.snap(1.0F);
         ClickGuiScreen.toggled(mod.isEnabled());
      } else if (button == 2 && !mod.isAlwaysOn()) {
         this.binding = mod;
         ClickGuiScreen.click(true);
      } else {
         t.press.snap(0.6F);
         this.openDrawer(mod);
      }
   }

   private void openDrawer(Module mod) {
      this.configsOpen = false;
      if (this.drawer == mod) {
         this.closeDrawer();
      } else {
         Stage.releaseCard();
         this.drawer = mod;
         this.drawerScrollTarget = 0.0F;
         this.drawerScroll.snap(0.0F);
         this.drawerFade.snap(0.0F);
         this.headSwitch.snap(mod.isEnabled() ? 1.0F : 0.0F);
         this.rebuildGroups(mod);
         ClickGuiScreen.click(true);
      }
   }

   private void closeDrawer() {
      if (this.drawer != null) {
         this.drawer = null;
         this.drawerPreview = null;
         Stage.releaseCard();
         ClickGuiScreen.click(false);
      }
   }

   private void rebuildGroups(Module mod) {
      this.groups.clear();
      DeckScreen.Group g = null;

      for (Setting<?> st : mod.settings()) {
         if (g == null || st.section() != null) {
            g = new DeckScreen.Group(st.section() != null ? Lang.get(st.section()) : Lang.get("wifi.ui.main"));
            this.groups.add(g);
         }

         DeckRows.Row row = DeckRows.of(st);
         if (row != null) {
            g.rows.add(row);
         }
      }

      this.groups.removeIf(grx -> grx.rows.isEmpty());

      for (DeckScreen.Group gr : this.groups) {
         boolean any = false;

         for (DeckRows.Row r : gr.rows) {
            any |= r.visible();
         }

         gr.show.snap(any ? 1.0F : 0.0F);
      }
   }

   private void drawDrawer(DrawContext ctx) {
      float k = this.drawerPos.to(this.drawer != null ? 1.0F : 0.0F);
      if (this.drawer != null) {
         this.drawerShown = this.drawer;
      }

      if (this.drawer == null && k < 0.01F) {
         this.drawerShown = null;
      }

      float restX = this.lw - 250.0F - 16.0F;
      float bottom = restX < this.dockRight + 10.0F ? this.dockTop - 10.0F : this.lh - 16.0F;
      this.drawerH = bottom - 52.0F;
      this.drawerX = restX + (1.0F - k) * 290.0F;
      if (this.drawerShown != null && !(k < 0.01F)) {
         Module mod = this.drawerShown;
         float x = this.drawerX;
         float y = 52.0F;
         float w = 250.0F;
         float h = this.drawerH;
         Ui.pushAlpha(Easing.clamp01(k * 1.4F));
         Ui.shadow(ctx, x, y, w, h, 16.0F, 22.0F, DeckStyle.accent(0.0F, 0.1F));
         DeckStyle.glass(ctx, x, y, w, h, 16.0F, 0.95F, 1.2F);
         float ln = (w - 60.0F) / 2.0F;
         Ui.gradH(ctx, x + 30.0F, y, ln, 1.2F, 0.6F, DeckStyle.accent(0.0F, 0.0F), Theme.accent(0.0F));
         Ui.gradH(ctx, x + 30.0F + ln, y, ln, 1.2F, 0.6F, Theme.accent(0.4F), DeckStyle.accent(0.4F, 0.0F));
         this.hit(x, y, w, h, b -> {});
         float cf = Easing.outCubic(this.drawerFade.to(1.0F));
         Ui.pushScissor(ctx, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F);
         Ui.pushAlpha(cf);
         Ui.push(ctx);
         Ui.translate(ctx, (1.0F - cf) * 12.0F, 0.0F);
         float shift = (1.0F - cf) * 12.0F;
         float px = x + 14.0F;
         float pw = w - 28.0F;
         float top = y + 14.0F;
         Ui.shadow(ctx, px, top, 30.0F, 30.0F, 9.0F, 9.0F, DeckStyle.accent(0.0F, 0.4F));
         Ui.rect4(ctx, px, top, 30.0F, 30.0F, 9.0F, Theme.accent(0.0F), Theme.accent(0.2F), Theme.accent(0.4F), Theme.accent(0.2F));
         Ui.icon(ctx, mod.icon, px + 8.0F, top + 8.0F, 14.0F, -15856114);
         MenuStyle.caps(ctx, mod.category.displayName(), px + 38.0F, top + 7.5F, 4.6F, 1.2F, DeckStyle.accent(0.0F, 0.9F));
         Ui.textMid(ctx, Fonts.DISPLAY, Ui.ellipsize(Fonts.DISPLAY, mod.displayName(), 12.5F, pw - 38.0F - 24.0F), px + 38.0F, top + 21.0F, 12.5F, -723724);
         float clx = x + w - 14.0F - 17.0F;
         boolean hc = Ui.hover(this.mx, this.my, clx + shift, top, 17.0F, 17.0F);
         float ch = this.closeHover.to(hc ? 1.0F : 0.0F);
         Ui.circle(ctx, clx + 8.5F, top + 8.5F, 8.5F, Colors.lerp(268435455, 452984831, ch));
         Ui.icon(ctx, "close", clx + 5.5F, top + 5.5F, 6.0F, Colors.lerp(-8026747, -723724, ch));
         this.hit(clx, top, 17.0F, 17.0F, b -> this.closeDrawer());
         List<String> lines = Ui.wrap(Fonts.REGULAR, mod.description(), 6.2F, pw);
         int n = Math.min(3, lines.size());

         for (int i = 0; i < n; i++) {
            String line = (String)lines.get(i);
            if (i == 2 && lines.size() > 3) {
               line = Ui.ellipsize(Fonts.REGULAR, line + " " + (String)lines.get(3), 6.2F, pw);
            }

            Ui.textMid(ctx, Fonts.REGULAR, line, px, top + 42.0F + i * 8.8F, 6.2F, -4473925);
         }

         float cy = top + 38.0F + n * 8.8F + 7.0F;
         if (mod.bindable()) {
            float rh = 24.0F;
            Ui.rect(ctx, px, cy, pw, rh, 8.0F, DeckStyle.white(0.045F));
            Ui.stroke(ctx, px, cy, pw, rh, 8.0F, 1.0F, DeckStyle.white(0.05F));
            boolean bindingThis = this.binding == mod;
            String keyName = mod.keyName();
            String key = bindingThis ? "..." : (keyName != null ? keyName : Lang.get("wifi.ui.none"));
            float kw = Math.max(22.0F, Ui.width(Fonts.BOLD, key, 5.8F) + 13.0F);
            float kx = px + pw - 6.0F - kw;
            boolean hk = Ui.hover(this.mx, this.my, kx + shift, cy + 5.0F, kw, 14.0F);
            float kh = this.keyHover.to(hk ? 1.0F : 0.0F);
            if (bindingThis) {
               float pulse = 0.55F + 0.45F * sin(Frame.timeF() * 6.0F);
               Ui.shadow(ctx, kx, cy + 5.0F, kw, 14.0F, 5.0F, 6.0F, DeckStyle.accent(0.0F, 0.45F * pulse));
               Ui.rect(ctx, kx, cy + 5.0F, kw, 14.0F, 5.0F, DeckStyle.accent(0.0F, 0.2F));
               Ui.stroke(ctx, kx, cy + 5.0F, kw, 14.0F, 5.0F, 1.0F, Theme.accent(0.0F));
            } else {
               DeckStyle.chip(ctx, kx, cy + 5.0F, kw, 14.0F, kh);
            }

            Ui.textCenter(ctx, Fonts.BOLD, key, kx + kw / 2.0F, cy + 12.0F, 5.8F, bindingThis ? Theme.accent(0.0F) : Colors.lerp(-4473925, -723724, kh));
            String kl = Lang.get("wifi.ui.key");
            float klw = MenuStyle.capsWidth(kl, 4.5F, 1.1F);
            MenuStyle.caps(ctx, kl, kx - 7.0F - klw, cy + 12.0F, 4.5F, 1.1F, -8026747);
            float keyLeft = kx - 7.0F - klw - 6.0F;
            if (hk) {
               this.hoverTip = Lang.get(mod.isAlwaysOn() ? "wifi.ui.menu_key.tip" : "wifi.ui.bind_tip");
            }

            this.hit(kx, cy + 4.0F, kw, 16.0F, b -> {
               this.binding = mod;
               ClickGuiScreen.click(true);
            });
            if (mod.isAlwaysOn()) {
               Ui.icon(ctx, "keyboard", px + 9.0F, cy + 7.5F, 9.0F, Theme.accent(0.0F));
               String label = Ui.ellipsize(Fonts.BOLD, Lang.get("wifi.ui.menu_key"), 6.4F, keyLeft - px - 26.0F);
               Ui.textMid(ctx, Fonts.BOLD, label, px + 23.0F, cy + 12.0F, 6.4F, -723724);
            } else {
               boolean on = mod.isEnabled();
               float sk = this.headSwitch.to(on ? 1.0F : 0.0F);
               boolean hs = Ui.hover(this.mx, this.my, px + shift, cy, keyLeft - px, rh);
               float sh = this.stateHover.to(hs ? 1.0F : 0.0F);
               DeckStyle.toggle(ctx, px + 8.0F, cy + 6.0F, 24.0F, 12.0F, sk, sh);
               Ui.textMid(
                  ctx,
                  Fonts.BOLD,
                  Lang.get(on ? "wifi.ui.enabled" : "wifi.ui.disabled"),
                  px + 39.0F,
                  cy + 12.0F,
                  6.4F,
                  Colors.lerp(-8026747, Theme.accent(0.0F), sk)
               );
               this.hit(px, cy, keyLeft - px, rh, b -> {
                  mod.toggle();
                  DeckScreen.Tile t = (DeckScreen.Tile)this.tiles.get(mod);
                  if (t != null) {
                     t.pulse = 1.0F;
                  }

                  ClickGuiScreen.toggled(mod.isEnabled());
               });
            }

            cy += rh + 6.0F;
         }

         if (mod.category == Category.ENTITY) {
            PlayerPreviewScreen.entry(ctx, px, cy, pw, 22.0F, Ui.hover(this.mx, this.my, px + shift, cy, pw, 22.0F));
            this.hit(px, cy, pw, 22.0F, b -> {
               if (b == 0) {
                  PlayerPreviewScreen.open(this, mod);
               }
            });
            cy += 28.0F;
         } else if (mod instanceof HudModule) {
            boolean he = Ui.hover(this.mx, this.my, px + shift, cy, pw, 22.0F);
            float eh = this.editHover.to(he ? 1.0F : 0.0F);
            Ui.rect(ctx, px, cy, pw, 22.0F, 8.0F, Colors.lerp(DeckStyle.white(0.045F), DeckStyle.accent(0.0F, 0.16F), eh));
            Ui.stroke(ctx, px, cy, pw, 22.0F, 8.0F, 1.0F, Colors.lerp(DeckStyle.white(0.05F), DeckStyle.accent(0.0F, 0.7F), eh));
            Ui.icon(ctx, "move", px + 9.0F, cy + 6.5F, 9.0F, Colors.lerp(-4473925, Theme.accent(0.0F), eh));
            Ui.textMid(ctx, Fonts.BOLD, Lang.get("wifi.ui.hud_editor"), px + 24.0F, cy + 11.0F, 6.4F, -723724);
            Ui.icon(ctx, "chevron_right", px + pw - 13.0F, cy + 8.0F, 6.0F, -8026747);
            this.hit(px, cy, pw, 22.0F, b -> {
               ClickGuiScreen.click(true);
               if (this.client != null) {
                  this.client.setScreen(new HudEditorScreen(this));
               }
            });
            cy += 28.0F;
         }

         Ui.pop(ctx);
         this.listTop = cy + 2.0F;
         this.listBottom = y + h - 8.0F;
         this.drawSettings(ctx, mod, px + shift, pw);
         Ui.popAlpha();
         Ui.popScissor(ctx);
         Ui.popAlpha();
      }
   }

   private void drawSettings(DrawContext ctx, Module mod, float px, float pw) {
      float viewH = this.listBottom - this.listTop;
      float inner = pw - 18.0F;
      boolean inView = Ui.hover(this.mx, this.my, px - 14.0F, this.listTop, pw + 28.0F, viewH);
      boolean allowHover = inView && this.dragRow == null && this.binding == null && this.drawer != null;
      float sc = this.drawerScroll.to(this.drawerScrollTarget);
      Ui.pushScissor(ctx, px - 14.0F + 1.0F, this.listTop, pw + 28.0F - 2.0F, viewH);
      float cy = this.listTop + 4.0F - sc;
      Previewable preview = Previews.of(mod);
      this.drawerPreview = null;
      if (preview != null) {
         float ph = Math.min(96.0F, preview.previewHeight(pw)) + 14.0F;
         if (this.drawer != null && !this.closing && !OptionGallery.active() && cy + ph > this.listTop - 4.0F && cy < this.listBottom + 4.0F) {
            Ui.rect(ctx, px, cy, pw, ph, 10.0F, DeckStyle.black(0.25F));
            Ui.stroke(ctx, px, cy, pw, ph, 10.0F, 1.0F, DeckStyle.white(0.05F));
            Ui.pushScissor(ctx, px + 1.0F, cy + 1.0F, pw - 2.0F, ph - 2.0F);
            preview.drawPreview(ctx, px + 6.0F, cy + 12.0F, pw - 12.0F, ph - 16.0F);
            Ui.popScissor(ctx);
            float hy0 = Math.max(cy, this.listTop);
            float hy1 = Math.min(cy + ph, this.listBottom);
            if (Previews.clickable(mod) && hy1 > hy0) {
               this.hit(px, hy0, pw, hy1 - hy0, b -> {
                  Previews.toggleLive(mod);
                  ClickGuiScreen.click(LivePreview.active());
               });
            } else if (hy1 > hy0) {
               this.drawerPreview = preview;
            }

            Ui.circle(ctx, px + 10.0F, cy + 8.5F, 1.3F, DeckStyle.accent(0.0F, 0.9F));
            MenuStyle.caps(ctx, Lang.get("wifi.ui.preview"), px + 14.5F, cy + 8.5F, 4.4F, 1.2F, -8026747);
         }

         cy += ph + 8.0F;
      }

      for (DeckScreen.Group g : this.groups) {
         boolean any = false;
         float body = 0.0F;

         for (DeckRows.Row r : g.rows) {
            any |= r.visible();
            float rv = Easing.smooth(r.reveal.to(r.visible() ? 1.0F : 0.0F));
            float rh = r.height(inner);
            if (!Float.isFinite(rh)) {
               rh = 17.0F;
            }

            body += rh * rv;
         }

         float gv = Easing.smooth(g.show.to(any ? 1.0F : 0.0F));
         if (!(gv < 0.01F)) {
            float gh = 25.0F * gv + body;
            if (cy + gh > this.listTop - 4.0F && cy < this.listBottom + 4.0F) {
               Ui.pushAlpha(gv);
               Ui.rect(ctx, px, cy, pw, gh, 10.0F, DeckStyle.white(0.035F));
               Ui.stroke(ctx, px, cy, pw, gh, 10.0F, 1.0F, DeckStyle.white(0.05F));
               Ui.rect(ctx, px + 9.0F, cy + 8.0F, 2.0F, 5.0F, 1.0F, DeckStyle.accent(0.0F, 0.9F));
               MenuStyle.caps(ctx, g.title, px + 15.0F, cy + 10.5F, 4.6F, 1.2F, -8026747);
               float ry = cy + 19.0F * gv;

               for (DeckRows.Row r : g.rows) {
                  float rv = Easing.smooth(r.reveal.get());
                  if (!(rv < 0.01F)) {
                     float full = r.height(inner);
                     if (!Float.isFinite(full)) {
                        full = 17.0F;
                     }

                     float rh = full * rv;
                     r.layout(px + 9.0F, ry, inner);
                     if (ry + rh > this.listTop - 4.0F && ry < this.listBottom + 4.0F) {
                        Ui.pushScissor(ctx, px + 1.0F, ry, pw - 2.0F, rh);
                        Ui.pushAlpha(rv);
                        r.render(ctx, this.mx, this.my, allowHover || r.isDragging());
                        Ui.popAlpha();
                        Ui.popScissor(ctx);
                        String tip = allowHover ? r.tooltip(this.mx, this.my) : null;
                        if (tip != null) {
                           this.hoverTip = tip;
                        }
                     }

                     ry += rh;
                  }
               }

               Ui.popAlpha();
            }

            cy += gh + 7.0F;
         }
      }

      float contentH = cy + sc - this.listTop - 3.0F;
      if (this.groups.isEmpty() && preview == null) {
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.no_settings"), px + pw / 2.0F, this.listTop + 22.0F, 6.4F, -8026747);
         contentH = 0.0F;
      }

      Ui.popScissor(ctx);
      this.drawerScrollMax = Math.max(0.0F, contentH - viewH);
      this.drawerScrollTarget = clamp(this.drawerScrollTarget, this.drawerScrollMax);
      float l = px - 14.0F + 1.0F;
      float fw = pw + 28.0F - 2.0F;
      if (sc > 1.0F) {
         Ui.gradV(ctx, l, this.listTop, fw, 10.0F, 0.0F, Colors.withAlpha(1315860, 0.95F), Colors.withAlpha(1315860, 0.0F));
      }

      if (this.drawerScrollMax - sc > 1.0F) {
         Ui.gradV(ctx, l, this.listBottom - 12.0F, fw, 12.0F, 0.0F, Colors.withAlpha(986895, 0.0F), Colors.withAlpha(986895, 0.95F));
      }

      if (this.drawerScrollMax > 0.0F) {
         float barH = Math.max(16.0F, viewH * viewH / contentH);
         float barY = this.listTop + (viewH - barH) * Easing.clamp01(sc / this.drawerScrollMax);
         Ui.rect(ctx, px + pw + 14.0F - 5.0F, barY, 2.2F, barH, 1.1F, DeckStyle.accent(0.0F, 0.6F));
      }

      this.hit(px - 14.0F, this.listTop, pw + 28.0F, viewH, this::clickRows);
   }

   private void clickRows(int button) {
      if (this.drawerPreview != null && this.drawerPreview.mouseClicked(this.clickX, this.clickY)) {
         ClickGuiScreen.click(true);
      } else {
         for (DeckScreen.Group g : this.groups) {
            if (!(g.show.get() < 0.5F)) {
               for (DeckRows.Row r : g.rows) {
                  if (r.visible() && !(r.reveal.get() < 0.5F) && r.mouseClicked(this.clickX, this.clickY, button)) {
                     if (r.isDragging()) {
                        this.dragRow = r;
                     }

                     return;
                  }
               }
            }
         }
      }
   }

   private void drawDock(DrawContext ctx, float p) {
      ArrayList var3 = new ArrayList();

      for (Category var7 : Category.values()) {
         var3.add(
            new DeckScreen.DockItem(
               "cat_" + var7.id,
               var7.displayName(),
               var7.icon,
               () -> this.setCategory(var7),
               !this.configsOpen && !this.searching() && this.category == var7,
               true
            )
         );
      }

      var3.add(null);
      var3.add(new DeckScreen.DockItem("hud", Lang.get("wifi.ui.hud_editor"), "layers", () -> {
         ClickGuiScreen.click(true);
         if (this.client != null) {
            this.client.setScreen(new HudEditorScreen(this));
         }
      }, false, false));
      Module var39 = Wifi.modules().get(Theme.class);
      ClickGuiModule var40 = this.cfg();
      var3.add(new DeckScreen.DockItem("theme", var39.displayName(), var39.icon, () -> this.openDrawer(var39), this.drawer == var39, false));
      Module var41 = Wifi.modules().get(Cosmetics.class);
      var3.add(new DeckScreen.DockItem("cosmetics", var41.displayName(), var41.icon, () -> {
         ClickGuiScreen.click(true);
         WardrobeScreen.open();
      }, false, false));
      var3.add(new DeckScreen.DockItem("menu", var40.displayName(), var40.icon, () -> this.openDrawer(var40), this.drawer == var40, false));
      float var42 = 9.0F;
      float var8 = this.drawer != null ? 268.0F : 0.0F;
      float var9 = (this.lw - var8) / 2.0F;
      if (!this.dockSnapped) {
         this.dockCenter.snap(var9);
         this.dockSnapped = true;
      }

      float var10 = this.dockCenter.to(var9);
      float var11 = this.lh - 14.0F - 40.0F + (1.0F - Easing.outBack(p)) * 46.0F;
      float var12 = -7.0F;

      for (DeckScreen.DockItem var14 : var3) {
         var12 += (var14 == null ? var42 : 26.0F) + 7.0F;
      }

      boolean var43 = this.my > var11 - 24.0F && this.my < this.lh && Math.abs(this.mx - var10) < var12 / 2.0F + 34.0F && !this.closing;
      float[] var44 = new float[var3.size()];
      float var15 = -7.0F;
      float var16 = var10 - var12 / 2.0F;

      for (int var17 = 0; var17 < var3.size(); var17++) {
         DeckScreen.DockItem var18 = (DeckScreen.DockItem)var3.get(var17);
         float var19 = var18 == null ? var42 : 26.0F;
         if (var18 == null) {
            var44[var17] = var42;
         } else {
            float var20 = 1.0F;
            if (var43) {
               float var21 = (this.mx - (var16 + var19 / 2.0F)) / 38.0F;
               var20 = 1.0F + 0.36F * (float)Math.exp(-var21 * var21);
            }

            var44[var17] = 26.0F * ((Anim)this.dockScale.computeIfAbsent(var18.id(), key -> new Anim(1.0F, 15.0F))).to(var20);
         }

         var15 += var44[var17] + 7.0F;
         var16 += var19 + 7.0F;
      }

      float var45 = var15 + 18.0F;
      float var46 = Math.max(4.0F, Math.min(var10 - var45 / 2.0F, this.lw - var45 - 4.0F));
      this.dockLeft = var46;
      this.dockRight = var46 + var45;
      this.dockTop = var11;
      Ui.shadow(ctx, var46, var11, var45, 40.0F, 15.0F, 16.0F, DeckStyle.accent(0.0F, 0.08F));
      DeckStyle.glass(ctx, var46, var11, var45, 40.0F, 15.0F, 0.9F, 1.1F);
      this.hit(var46, var11, var45, 40.0F, b -> {});
      float[] var47 = new float[var3.size()];
      float var48 = var11 + 40.0F - 7.0F;
      float var49 = var46 + 9.0F;
      DeckScreen.DockItem var22 = null;
      float var23 = 0.0F;
      float var24 = 0.0F;
      float var25 = 0.0F;
      float var26 = 26.0F;
      boolean var27 = false;

      for (int var28 = 0; var28 < var3.size(); var28++) {
         DeckScreen.DockItem var29 = (DeckScreen.DockItem)var3.get(var28);
         float var30 = var44[var28];
         var47[var28] = var49 + var30 / 2.0F;
         if (var29 == null) {
            Ui.rect(ctx, var49 + var30 / 2.0F - 0.4F, var11 + 12.0F, 0.8F, 16.0F, 0.0F, DeckStyle.white(0.12F));
         } else {
            float var31 = var48 - var30;
            boolean var32 = Ui.hover(this.mx, this.my, var49 - 3.5F, var31 - 4.0F, var30 + 7.0F, var30 + 11.0F) && !this.closing;
            Ui.rect(ctx, var49, var31, var30, var30, var30 * 0.3F, var32 ? 452984831 : 268435455);
            Ui.stroke(ctx, var49, var31, var30, var30, var30 * 0.3F, 1.0F, DeckStyle.white(0.05F));
            if (var32) {
               var22 = var29;
               var23 = var47[var28];
               var24 = var31;
            }

            if (var29.active() && var29.isCategory()) {
               var27 = true;
               var25 = var47[var28];
               var26 = var30;
            }

            DeckScreen.DockItem var33 = var29;
            this.hit(var49 - 3.5F, var31 - 4.0F, var30 + 7.0F, var30 + 11.0F, b -> var33.action().run());
         }

         var49 += var30 + 7.0F;
      }

      var25 -= var10;
      if (var27 && !this.pillSnapped) {
         this.pillX.snap(var25);
         this.pillSize.snap(var26);
         this.pillSnapped = true;
      }

      float var51 = this.pillAlpha.to(var27 ? 1.0F : 0.0F);
      float var52 = var10 + (var27 ? this.pillX.to(var25) : this.pillX.get());
      float var53 = Math.max(8.0F, var27 ? this.pillSize.to(var26) : this.pillSize.get());
      if (var51 > 0.01F && this.pillSnapped) {
         Ui.pushAlpha(var51);
         float var54 = var52 - var53 / 2.0F;
         float var57 = var48 - var53;
         Ui.shadow(ctx, var54, var57, var53, var53, var53 * 0.3F, 9.0F, DeckStyle.accent(0.0F, 0.5F));
         Ui.rect4(ctx, var54, var57, var53, var53, var53 * 0.3F, Theme.accent(0.0F), Theme.accent(0.2F), Theme.accent(0.4F), Theme.accent(0.2F));
         Ui.rect(ctx, var52 - 4.0F, var11 + 40.0F - 4.2F, 8.0F, 1.6F, 0.8F, Theme.accent(0.0F));
         Ui.popAlpha();
      }

      for (int var55 = 0; var55 < var3.size(); var55++) {
         DeckScreen.DockItem var58 = (DeckScreen.DockItem)var3.get(var55);
         if (var58 != null) {
            float var61 = var44[var55];
            float var34 = var47[var55];
            float var35 = var48 - var61;
            float var36 = var61 * 0.5F;
            float var37 = this.pillSnapped ? var51 * Easing.clamp01(1.0F - Math.abs(var52 - var34) / (var61 * 0.55F)) : 0.0F;
            int var38 = var58 == var22 ? -723724 : -8026747;
            if (!var58.isCategory() && var58.active()) {
               var38 = Theme.accent(0.0F);
               Ui.circle(ctx, var34, var11 + 40.0F - 3.4F, 1.3F, Theme.accent(0.0F));
            }

            Ui.icon(ctx, var58.icon(), var34 - var36 / 2.0F, var35 + (var61 - var36) / 2.0F, var36, Colors.lerp(var38, -15856114, var37));
         }
      }

      float var56 = this.tipFade.to(var22 != null ? 1.0F : 0.0F);
      if (var22 != null) {
         if (var56 < 0.05F) {
            this.tipX.snap(var23 - var10);
         }

         this.tipText = var22.label();
         this.tipX.target(var23 - var10);
      }

      if (var56 > 0.01F) {
         float var59 = var10 + this.tipX.to(this.tipX.target());
         float var62 = Ui.width(Fonts.BOLD, this.tipText, 6.2F) + 16.0F;
         float var63 = (var22 != null ? var24 : var11) - 20.0F + (1.0F - var56) * 4.0F;
         var59 = Math.max(var62 / 2.0F + 4.0F, Math.min(this.lw - var62 / 2.0F - 4.0F, var59));
         Ui.pushAlpha(var56);
         DeckStyle.glass(ctx, var59 - var62 / 2.0F, var63, var62, 15.0F, 7.5F, 0.96F, 0.7F);
         Ui.textCenter(ctx, Fonts.BOLD, this.tipText, var59, var63 + 7.5F, 6.2F, -723724);
         Ui.popAlpha();
      }
   }

   private void drawLive(DrawContext ctx, float lv) {
      Module m = LivePreview.module();
      if (m != null) {
         Ui.pushAlpha(lv);
         String title = Lang.get("wifi.ui.live.playing") + "  ·  " + m.displayName();
         String hint = Lang.get("wifi.ui.live.back");
         float tw = Math.max(Ui.width(Fonts.BOLD, title, 7.0F), Ui.width(Fonts.REGULAR, hint, 5.6F));
         float x = 16.0F;
         float y = 14.0F;
         float w = tw + 34.0F;
         float h = 28.0F;
         Ui.shadow(ctx, x, y, w, h, 10.0F, 14.0F, 1610612736);
         Ui.gradV(ctx, x, y, w, h, 10.0F, Colors.withAlpha(1710618, 0.88F), Colors.withAlpha(986895, 0.92F));
         Ui.stroke(ctx, x, y, w, h, 10.0F, 1.0F, 1358908766);
         float pulse = 0.6F + 0.4F * sin((float)(Frame.time() * 6.0));
         Ui.circleGlow(ctx, x + 13.0F, y + h / 2.0F, 2.4F, 5.0F, Colors.withAlpha(16731486, 0.6F * pulse));
         Ui.circle(ctx, x + 13.0F, y + h / 2.0F, 2.6F, -45730);
         Ui.text(ctx, Fonts.BOLD, title, x + 23.0F, y + 12.5F, 7.0F, -723724);
         Ui.text(ctx, Fonts.REGULAR, hint, x + 23.0F, y + 21.5F, 5.6F, -8026747);
         this.hit(x, y, w, h, b -> {
            LivePreview.stop();
            ClickGuiScreen.click(false);
         });
         Ui.popAlpha();
      }
   }

   private void drawTooltip(DrawContext ctx) {
      String tip = this.hoverTip;
      if (tip != null && this.cfg().tooltips.on() && this.dragRow == null) {
         this.hoverTime = this.hoverTime + Frame.delta();
         float a = Easing.outCubic((this.hoverTime - 0.35F) * 5.0F);
         if (!(a <= 0.0F)) {
            List<String> lines = Ui.wrap(Fonts.REGULAR, tip, 6.2F, 150.0F);
            float tw = 0.0F;

            for (String l : lines) {
               tw = Math.max(tw, Ui.width(Fonts.REGULAR, l, 6.2F));
            }

            float bw = tw + 14.0F;
            float bh = lines.size() * 8.5F + 8.0F;
            float tx = Math.max(4.0F, Math.min(this.mx + 10.0F, this.lw - bw - 4.0F));
            float ty = Math.max(4.0F, Math.min(this.my + 12.0F, this.lh - bh - 4.0F));
            Ui.pushAlpha(a);
            DeckStyle.glass(ctx, tx, ty, bw, bh, 6.0F, 0.97F, 0.8F);

            for (int i = 0; i < lines.size(); i++) {
               Ui.text(ctx, Fonts.REGULAR, (String)lines.get(i), tx + 7.0F, ty + 10.0F + i * 8.5F, 6.2F, -4473925);
            }

            Ui.popAlpha();
         }
      } else {
         this.hoverTime = 0.0F;
      }
   }

   private void openConfigs() {
   }

   @Override
   protected void onDropFiles(List<Path> paths) {
   }

   private void setCategory(Category c) {
      this.configsOpen = false;
      if (this.category != c || this.searching() || this.filter == ModuleFilter.FAVORITED) {
         if (this.filter == ModuleFilter.FAVORITED) {
            this.setFilter(ModuleFilter.ALL);
         }

         this.category = c;
         lastCategory = c;
         this.setSearch("");
         this.searchFocused = false;
         this.scrollTarget = 0.0F;
         this.scroll.snap(0.0F);
         this.titleFade.snap(0.0F);
         ClickGuiScreen.click(true);
      }
   }

   private void setFilter(ModuleFilter value) {
      this.configsOpen = false;
      if (this.filter != value) {
         this.filter = value;
         lastFilter = value;
         this.scrollTarget = 0.0F;
         this.titleFade.snap(0.0F);
         ClickGuiScreen.click(true);
      }
   }

   private void setSearch(String value) {
      boolean was = this.searching();
      this.searchEdit.deselect();
      this.search = value;
      this.scrollTarget = 0.0F;
      if (was != this.searching()) {
         this.titleFade.snap(0.0F);
      }
   }

   private static float clamp(float v, float max) {
      return Float.isFinite(v) && Float.isFinite(max) ? Math.max(0.0F, Math.min(v, max)) : 0.0F;
   }

   @Override
   protected boolean onMouseDown(double mouseX, double mouseY, int button) {
      if (this.closing) {
         return true;
      }

      if (OptionGallery.active()) {
         return OptionGallery.mouseClicked(mouseX, mouseY, button);
      }

      float cx = (float)(mouseX / this.s);
      float cy = (float)(mouseY / this.s);
      if (this.binding != null) {
         this.binding = null;
         return true;
      }

      if (this.configsOpen && this.configs.click(cx, cy, button)) {
         return true;
      }

      this.clickX = cx;
      this.clickY = cy;
      this.searchFocused = false;
      this.searchEdit.deselect();

      for (int i = this.hits.size() - 1; i >= 0; i--) {
         DeckScreen.Hit h = (DeckScreen.Hit)this.hits.get(i);
         if (cx >= h.x() && cx < h.x() + h.w() && cy >= h.y() && cy < h.y() + h.h()) {
            h.action().accept(button);
            return true;
         }
      }

      if (LivePreview.active()) {
         LivePreview.stop();
         ClickGuiScreen.click(false);
         return true;
      } else {
         this.closeDrawer();
         return true;
      }
   }

   @Override
   protected boolean onMouseDrag(double mouseX, double mouseY, int button, double offsetX, double offsetY) {
      if (this.dragRow != null) {
         this.dragRow.mouseDragged((float)(mouseX / this.s), (float)(mouseY / this.s), false);
         return true;
      } else {
         return false;
      }
   }

   @Override
   protected boolean onMouseUp(double mouseX, double mouseY, int button) {
      if (this.dragRow != null) {
         this.dragRow.mouseReleased();
         this.dragRow = null;
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
      if (!Double.isFinite(verticalAmount) || this.closing) {
         return true;
      }

      if (OptionGallery.active()) {
         return OptionGallery.mouseScrolled(verticalAmount);
      }

      float cx = (float)(mouseX / this.s);
      float cy = (float)(mouseY / this.s);
      if (this.configsOpen && this.configs.scroll(cx, cy, verticalAmount)) {
         return true;
      }

      if (this.overDrawer(cx, cy)) {
         this.drawerScrollTarget = clamp(this.drawerScrollTarget - (float)verticalAmount * 28.0F, this.drawerScrollMax);
         return true;
      }

      if (Ui.hover(cx, cy, this.dockLeft, this.dockTop - 6.0F, this.dockRight - this.dockLeft, 52.0F)) {
         if (!this.searching()) {
            int next = Math.floorMod(this.category.ordinal() + (verticalAmount < 0.0 ? 1 : -1), Category.values().length);
            this.setCategory(Category.values()[next]);
         }

         return true;
      } else {
         this.scrollTarget = clamp(this.scrollTarget - (float)verticalAmount * 36.0F, this.scrollMax);
         return true;
      }
   }

   @Override
   protected boolean onKey(int key, int scancode, int modifiers) {
      if (OptionGallery.active()) {
         return OptionGallery.keyPressed(key, ctrl(modifiers));
      }

      if (this.configsOpen) {
         if (key == 256) {
            if (this.configs.cancelCreate()) {
               return true;
            }

            this.configsOpen = false;
            return true;
         } else if (ctrl(modifiers) && key == 70) {
            this.configsOpen = false;
            this.searchFocused = true;
            return true;
         } else if (!this.configs.editing() && ClickGuiModule.matchesKey(key, scancode)) {
            this.close();
            return true;
         } else {
            return this.configs.key(key, ctrl(modifiers));
         }
      } else if (this.binding != null) {
         if (key == 256) {
            this.binding = null;
         } else if (key != 259 && key != 261) {
            this.binding.setKey(key);
            this.binding = null;
            ClickGuiScreen.click(true);
         } else {
            this.binding.setKey(-1);
            this.binding = null;
         }

         return true;
      } else {
         if (ctrl(modifiers) && key == 70) {
            this.searchFocused = true;
            return true;
         }

         if (this.searchFocused) {
            if (this.searchEdit.handle(key, ctrl(modifiers), this.search, this::setSearch)) {
               return true;
            }

            if (key == 256) {
               if (!this.search.isEmpty()) {
                  this.setSearch("");
               } else {
                  this.searchFocused = false;
               }

               return true;
            }

            if (key == 257 || key == 335) {
               List<Module> mods = this.visibleModules();
               if (!mods.isEmpty() && this.drawer != mods.get(0)) {
                  this.openDrawer((Module)mods.get(0));
               }

               return true;
            }
         }

         if (key == 256) {
            if (LivePreview.active()) {
               LivePreview.stop();
            } else if (!this.search.isEmpty()) {
               this.setSearch("");
            } else if (this.drawer != null) {
               this.closeDrawer();
            } else {
               this.close();
            }

            return true;
         } else if (ClickGuiModule.matchesKey(key, scancode) && !this.searchFocused) {
            this.close();
            return true;
         } else {
            return false;
         }
      }
   }

   @Override
   protected boolean onChar(String text) {
      if (this.configsOpen) {
         return this.configs.type(text);
      }

      if (this.binding == null && !this.closing) {
         if (System.nanoTime() - this.openedNanos < 150000000L) {
            return true;
         }

         if (OptionGallery.active()) {
            return OptionGallery.charTyped(text);
         }

         String str = text;
         if (str != null && !str.isEmpty()) {
            if (!this.searchFocused) {
               if (str.isBlank()) {
                  return false;
               }

               this.searchFocused = true;
            }

            this.searchEdit.insert(this.search, str, this::setSearch);
            return true;
         } else {
            return false;
         }
      } else {
         return true;
      }
   }

   public void close() {
      LivePreview.stop();
      OptionGallery.close();
      Stage.releaseCard();
      if (!this.closing) {
         this.closing = true;
         this.searchFocused = false;
         this.binding = null;
         Wifi.saveNow();
      } else {
         this.closeNow();
      }
   }

   private void closeNow() {
      if (this.client != null) {
         this.client.setScreen(null);
      }
   }

   public void removed() {
      LivePreview.stop();
      OptionGallery.close();
      Stage.releaseCard();
      Wifi.saveNow();
      super.removed();
   }

   @Environment(EnvType.CLIENT)
   private record DockItem(String id, String label, String icon, Runnable action, boolean active, boolean isCategory) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Group {
      final String title;
      final List<DeckRows.Row> rows = new ArrayList();
      final Anim show = new Anim(1.0F, 13.0F);

      Group(String title) {
         this.title = title;
      }
   }

   @Environment(EnvType.CLIENT)
   private record Hit(float x, float y, float w, float h, IntConsumer action) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Tile {
      final Spring x = new Spring(0.0F, 230.0F, 25.0F);
      final Spring y = new Spring(0.0F, 230.0F, 25.0F);
      final Anim hover = new Anim(13.0F);
      final Anim on;
      final Anim appear = new Anim(0.0F, 10.0F);
      final Spring press = new Spring(0.0F, 520.0F, 24.0F);
      final Anim gear = new Anim(14.0F);
      float tx;
      float ty;
      float delay;
      boolean placed;
      boolean live;
      float pulse;
      List<String> description;

      Tile(boolean enabled) {
         this.on = new Anim(enabled ? 1.0F : 0.0F, 12.0F);
      }
   }
}
