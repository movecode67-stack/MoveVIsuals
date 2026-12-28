package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.FileSetting;
import com.poppo.wifiVisuals.client.core.setting.KillSoundSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class OptionGallery {
   private static final float BASE_W = 960.0F;
   private static final float BASE_H = 540.0F;
   private static final float CARD_MIN = 168.0F;
   private static final float GAP = 10.0F;
   private static final float LABEL_H = 21.0F;
   private static final float HEAD = 56.0F;
   private static final float SOUND_MIN = 116.0F;
   private static final float SOUND_H = 30.0F;
   private static final float SOUND_GAP = 6.0F;
   private static final float PLAY_SIZE = 21.0F;
   private static ModeSetting setting;
   private static Module owner;
   private static final Anim open = new Anim(0.0F, 10.0F);
   private static double openedAt;
   private static String search = "";
   private static final SearchEdit SEARCH_EDIT = new SearchEdit();
   private static final Map<String, Stage> STAGES = new HashMap();
   private static final Map<String, Anim> HOVER = new HashMap();
   private static final Map<String, Anim> LIVE = new HashMap();
   private static String pointed;
   private static double pointedSince;
   private static boolean playPointed;
   private static final double PLAY_AFTER = 0.18;
   private static final Map<Setting<?>, Module> OWNERS = new IdentityHashMap();
   private static final List<OptionGallery.SoundCue> SOUND_CUES = new ArrayList();
   private static float k = 1.0F;
   private static float lw = 960.0F;
   private static float lh = 540.0F;
   private static float px;
   private static float py;
   private static float pw;
   private static float ph;
   private static float gx;
   private static float gy;
   private static float gw;
   private static float gh;
   private static float cardW;
   private static float cardH;
   private static float previewH;
   private static float gap;
   private static int cols = 3;
   private static final Anim scroll = new Anim(0.0F, 16.0F);
   private static float scrollTarget;
   private static float scrollMax;
   private static final List<String> shown = new ArrayList();
   private static final Anim closeHover = new Anim(14.0F);
   private static boolean jumpToPick;

   private OptionGallery() {
   }

   public static boolean supports(ModeSetting s) {
      return s != null && !(s instanceof FileSetting) && s.modes.size() >= 2;
   }

   public static void open(ModeSetting s) {
      if (supports(s)) {
         if (setting != s) {
            releaseStages();
            HOVER.clear();
         }

         setting = s;
         owner = ownerOf(s);
         changeSearch("");
         openedAt = Frame.time();
         open.snap(Math.min(open.get(), 0.001F));
         SOUND_CUES.clear();
         jumpToPick = !(s instanceof KillSoundSetting);
         if (!jumpToPick) {
            scrollTarget = 0.0F;
            scroll.snap(0.0F);
         }

         ClickGuiScreen.whoosh();
      }
   }

   public static boolean active() {
      return setting != null;
   }

   public static void close() {
      if (setting != null) {
         SOUND_CUES.clear();
         releaseStages();
         setting = null;
         owner = null;
         changeSearch("");
         HOVER.clear();
         shown.clear();
         open.snap(0.0F);
      }
   }

   private static void releaseStages() {
      for (Stage stage : STAGES.values()) {
         stage.release();
      }

      STAGES.clear();
      LIVE.clear();
      pointed = null;
      playPointed = false;
      if (owner instanceof StillPreview stills) {
         stills.releaseStills();
      }
   }

   public static boolean covers(DrawContext ctx, float x, float y, float w, float h) {
      if (setting != null && !(open.get() < 0.98F)) {
         float[] a = Gui.toScreen(ctx, x, y);
         float[] b = Gui.toScreen(ctx, x + w, y + h);
         return a[0] >= px * k && a[1] >= py * k && b[0] <= (px + pw) * k && b[1] <= (py + ph) * k;
      } else {
         return false;
      }
   }

   private static Module ownerOf(Setting<?> s) {
      Module m = (Module)OWNERS.get(s);
      if (m != null) {
         return m;
      }

      if (Wifi.modules() == null) {
         return null;
      }

      for (Module mod : Wifi.modules().all()) {
         for (Setting<?> x : mod.settings()) {
            if (x == s) {
               OWNERS.put(s, mod);
               return mod;
            }
         }
      }

      return null;
   }

   private static OptionGallery.Kind kind() {
      if (setting instanceof KillSoundSetting) {
         return OptionGallery.Kind.SOUND;
      }

      if (owner != null && setting != null) {
         if (owner instanceof MenuBackground menu && setting == menu.background) {
            return OptionGallery.Kind.BACKDROP;
         } else if (owner instanceof Theme theme && setting == theme.palette) {
            return OptionGallery.Kind.PALETTE;
         } else if (setting.id.contains("sound")) {
            return OptionGallery.Kind.PLAIN;
         } else if (owner instanceof HudModule) {
            return OptionGallery.Kind.HUD;
         } else if (owner instanceof OptionPreview live && setting instanceof ModeSetting mode && live.previews(mode)) {
            return OptionGallery.Kind.OPTION;
         } else {
            if (owner instanceof Previewable) {
               return OptionGallery.Kind.PLAIN;
            }

            try {
               return owner.preview() != null ? OptionGallery.Kind.STAGE : OptionGallery.Kind.PLAIN;
            } catch (RuntimeException e) {
               return OptionGallery.Kind.PLAIN;
            }
         }
      } else {
         return OptionGallery.Kind.PLAIN;
      }
   }

   public static void render(DrawContext ctx, float width, float height, float mouseX, float mouseY) {
      if (setting != null) {
         if (setting instanceof KillSoundSetting sounds) {
            sounds.refresh();
         }

         double now = Frame.time();
         SOUND_CUES.removeIf(cue -> {
            if (cue.at > now) {
               return false;
            }

            cue.play.run();
            return true;
         });
         ClickGuiModule c = Wifi.modules() != null ? Wifi.modules().get(ClickGuiModule.class) : null;
         float speed = c != null ? c.animSpeed.f() : 1.0F;
         open.setSpeed(10.0F * speed);
         float p = open.to(1.0F);
         float e = Easing.outCubic(p);
         float scale = c != null ? c.scale.f() : 1.0F;
         k = scale * Math.min(width / 960.0F, height / 540.0F);
         k = Math.max(0.3F, Math.min(k, Math.min(width / 560.0F, height / 340.0F)));
         lw = width / k;
         lh = height / k;
         float mx = mouseX / k;
         float my = mouseY / k;
         Ui.push(ctx);
         Ui.scale(ctx, k, k);
         Ui.pushAlpha(e);
         Ui.gradV(ctx, 0.0F, 0.0F, lw, lh, 0.0F, DeckStyle.black(0.62F), DeckStyle.black(0.78F));
         pw = Math.min(lw - 56.0F, 900.0F);
         ph = lh - 50.0F;
         OptionGallery.Kind kind = kind();
         layoutCards(kind);
         px = (lw - pw) / 2.0F;
         py = (lh - ph) / 2.0F + (1.0F - e) * 14.0F;
         Ui.shadow(ctx, px, py, pw, ph, 18.0F, 30.0F, DeckStyle.accent(0.0F, 0.12F));
         DeckStyle.glass(ctx, px, py, pw, ph, 18.0F, 0.97F, 1.4F);
         float ln = (pw - 80.0F) / 2.0F;
         Ui.gradH(ctx, px + 40.0F, py, ln, 1.2F, 0.6F, DeckStyle.accent(0.0F, 0.0F), Theme.accent(0.0F));
         Ui.gradH(ctx, px + 40.0F + ln, py, ln, 1.2F, 0.6F, Theme.accent(0.4F), DeckStyle.accent(0.4F, 0.0F));
         List<String> list = filtered();
         drawHeader(ctx, mx, my, list.size());
         drawGrid(ctx, mx, my, list, kind);
         Ui.popAlpha();
         Ui.pop(ctx);
      }
   }

   private static List<String> filtered() {
      shown.clear();
      String q = search.trim().toLowerCase(Locale.ROOT);

      for (String m : setting.modes) {
         if (q.isEmpty() || setting.modeName(m).toLowerCase(Locale.ROOT).contains(q) || m.toLowerCase(Locale.ROOT).contains(q)) {
            shown.add(m);
         }
      }

      return shown;
   }

   static String countLabel(int count, int total) {
      if (count != total) {
         return count + " / " + total;
      }

      String key = "wifi.ui.gallery.count";
      return Lang.has(key) ? Lang.get(key, count) : count + " to choose from";
   }

   private static void drawHeader(DrawContext ctx, float mx, float my, int count) {
      float x = px + 20.0F;
      float top = py + 14.0F;
      String mod = owner != null ? owner.displayName() : "";
      Ui.circle(ctx, x + 2.0F, top + 5.0F, 1.6F, DeckStyle.accent(0.0F, 0.95F));
      MenuStyle.caps(ctx, mod, x + 7.0F, top + 5.0F, 4.8F, 1.2F, -8026747);
      Ui.textMid(ctx, Fonts.BOLD, setting.displayName(), x, top + 22.0F, 11.0F, -723724);
      float tw = Ui.width(Fonts.BOLD, setting.displayName(), 11.0F);
      String cnt = countLabel(count, setting.modes.size());
      Ui.textMid(ctx, Fonts.REGULAR, cnt, x + tw + 9.0F, top + 23.0F, 6.2F, -8026747);
      float cs = 18.0F;
      float cx = px + pw - 20.0F - cs;
      float cy = top + 4.0F;
      boolean hc = Ui.hover(mx, my, cx, cy, cs, cs);
      float hv = closeHover.to(hc ? 1.0F : 0.0F);
      Ui.circle(ctx, cx + cs / 2.0F, cy + cs / 2.0F, cs / 2.0F, Colors.lerp(268435455, 872372842, hv));
      Ui.icon(ctx, "close", cx + cs / 2.0F - 4.0F, cy + cs / 2.0F - 4.0F, 8.0F, Colors.lerp(-4473925, -723724, hv));
      float sw = 150.0F;
      float sh = 18.0F;
      float sx = cx - 10.0F - sw;
      float sy = cy;
      Ui.rect(ctx, sx, sy, sw, sh, 6.0F, search.isEmpty() ? 268435455 : 452984831);
      Ui.stroke(ctx, sx, sy, sw, sh, 6.0F, 1.0F, search.isEmpty() ? DeckStyle.white(0.05F) : DeckStyle.accent(0.0F, 0.55F));
      Ui.icon(ctx, "search", sx + 6.0F, sy + sh / 2.0F - 3.5F, 7.0F, search.isEmpty() ? -8026747 : Theme.accent(0.0F));
      if (search.isEmpty()) {
         Ui.textMid(ctx, Fonts.REGULAR, Lang.get("wifi.ui.gallery.search"), sx + 17.0F, sy + sh / 2.0F, 6.0F, -8026747);
      } else {
         boolean blink = !SEARCH_EDIT.selected() && Frame.time() % 1.0 < 0.55;
         String shownText = Ui.ellipsize(Fonts.REGULAR, search, 6.4F, sw - 26.0F);
         SEARCH_EDIT.highlight(ctx, shownText, sx + 17.0F, sy + sh / 2.0F, 6.4F);
         float w = Ui.textMid(ctx, Fonts.REGULAR, shownText, sx + 17.0F, sy + sh / 2.0F, 6.4F, -723724);
         if (blink) {
            Ui.rect(ctx, sx + 17.5F + w, sy + 4.5F, 0.8F, sh - 9.0F, 0.0F, Theme.accent(0.0F));
         }
      }

      Ui.rect(ctx, px + 14.0F, py + 56.0F - 6.0F, pw - 28.0F, 1.0F, 0.0F, DeckStyle.white(0.06F));
      if (setting instanceof KillSoundSetting) {
         String label = Lang.get("wifi.module.hit_sounds.open_folder");
         float fw = Ui.width(Fonts.REGULAR, label, 6.5F) + 14.0F;
         float fx = sx - fw - 8.0F;
         boolean hover = Ui.hover(mx, my, fx, sy, fw, sh);
         Ui.rect(ctx, fx, sy, fw, sh, 5.0F, hover ? 452984831 : 268435455);
         Ui.textMid(ctx, Fonts.REGULAR, label, fx + 7.0F, sy + sh * 0.5F, 6.5F, hover ? -723724 : -4473925);
      }
   }

   private static void layoutCards(OptionGallery.Kind kind) {
      boolean sound = kind == OptionGallery.Kind.SOUND;
      boolean hats = owner instanceof Cosmetics cosmetics && (setting == cosmetics.hatStyle || setting == cosmetics.hatMode);
      boolean balloons = owner instanceof Cosmetics cosmetics && setting == cosmetics.balloonStyle;
      if (hats && setting.modes.size() == 2) {
         pw = Math.min(pw, 650.0F);
      }

      gw = pw - 32.0F;
      gap = sound ? 6.0F : 10.0F;
      float min = sound ? 116.0F : 168.0F;
      cols = Math.max(2, (int)Math.floor((gw + gap) / (min + gap)));
      if (hats) {
         cols = Math.min(4, setting.modes.size());
      }

      if (balloons || owner instanceof Cosmetics && !hats) {
         cols = 3;
      }

      cardW = (gw - (cols - 1) * gap) / cols;
      previewH = sound ? 0.0F : Math.round(cardW * 0.56F);
      cardH = sound ? 30.0F : previewH + 21.0F;
      if (hats || balloons) {
         int rows = (setting.modes.size() + cols - 1) / cols;
         float padding = 76.0F + (rows - 1) * gap;
         float available = (float)Math.floor((ph - padding) / rows) - 21.0F;
         previewH = Math.min(previewH, Math.max(Math.round(cardW * 0.49F), available));
         cardH = previewH + 21.0F;
         ph = Math.min(ph, padding + rows * cardH);
      }
   }

   private static void drawGrid(DrawContext ctx, float mx, float my, List<String> list, OptionGallery.Kind kind) {
      gx = px + 16.0F;
      gy = py + 56.0F;
      gh = ph - 56.0F - 12.0F;
      boolean sound = kind == OptionGallery.Kind.SOUND;
      int rows = (list.size() + cols - 1) / cols;
      float content = rows * cardH + Math.max(0, rows - 1) * gap + 8.0F;
      scrollMax = Math.max(0.0F, content - gh);
      if (jumpToPick) {
         jumpToPick = false;
         int at = Math.max(0, list.indexOf(setting.get()));
         float rowY = at / cols * (cardH + gap);
         scrollTarget = rowY - (gh - cardH) / 2.0F;
         scroll.snap(clamp(scrollTarget, scrollMax));
      }

      scrollTarget = clamp(scrollTarget, scrollMax);
      float sc = scroll.to(scrollTarget);
      if (!Float.isFinite(sc)) {
         scroll.snap(0.0F);
         sc = 0.0F;
      }

      boolean inside = Ui.hover(mx, my, gx - 4.0F, gy, gw + 8.0F, gh);
      boolean stageOk = kind == OptionGallery.Kind.STAGE && Stage.available();
      double since = Frame.time() - openedAt;
      String under = null;
      Ui.pushScissor(ctx, gx - 6.0F, gy, gw + 12.0F, gh);

      for (int i = 0; i < list.size(); i++) {
         String mode = (String)list.get(i);
         int col = i % cols;
         int row = i / cols;
         float x = gx + col * (cardW + gap);
         float y = gy + 4.0F + row * (cardH + gap) - sc;
         if (!(y + cardH < gy - 4.0F) && !(y > gy + gh + 4.0F)) {
            float in = Easing.outCubic(Easing.clamp01((float)((since - Math.min(i, 14) * 0.022) / 0.28)));
            boolean hov = inside && Ui.hover(mx, my, x, y, cardW, cardH);
            if (hov) {
               under = mode;
            }

            Anim ha = (Anim)HOVER.computeIfAbsent(mode, m -> new Anim(14.0F));
            float hv = ha.to(hov ? 1.0F : 0.0F);
            boolean sel = setting.is(mode);
            float lift = sound ? 0.0F : (1.0F - in) * 10.0F - hv * 1.5F;
            Ui.pushAlpha(in);
            if (sound) {
               drawSoundCard(ctx, mode, x, y, mx, my, hv, sel);
            } else {
               drawCard(ctx, mode, kind, stageOk, x, y + lift, hv, sel);
            }

            Ui.popAlpha();
         }
      }

      if (under == null || !under.equals(pointed)) {
         pointed = under;
         pointedSince = Frame.time();
      }

      playPointed = pointed != null && Frame.time() - pointedSince > 0.18;
      if (list.isEmpty()) {
         Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.gallery.nothing"), gx + gw / 2.0F, gy + 40.0F, 6.6F, -8026747);
      }

      Ui.popScissor(ctx);
      if (sc > 1.0F) {
         Ui.gradV(ctx, gx - 6.0F, gy, gw + 12.0F, 12.0F, 0.0F, Colors.withAlpha(1579032, 0.9F), Colors.withAlpha(1579032, 0.0F));
      }

      if (scrollMax - sc > 1.0F) {
         Ui.gradV(ctx, gx - 6.0F, gy + gh - 14.0F, gw + 12.0F, 14.0F, 0.0F, Colors.withAlpha(986895, 0.0F), Colors.withAlpha(986895, 0.95F));
      }

      if (scrollMax > 0.0F) {
         float barH = Math.max(18.0F, gh * gh / (gh + scrollMax));
         float barY = gy + (gh - barH) * Easing.clamp01(sc / scrollMax);
         Ui.rect(ctx, px + pw - 8.0F, barY, 2.4F, barH, 1.2F, DeckStyle.accent(0.0F, 0.6F));
      }
   }

   private static void drawSoundCard(DrawContext ctx, String mode, float x, float y, float mx, float my, float hover, boolean selected) {
      int fill = selected ? DeckStyle.accent(0.0F, 0.19F) : Colors.lerp(268435455, 452984831, hover);
      Ui.rect(ctx, x, y, cardW, cardH, 6.0F, fill);
      Ui.stroke(ctx, x, y, cardW, cardH, 6.0F, 1.0F, selected ? Theme.accent(0.0F) : DeckStyle.white(0.09F));
      boolean playable = !mode.equals("none");
      float width = cardW - (playable ? 39.0F : 18.0F);
      String label = Ui.ellipsize(Fonts.BOLD, setting.modeName(mode), 7.0F, width);
      Ui.textMid(ctx, Fonts.BOLD, label, x + 9.0F, y + cardH * 0.5F, 7.0F, selected ? -723724 : -4473925);
      if (playable) {
         float bx = playX(x);
         float by = playY(y);
         boolean onPlay = Ui.hover(mx, my, bx, by, 21.0F, 21.0F);
         Ui.rect(ctx, bx, by, 21.0F, 21.0F, 5.0F, onPlay ? Theme.accent(0.0F) : DeckStyle.accent(0.0F, 0.24F));
         Ui.icon(ctx, "play", bx + 6.0F, by + 6.0F, 9.0F, onPlay ? -15856114 : -723724);
      }
   }

   private static float playX(float x) {
      return x + cardW - 21.0F - 5.0F;
   }

   private static float playY(float y) {
      return y + (cardH - 21.0F) * 0.5F;
   }

   private static void drawCard(DrawContext ctx, String mode, OptionGallery.Kind kind, boolean stageOk, float x, float y, float hv, boolean sel) {
      float r = 10.0F;
      if (sel) {
         Ui.shadow(ctx, x, y, cardW, cardH, r, 10.0F, DeckStyle.accent(0.0F, 0.35F));
      } else if (hv > 0.01F) {
         Ui.shadow(ctx, x, y + 2.0F, cardW, cardH, r, 10.0F, DeckStyle.black(0.35F * hv));
      }

      Ui.rect(ctx, x, y, cardW, cardH, r, Colors.lerp(DeckStyle.white(0.035F), DeckStyle.white(0.06F), hv));
      float ix = x + 4.0F;
      float iy = y + 4.0F;
      float iw = cardW - 8.0F;
      float ih = previewH - 4.0F;
      Ui.pushScissor(ctx, ix, iy, iw, ih);
      switch (kind) {
         case STAGE:
            drawStage(ctx, mode, stageOk, ix, iy, iw, ih);
            break;
         case HUD:
            drawHud(ctx, mode, ix, iy, iw, ih);
            break;
         case SOUND:
         default:
            drawPlain(ctx, mode, ix, iy, iw, ih);
            break;
         case PALETTE:
            int a = Theme.paletteColor(mode, false);
            int b = Theme.paletteColor(mode, true);
            Ui.gradV(ctx, ix, iy, iw, ih, 7.0F, Colors.lerp(-15000805, a, 0.19F), -15395563);
            Ui.gradH(ctx, ix + 12.0F, iy + ih / 2.0F - 6.0F, iw - 24.0F, 12.0F, 6.0F, a, b);
            break;
         case BACKDROP:
            MenuBackground menu = (MenuBackground)owner;
            if (menu.hasPreview(mode)) {
               menu.drawPreview(ctx, mode, ix, iy, iw, ih);
            } else {
               drawPlain(ctx, mode, ix, iy, iw, ih);
            }
            break;
         case OPTION:
            ((OptionPreview)owner).drawOption(ctx, setting, mode, ix, iy, iw, ih);
      }

      Ui.popScissor(ctx);
      float ly = y + previewH + 10.5F;
      float room = cardW - 20.0F - (sel ? 16.0F : 0.0F);
      Ui.textMid(
         ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, setting.modeName(mode), 6.6F, room), x + 9.0F, ly, 6.6F, sel ? -723724 : Colors.lerp(-4473925, -723724, hv)
      );
      if (sel) {
         float bx = x + cardW - 19.0F;
         float by = ly - 6.0F;
         Ui.gradH(ctx, bx, by, 12.0F, 12.0F, 6.0F, Theme.accent(0.0F), Theme.accent(0.35F));
         Ui.icon(ctx, "check", bx + 3.0F, by + 3.0F, 6.0F, -15856114);
      }

      int edge = sel ? Theme.accent(0.0F) : Colors.lerp(DeckStyle.white(0.06F), DeckStyle.white(0.22F), hv);
      Ui.stroke(ctx, x, y, cardW, cardH, r, sel ? 1.4F : 1.0F, edge);
   }

   private static void drawStage(DrawContext ctx, String mode, boolean ok, float x, float y, float w, float h) {
      if (owner instanceof StillPreview stills && stills.hasStill(setting, mode)) {
         drawStill(ctx, stills, mode, ok, x, y, w, h);
      } else {
         Stage stage = null;
         if (ok) {
            stage = (Stage)STAGES.computeIfAbsent(mode, m -> Stage.option(setting, m));
            if (stage.failed() || !stage.update(owner)) {
               stage = null;
            }
         }

         if (stage == null) {
            Ui.gradV(ctx, x, y, w, h, 7.0F, -14145496, -15263977);
            Ui.textCenter(
               ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, Lang.get("wifi.ui.stage.none"), 5.0F, w - 10.0F), x + w / 2.0F, y + h / 2.0F, 5.0F, -8026747
            );
         } else {
            StageView.draw(ctx, stage, x, y, w, h);
            stage.drawOverlay(ctx, x, y, w, h);
            float fade = stage.fade();
            if (fade > 0.01F) {
               Ui.rect(ctx, x, y, w, h, 0.0F, Colors.withAlpha(-15790321, Math.min(1.0F, fade)));
            }
         }
      }
   }

   private static void drawStill(DrawContext ctx, StillPreview stills, String mode, boolean ok, float x, float y, float w, float h) {
      boolean play = ok && playPointed && mode.equals(pointed);
      Stage stage = (Stage)STAGES.get(mode);
      float live = 0.0F;
      if (stage != null) {
         live = ((Anim)LIVE.computeIfAbsent(mode, m -> new Anim(8.0F))).to(play && !stage.failed() ? 1.0F : 0.0F);
      }

      if (!play && live < 0.01F) {
         if (stage != null) {
            stage.release();
            STAGES.remove(mode);
            LIVE.remove(mode);
         }

         stage = null;
      } else if (stage == null) {
         stage = Stage.option(setting, mode);
         STAGES.put(mode, stage);
      }

      if (stage != null && !stage.failed() && stage.update(owner)) {
         StageView.draw(ctx, stage, x, y, w, h);
      } else {
         live = 0.0F;
         Ui.gradV(ctx, x, y, w, h, 7.0F, -14145496, -15263977);
      }

      if (live < 0.99F) {
         stills.drawStill(ctx, setting, mode, x, y, w, h, 1.0F - live);
      }
   }

   private static void drawHud(DrawContext ctx, String mode, float x, float y, float w, float h) {
      Ui.gradV(ctx, x, y, w, h, 7.0F, -14145496, -15263977);
      HudModule hud = (HudModule)owner;
      float sc = Math.max(0.05F, hud.scale.f());
      float hw = hud.scaledWidth() / sc;
      float hh = hud.scaledHeight() / sc;
      if (!(hw > 1.0F) || !(hh > 1.0F)) {
         hw = 40.0F;
         hh = 12.0F;
      }

      float s = Math.min(2.2F, Math.min((w - 14.0F) / hw, (h - 10.0F) / hh));
      String old = setting.swapRaw(mode);
      Ui.push(ctx);

      try {
         Ui.translate(ctx, x + (w - hw * s) / 2.0F, y + (h - hh * s) / 2.0F);
         Ui.scale(ctx, s, s);
         hud.drawStyled(ctx, 1.0F, true);
      } catch (RuntimeException var16) {
      } finally {
         Ui.pop(ctx);
         setting.swapRaw(old);
      }
   }

   private static void drawPlain(DrawContext ctx, String mode, float x, float y, float w, float h) {
      int i = Math.max(0, setting.modes.indexOf(mode));
      float t = setting.modes.size() > 1 ? (float)i / (setting.modes.size() - 1) : 0.0F;
      Ui.gradV(ctx, x, y, w, h, 7.0F, Colors.withAlpha(Theme.accent(t), 0.22F), Colors.withAlpha(1184274, 0.95F));
      Ui.circleGlow(ctx, x + w / 2.0F, y + h * 0.42F, 6.0F, Math.min(w, h) * 0.45F, DeckStyle.accent(t, 0.18F));
      String icon = setting.id.contains("sound") ? "music" : "layers";
      Ui.icon(ctx, icon, x + w / 2.0F - 7.0F, y + h * 0.42F - 13.0F, 14.0F, DeckStyle.white(0.75F));
      Ui.textCenter(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, setting.modeName(mode), 8.0F, w - 12.0F), x + w / 2.0F, y + h * 0.42F + 12.0F, 8.0F, -723724);
   }

   private static float clamp(float v, float max) {
      return Float.isFinite(v) && Float.isFinite(max) ? Math.max(0.0F, Math.min(v, max)) : 0.0F;
   }

   public static boolean mouseClicked(double mouseX, double mouseY, int button) {
      if (setting == null) {
         return false;
      }

      float mx = (float)mouseX / k;
      float my = (float)mouseY / k;
      float cs = 18.0F;
      float cx = px + pw - 20.0F - cs;
      float cy = py + 18.0F;
      if (Ui.hover(mx, my, px, py, pw, ph) && !Ui.hover(mx, my, cx, cy, cs, cs)) {
         if (setting instanceof KillSoundSetting && button == 0) {
            String label = Lang.get("wifi.module.hit_sounds.open_folder");
            float fw = Ui.width(Fonts.REGULAR, label, 6.5F) + 14.0F;
            if (Ui.hover(mx, my, cx - 168.0F - fw, cy, fw, cs)) {
               CustomSounds.openFolder();
               return true;
            }
         }

         if (!Ui.hover(mx, my, gx - 4.0F, gy, gw + 8.0F, gh)) {
            return true;
         }

         float sc = scroll.get();

         for (int i = 0; i < shown.size(); i++) {
            int col = i % cols;
            int row = i / cols;
            float x = gx + col * (cardW + gap);
            float y = gy + 4.0F + row * (cardH + gap) - sc;
            if (Ui.hover(mx, my, x, y, cardW, cardH)) {
               String mode = (String)shown.get(i);
               if (setting instanceof KillSoundSetting) {
                  if (button != 0) {
                     return true;
                  }

                  if (!mode.equals("none") && Ui.hover(mx, my, playX(x), playY(y), 21.0F, 21.0F)) {
                     SOUND_CUES.clear();
                     if (owner instanceof KillEffects kills) {
                        double now = Frame.time();
                        kills.previewSound(mode, (delay, action) -> SOUND_CUES.add(new OptionGallery.SoundCue(now + delay.floatValue(), action)));
                     }

                     return true;
                  }
               }

               pick(mode);
               return true;
            }
         }

         return true;
      } else {
         close();
         ClickGuiScreen.click(false);
         return true;
      }
   }

   private static void pick(String mode) {
      if (!setting.is(mode)) {
         setting.set(mode);
      }

      ClickGuiScreen.click(true);
      close();
   }

   public static boolean mouseScrolled(double amount) {
      if (setting == null) {
         return false;
      }

      if (Double.isFinite(amount)) {
         scrollTarget = clamp(scrollTarget - (float)amount * 40.0F, scrollMax);
      }

      return true;
   }

   public static boolean keyPressed(int key, boolean control) {
      if (setting == null) {
         return false;
      }

      if (key == 256) {
         close();
         return true;
      }

      if (SEARCH_EDIT.handle(key, control, search, OptionGallery::changeSearch)) {
         return true;
      }

      if (key != 257 && key != 335) {
         return true;
      }

      if (!search.isEmpty() && !shown.isEmpty()) {
         pick((String)shown.get(0));
      }

      return true;
   }

   public static boolean charTyped(String text) {
      if (setting == null) {
         return false;
      }

      if (text == null || text.isEmpty()) {
         return true;
      }

      if (search.isEmpty() && text.isBlank()) {
         return true;
      }

      SEARCH_EDIT.insert(search, text, OptionGallery::changeSearch);
      return true;
   }

   private static void changeSearch(String value) {
      SEARCH_EDIT.deselect();
      search = value;
      scrollTarget = 0.0F;
   }

   @Environment(EnvType.CLIENT)
   private enum Kind {
      STAGE,
      HUD,
      SOUND,
      PALETTE,
      BACKDROP,
      OPTION,
      PLAIN;
   }

   @Environment(EnvType.CLIENT)
   private record SoundCue(double at, Runnable play) {
   }
}
