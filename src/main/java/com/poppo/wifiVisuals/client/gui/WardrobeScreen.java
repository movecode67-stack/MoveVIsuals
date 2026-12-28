package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.emotes.EmoteClip;
import com.poppo.wifiVisuals.client.emotes.EmoteIcons;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.entity.CapeLibrary;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.modules.entity.CustomCapes;
import com.poppo.wifiVisuals.client.modules.entity.Wings;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class WardrobeScreen extends CompatScreen {
   private static final float W = 716.0F;
   private static final float H = 404.0F;
   private static final float PAD = 16.0F;
   private static final float TOP = 60.0F;
   private static final float BOTTOM = 364.0F;
   private static final float LIST_W = 162.0F;
   private static final float ROW = 27.2F;
   private static final float GRID_W = 238.0F;
   private static final float GRID_X = 462.0F;
   private static final float GAP = 6.0F;
   private static final float TILE_W = 75.333336F;
   private static final float TILE_H = 72.0F;
   private static final float MID_X = 190.0F;
   private static final float MID_W = 258.0F;
   private static final float SEG_W = 252.0F;
   private static final float SEG_H = 24.0F;
   private static final float SEG_X = 418.0F;
   private static final float SEG_Y = 15.0F;
   private static final float CARD_W = 128.0F;
   private static final float CARD_H = 268.0F;
   private static final float CARD_STEP = 137.0F;
   private static final String CAPE = "cape";
   private static final float SIDE_W = 214.0F;
   private static final float SIDE_X = 486.0F;
   private static final float EMO_W = 452.0F;
   private static final float EMO_GAP = 6.0F;
   private static final float EMO_TILE = 85.6F;
   private static final float EMO_H = 72.0F;
   private static String slot = "skrzydla";
   private static String lastTrail;
   private final Screen parent;
   private WardrobeScreen.Page page = WardrobeScreen.Page.WARDROBE;
   private final Map<String, Anim> anims = new HashMap();
   private final List<WardrobeScreen.Hit> hits = new ArrayList();
   private final List<Stage> figures = new ArrayList();
   private final Anim open = new Anim(0.0F, 11.0F);
   private final Anim segment = new Anim(0.0F, 16.0F);
   private final Anim content = new Anim(1.0F, 12.0F);
   private float scale = 1.0F;
   private float left;
   private float top;
   private float mx;
   private float my;
   private float turn = -24.0F;
   private final Anim far = new Anim(7.5F, 7.0F);
   private final Anim lookAt = new Anim(1.0F, 7.0F);
   private final Anim above = new Anim(7.0F, 7.0F);
   private boolean turning;
   private float scroll;
   private float scrollTarget;
   private float scrollMax;
   private float outScroll;
   private float outTarget;
   private float outMax;
   private float emoScroll;
   private float emoTarget;
   private float emoMax;
   private int place = -1;
   private List<DeckRows.Row> rows;
   private String rowsTitle = "";
   private DeckRows.Row dragRow;
   private boolean sliding;
   private float slideX;
   private float slideW;
   private Wardrobe.Outfit renamed;
   private String typed = "";
   private final SearchEdit edit = new SearchEdit(24);
   private KeyBinding binding;
   private String note = "";
   private String tip;
   private double noteUntil;
   private Stage dancer;

   private WardrobeScreen(Screen parent) {
      super(Lang.text("wifi.wardrobe"));
      this.parent = parent;
   }

   public static void open() {
      MinecraftClient client = MinecraftClient.getInstance();
      if (!(client.currentScreen instanceof WardrobeScreen)) {
         client.setScreen(new WardrobeScreen(client.currentScreen));
      }
   }

   public static void emotes() {
      MinecraftClient client = MinecraftClient.getInstance();
      WardrobeScreen s = new WardrobeScreen(client.currentScreen instanceof WardrobeScreen w ? w.parent : client.currentScreen);
      s.page = WardrobeScreen.Page.EMOTES;
      s.segment.snap(WardrobeScreen.Page.EMOTES.ordinal());
      client.setScreen(s);
   }

   private static String t(String key) {
      return Lang.get("wifi.wardrobe." + key);
   }

   private float anim(String id, boolean on) {
      return ((Anim)this.anims.computeIfAbsent(id, k -> new Anim(on ? 1.0F : 0.0F, 15.0F))).to(on ? 1.0F : 0.0F);
   }

   private boolean over(float x, float y, float w, float h) {
      return Ui.hover(this.mx, this.my, x, y, w, h);
   }

   private void hit(float x, float y, float w, float h, IntConsumer action) {
      if (w > 0.0F && h > 0.0F) {
         this.hits.add(new WardrobeScreen.Hit(x, y, w, h, action));
      }
   }

   private static Cosmetics cosmetics() {
      return Wifi.modules().get(Cosmetics.class);
   }

   public boolean shouldPause() {
      return false;
   }

   private static List<WardrobeScreen.Choice> choices(String slot) {
      List<WardrobeScreen.Choice> all = new ArrayList();

      for (Wardrobe.Item i : Wardrobe.in(slot)) {
         all.add(new WardrobeScreen.Choice(i.id(), i.name(), false));
      }

      ModeSetting first = Cosmetics.style(slot);
      if (first != null) {
         for (String style : first.modes) {
            all.add(new WardrobeScreen.Choice(style, first.modeName(style), true));
         }
      }

      return all;
   }

   private static WardrobeScreen.Choice worn(String slot) {
      Wardrobe.Item i = Wardrobe.item((String)Wardrobe.worn().get(slot));
      if (i != null) {
         return new WardrobeScreen.Choice(i.id(), i.name(), false);
      }

      if (!Cosmetics.firstKindOn(slot)) {
         return null;
      }

      ModeSetting first = Cosmetics.style(slot);
      return new WardrobeScreen.Choice(first.get(), first.modeName(first.get()), true);
   }

   private void takeOff(String slot) {
      if (worn(slot) != null) {
         Cosmetics.wear(slot, null);
         Cosmetics.wearFirstKind(slot, null);
         this.rows = null;
         ClickGuiScreen.toggled(false);
      }
   }

   private void pick(String slot, WardrobeScreen.Choice c) {
      WardrobeScreen.Choice now = worn(slot);
      if (c.equals(now)) {
         this.takeOff(slot);
      } else {
         if (c.first) {
            Cosmetics.wearFirstKind(slot, c.id);
         } else {
            Cosmetics.wear(slot, c.id);
         }

         ClickGuiScreen.toggled(true);
      }
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      float in = Easing.outCubic(this.open.to(1.0F));
      this.scale = Math.min(1.9F, Math.min(this.width / 732.0F, this.height / 420.0F));
      this.left = (this.width - 716.0F * this.scale) / 2.0F;
      this.top = (this.height - 404.0F * this.scale) / 2.0F;
      this.mx = (mouseX - this.left) / this.scale;
      this.my = (mouseY - this.top) / this.scale;
      this.hits.clear();
      this.tip = null;
      Ui.push(ctx);
      Ui.translate(ctx, this.left, this.top + (1.0F - in) * 8.0F);
      Ui.scale(ctx, this.scale, this.scale);
      Ui.pushAlpha(in);
      this.window(ctx);
      this.header(ctx);
      Ui.pushAlpha(Easing.outCubic(this.content.to(1.0F)));
      Cosmetics.walking = this.page == WardrobeScreen.Page.WARDROBE && slot.equals("slad");
      if (this.page == WardrobeScreen.Page.WARDROBE) {
         this.list(ctx);
         this.figure(ctx);
         if (this.rows != null) {
            this.settings(ctx);
         } else {
            this.grid(ctx);
         }
      } else if (this.page == WardrobeScreen.Page.OUTFITS) {
         this.outfits(ctx);
      } else {
         this.emotePage(ctx);
      }

      Ui.popAlpha();
      this.note(ctx);
      Ui.popAlpha();
      Ui.pop(ctx);
   }

   private void window(DrawContext ctx) {
      Ui.shadow(ctx, 0.0F, 5.0F, 716.0F, 404.0F, 18.0F, 28.0F, -1342177280);
      Ui.gradV(ctx, 0.0F, 0.0F, 716.0F, 404.0F, 18.0F, -182707172, -133362419);
      Ui.pushScissor(ctx, 0.0F, 0.0F, 716.0F, 404.0F);
      double now = Frame.time();
      Ui.circleGlow(ctx, 319.0F + 14.0F * (float)Math.sin(now * 0.35), 150.0F, 60.0F, 190.0F, DeckStyle.accent(0.0F, 0.13F));
      Ui.circleGlow(ctx, 656.0F, 424.0F, 40.0F, 190.0F, DeckStyle.accent(0.6F, 0.1F));
      Ui.circleGlow(ctx, 40.0F, -20.0F, 40.0F, 160.0F, DeckStyle.accent(0.3F, 0.08F));
      Ui.popScissor(ctx);
      Ui.stroke(ctx, 0.0F, 0.0F, 716.0F, 404.0F, 18.0F, 1.0F, 385875967);
      Ui.gradH(ctx, 30.0F, 0.0F, 328.0F, 1.0F, 0.5F, DeckStyle.white(0.0F), DeckStyle.white(0.16F));
      Ui.gradH(ctx, 358.0F, 0.0F, 328.0F, 1.0F, 0.5F, DeckStyle.white(0.16F), DeckStyle.white(0.0F));
   }

   private void header(DrawContext ctx) {
      float hv = this.anim("back", this.over(16.0F, 14.0F, 26.0F, 26.0F));
      Ui.rect(ctx, 16.0F, 14.0F, 26.0F, 26.0F, 9.0F, Colors.lerp(268435455, 452984831, hv));
      Ui.icon(ctx, "chevron_left", 24.5F, 22.5F, 9.0F, -723724);
      this.hit(16.0F, 14.0F, 26.0F, 26.0F, b -> this.back());
      Ui.textMid(ctx, Fonts.DISPLAY, Lang.get("wifi.wardrobe"), 52.0F, 22.0F, 15.0F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, t(cosmetics().show.on() ? "seen" : "hidden"), 52.0F, 35.5F, 6.4F, -8026747);
      Ui.rect(ctx, 418.0F, 15.0F, 252.0F, 24.0F, 9.0F, 1073741824);
      Ui.stroke(ctx, 418.0F, 15.0F, 252.0F, 24.0F, 9.0F, 1.0F, 385875967);
      float half = 252.0F / WardrobeScreen.Page.values().length;
      float at = this.segment.to(this.page.ordinal());
      Ui.shadow(ctx, 420.0F + at * half, 17.0F, half - 4.0F, 20.0F, 7.0F, 8.0F, DeckStyle.accent(0.0F, 0.28F));
      Ui.gradH(ctx, 420.0F + at * half, 17.0F, half - 4.0F, 20.0F, 7.0F, Theme.accent(0.0F), Theme.accent(0.4F));

      for (WardrobeScreen.Page p : WardrobeScreen.Page.values()) {
         float x = 418.0F + p.ordinal() * half;
         float k = 1.0F - Math.min(1.0F, Math.abs(at - p.ordinal()));
         String label = t(p == WardrobeScreen.Page.WARDROBE ? "page.wardrobe" : (p == WardrobeScreen.Page.OUTFITS ? "page.outfits" : "page.emotes"));
         if (p == WardrobeScreen.Page.OUTFITS && !Wardrobe.outfits().isEmpty()) {
            label = label + "  " + Wardrobe.outfits().size();
         }

         Ui.textCenter(ctx, Fonts.BOLD, label, x + half / 2.0F, 27.0F, 7.0F, Colors.lerp(this.over(x, 15.0F, half, 24.0F) ? -723724 : -4473925, -15856114, k));
         this.hit(x, 15.0F, half, 24.0F, b -> this.go(p));
      }

      float gx = 676.0F;
      float gh = this.anim("gear", this.over(gx, 15.0F, 24.0F, 24.0F));
      boolean on = this.rows != null && this.page == WardrobeScreen.Page.WARDROBE && this.rowsTitle.equals(t("settings"));
      Ui.rect(ctx, gx, 15.0F, 24.0F, 24.0F, 9.0F, on ? DeckStyle.accent(0.0F, 0.28F) : Colors.lerp(268435455, 452984831, gh));
      Ui.icon(ctx, "gear", gx + 7.0F, 22.0F, 10.0F, on ? -723724 : Colors.lerp(-4473925, -723724, gh));
      this.hit(gx, 15.0F, 24.0F, 24.0F, b -> {
         if (this.page != WardrobeScreen.Page.WARDROBE) {
            this.go(WardrobeScreen.Page.WARDROBE);
         }

         Cosmetics c = cosmetics();
         EmotesModule m = dances();
         this.showRows(on ? null : t("settings"), c.show, c.others, c.othersNear, c.hatMode, m.view, m.others, m.volume, m.ownSound, m.othersSound);
      });
      Ui.rect(ctx, 16.0F, 50.0F, 684.0F, 1.0F, 0.0F, 385875967);
   }

   private void go(WardrobeScreen.Page next) {
      if (this.page != next) {
         this.page = next;
         this.rows = null;
         this.stopTyping(true);
         this.binding = null;
         this.place = -1;
         this.content.snap(0.0F);
         ClickGuiScreen.click(true);
      }
   }

   private void list(DrawContext ctx) {
      for (int i = 0; i <= Wardrobe.SLOTS.length; i++) {
         boolean cape = i == Wardrobe.SLOTS.length;
         String s = cape ? "cape" : Wardrobe.SLOTS[i];
         float y = 58.0F + i * 27.2F;
         float k = this.anim("slot:" + s, s.equals(slot));
         float hv = this.anim("sloth:" + s, this.over(16.0F, y, 162.0F, 27.2F));
         if (k > 0.01F) {
            Ui.pushAlpha(k);
            Ui.gradH(ctx, 16.0F, y + 0.8F, 162.0F, 25.6F, 8.0F, DeckStyle.accent(0.0F, 0.3F), DeckStyle.accent(0.4F, 0.1F));
            Ui.stroke(ctx, 16.0F, y + 0.8F, 162.0F, 25.6F, 8.0F, 1.0F, DeckStyle.accent(0.0F, 0.38F));
            Ui.popAlpha();
         }

         if (hv > 0.01F) {
            Ui.rect(ctx, 16.0F, y + 0.8F, 162.0F, 25.6F, 8.0F, DeckStyle.white(0.055F * hv * (1.0F - k)));
         }

         float bx = 19.6F;
         float by = y + 3.6000004F;
         String name;
         if (cape) {
            Capes capes = Wifi.modules().get(Capes.class);
            boolean on = capes.isEnabled() || Wifi.modules().<CustomCapes>get(CustomCapes.class).isEnabled();
            String id = capes.texture.get();
            CapeLibrary.Blend blend = on && id != null ? capes.library.blend(id) : null;
            box(ctx, bx, by, on);
            if (blend != null) {
               CapeGalleryScreen.swatch(ctx, blend.base(), bx + 5.0F, by + 2.0F, 10, 16, -1);
            } else {
               Ui.icon(ctx, on ? "user" : "plus", bx + 6.5F, by + 6.5F, 7.0F, -8026747);
            }

            name = !on
               ? t("nothing")
               : (String)capes.library.entries().stream().filter(e -> e.id().equals(id)).findFirst().map(CapeLibrary.Entry::name).orElse(t("nothing"));
         } else {
            WardrobeScreen.Choice c = worn(s);
            box(ctx, bx, by, c != null);
            if (c != null) {
               picture(ctx, c.id, bx + 1.5F, by + 1.5F, 17.0F);
            } else {
               Ui.icon(ctx, "plus", bx + 6.5F, by + 6.5F, 7.0F, -8026747);
            }

            name = c == null ? t("nothing") : c.name;
         }

         float tx = 46.0F;
         float tw = 126.0F;
         Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, t("slot." + s), 7.2F, tw), tx, y + 13.6F - 4.4F, 7.2F, -723724);
         Ui.textMid(
            ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, name, 6.0F, tw), tx, y + 13.6F + 5.0F, 6.0F, Colors.lerp(-8026747, -4473925, Math.max(k, hv))
         );
         if (cape) {
            Ui.icon(ctx, "chevron_right", 166.0F, y + 13.6F - 3.5F, 7.0F, Colors.lerp(-8026747, -723724, hv));
         }

         this.hit(16.0F, y, 162.0F, 27.2F, b -> {
            ClickGuiScreen.click(true);
            if (!cape) {
               slot = s;
               this.rows = null;
               this.scroll = this.scrollTarget = 0.0F;
            } else {
               Capes capes = Wifi.modules().get(Capes.class);
               Module custom = Wifi.modules().get(CustomCapes.class);
               CapeGalleryScreen.open(capes, custom.isEnabled() && !capes.isEnabled() ? custom : capes);
            }
         });
      }

      Cosmetics c = cosmetics();
      this.toggle(ctx, "show", t("show"), 20.0F, 383.0F, 154.0F, c.show.on(), c.show::toggle);
   }

   private static void box(DrawContext ctx, float x, float y, boolean filled) {
      if (filled) {
         Ui.rect(ctx, x, y, 20.0F, 20.0F, 6.0F, DeckStyle.white(0.09F));
      } else {
         Ui.stroke(ctx, x, y, 20.0F, 20.0F, 6.0F, 0.8F, DeckStyle.white(0.13F));
      }
   }

   private static void picture(DrawContext ctx, String id, float x, float y, float size) {
      Ui.push(ctx);
      Ui.translate(ctx, x, y);
      Ui.scale(ctx, size / 160.0F);
      Gui.texture(ctx, WifiVisualsClient.id("textures/kosmetyki/ikony/" + id + ".png"), 0, 0, 160, 160, DeckStyle.white(Ui.alpha()));
      Ui.pop(ctx);
   }

   private void toggle(DrawContext ctx, String id, String label, float x, float cy, float w, boolean on, Runnable flip) {
      float hv = this.anim("sw:" + id, this.over(x - 4.0F, cy - 9.0F, w + 8.0F, 18.0F));
      Ui.textMid(ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, label, 6.8F, w - 28.0F), x, cy, 6.8F, Colors.lerp(-4473925, -723724, Math.max(hv, on ? 0.7F : 0.0F)));
      DeckStyle.toggle(ctx, x + w - 21.0F, cy - 5.5F, 21.0F, 11.0F, this.anim("swk:" + id, on), hv);
      this.hit(x - 4.0F, cy - 9.0F, w + 8.0F, 18.0F, b -> {
         flip.run();
         ClickGuiScreen.toggled(!on);
      });
   }

   private void figure(DrawContext ctx) {
      boolean trail = slot.equals("slad");
      boolean balloon = worn("balonik") != null;
      boolean wide = Cosmetics.firstKindOn("skrzydla");
      float distance = this.far.to(wide ? 10.8F : (!trail && !balloon ? 7.5F : 9.6F));
      float look = this.lookAt.to(balloon ? 1.42F : (trail ? 1.12F : 1.0F));
      float tilt = this.above.to(trail ? 24.0F : 7.0F);
      float mid = 319.0F;
      float viewH = 290.0F;
      float middle = 54.0F + viewH / 2.0F;
      float block = viewH / (2.0F * distance * (float)Math.tan(Math.toRadians(12.0)));
      Ui.push(ctx);
      Ui.translate(ctx, mid, middle + look * (float)Math.cos(Math.toRadians(tilt)) * block + 2.0F);
      Ui.scale(ctx, 1.0F, trail ? 0.4F : 0.2F);
      Ui.circleGlow(ctx, 0.0F, 0.0F, 40.0F, 62.0F, DeckStyle.accent(0.0F, 0.3F));
      Ui.circleGlow(ctx, 0.0F, 0.0F, 14.0F, 30.0F, Integer.MIN_VALUE);
      Ui.pop(ctx);
      Map<String, String> on = Wardrobe.worn();
      Map<String, String> shown = on;
      if (on.get("slad") != null) {
         lastTrail = (String)on.get("slad");
      } else if (trail) {
         shown = new HashMap(on);
         shown.put("slad", lastTrail != null ? lastTrail : ((Wardrobe.Item)Wardrobe.in("slad").getFirst()).id());
      }

      if (!this.stage(ctx, 0, shown, true, this.turn, distance, look, tilt, 180.0F, 54.0F, 278.0F, viewH)) {
         Ui.icon(ctx, "user", mid - 16.0F, 170.0F, 32.0F, -8026747);
         Ui.textCenter(ctx, Fonts.REGULAR, t("no_world"), mid, 216.0F, 6.6F, -8026747);
      }

      this.hit(196.0F, 56.0F, 246.0F, 284.0F, b -> this.turning = true);
      String key = t("drag");
      String what = t("drag.what");
      float kw = Ui.width(Fonts.BOLD, key, 5.6F) + 9.0F;
      float total = kw + 4.0F + Ui.width(Fonts.REGULAR, what, 6.2F);
      float hx = mid - total / 2.0F;
      float hy = 346.0F;
      DeckStyle.chip(ctx, hx, hy - 5.8F, kw, 11.6F, 0.0F);
      Ui.textCenter(ctx, Fonts.BOLD, key, hx + kw / 2.0F, hy, 5.6F, -4473925);
      Ui.textMid(ctx, Fonts.REGULAR, what, hx + kw + 4.0F, hy, 6.2F, -8026747);
      String off = t("take_off");
      String keep = t("keep");
      float ow = Ui.width(Fonts.BOLD, off, 7.0F) + 24.0F;
      float sw = Ui.width(Fonts.BOLD, keep, 7.0F) + 24.0F;
      float bx = mid - (ow + sw + 7.0F) / 2.0F;
      float by = 364.0F;
      this.button(ctx, "off", bx, by, ow, 22.0F, off, false, () -> {
         Cosmetics.wearAll(Map.of());
         this.rows = null;
         ClickGuiScreen.toggled(false);
      });
      this.button(ctx, "keep", bx + ow + 7.0F, by, sw, 22.0F, keep, true, this::keep);
   }

   private boolean stage(
      DrawContext ctx, int n, Map<String, String> look, boolean modules, float yaw, float distance, float height, float tilt, float x, float y, float w, float h
   ) {
      if (!Stage.available()) {
         return false;
      }

      while (this.figures.size() <= n) {
         this.figures.add(Stage.showroom());
      }

      Stage st = (Stage)this.figures.get(n);
      if (st.failed()) {
         return false;
      }

      st.dress(look, modules, yaw, distance, height, tilt);
      if (st.update(cosmetics())) {
         StageView.draw(ctx, st, x, y, w, h);
      }

      return true;
   }

   private void button(DrawContext ctx, String id, float x, float y, float w, float h, String label, boolean strong, Runnable action) {
      float hv = this.anim("btn:" + id, this.over(x, y, w, h));
      if (strong) {
         Ui.shadow(ctx, x, y + 2.0F, w, h, h / 2.0F, 10.0F, DeckStyle.accent(0.0F, 0.22F + 0.2F * hv));
         Ui.gradH(ctx, x, y, w, h, h / 2.0F, Theme.accent(0.0F), Theme.accent(0.4F));
         if (hv > 0.01F) {
            Ui.rect(ctx, x, y, w, h, h / 2.0F, DeckStyle.white(0.12F * hv));
         }
      } else {
         Ui.rect(ctx, x, y, w, h, h / 2.0F, Colors.lerp(268435455, 452984831, hv));
         Ui.stroke(ctx, x, y, w, h, h / 2.0F, 1.0F, DeckStyle.white(0.06F + 0.05F * hv));
      }

      Ui.textCenter(ctx, Fonts.BOLD, label, x + w / 2.0F, y + h / 2.0F, 7.0F, strong ? -15856114 : Colors.lerp(-4473925, -723724, hv));
      this.hit(x, y, w, h, b -> action.run());
   }

   private void grid(DrawContext ctx) {
      WardrobeScreen.Choice now = worn(slot);
      Ui.textMid(ctx, Fonts.DISPLAY, t("slot." + slot), 462.0F, 68.0F, 11.5F, -723724);
      String none = t("none." + slot);
      float nw = Ui.width(Fonts.REGULAR, none, 6.4F);
      float nx = 700.0F - nw;
      float nh = this.anim("none", now != null && this.over(nx - 5.0F, 60.0F, nw + 10.0F, 16.0F));
      Ui.textMid(ctx, Fonts.REGULAR, none, nx, 68.0F, 6.4F, now == null ? -10790053 : Colors.lerp(-4473925, -723724, nh));
      this.hit(nx - 5.0F, 60.0F, nw + 10.0F, 16.0F, bx -> this.takeOff(slot));
      List<WardrobeScreen.Choice> all = choices(slot);
      int fresh = (int)all.stream().filter(cx -> !cx.first).count();
      int freshRows = (fresh + 2) / 3;
      float gTop = 81.0F;
      float gBottom = this.footer(ctx, now);
      float view = gBottom - gTop;
      float caption = fresh < all.size() ? 20.0F : 0.0F;
      this.scrollMax = Math.max(0.0F, (freshRows + (all.size() - fresh + 2) / 3) * 78.0F - 6.0F + caption + 4.0F - view);
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, this.scrollMax));
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * Math.min(1.0F, Frame.delta() * 18.0F);
      if (Math.abs(this.scrollTarget - this.scroll) < 0.05F) {
         this.scroll = this.scrollTarget;
      }

      Ui.pushScissor(ctx, 458.0F, gTop, 246.0F, view);
      if (caption > 0.0F) {
         float cy = gTop + 2.0F + freshRows * 78.0F + 7.0F - this.scroll;
         Ui.rect(ctx, 463.0F, cy - 2.6F, 2.0F, 5.2F, 1.0F, DeckStyle.accent(0.0F, 0.9F));
         MenuStyle.caps(ctx, t("own_colours"), 469.0F, cy, 4.8F, 1.1F, -8026747);
      }

      boolean inside = this.over(462.0F, gTop, 238.0F, view);

      for (int i = 0; i < all.size(); i++) {
         WardrobeScreen.Choice c = (WardrobeScreen.Choice)all.get(i);
         int place = c.first ? i - fresh : i;
         float x = 462.0F + place % 3 * 81.333336F;
         float y = gTop + 2.0F + (place / 3 + (c.first ? freshRows : 0)) * 78.0F + (c.first ? caption : 0.0F) - this.scroll;
         if (!(y >= gBottom) && !(y + 72.0F <= gTop)) {
            this.tile(ctx, c, x, y, c.equals(now), inside && this.over(x, y, 75.333336F, 72.0F));
            float a = Math.max(y, gTop);
            float b = Math.min(y + 72.0F, gBottom);
            this.hit(x, a, 75.333336F, b - a, button -> this.pick(slot, c));
         }
      }

      Ui.popScissor(ctx);
      this.bar(ctx, gTop, view);
   }

   private void tile(DrawContext ctx, WardrobeScreen.Choice c, float x, float y, boolean on, boolean over) {
      float k = this.anim("tile:" + c.id, on);
      float hv = this.anim("tileh:" + c.id, over);
      y -= 1.2F * hv;
      if (hv > 0.01F) {
         Ui.shadow(ctx, x, y + 3.0F, 75.333336F, 72.0F, 10.0F, 11.0F, DeckStyle.black(0.32F * hv));
      }

      Ui.gradV(ctx, x, y, 75.333336F, 72.0F, 10.0F, DeckStyle.white(0.085F + 0.045F * hv), DeckStyle.white(0.045F + 0.035F * hv));
      if (k > 0.01F) {
         Ui.rect4(
            ctx,
            x,
            y,
            75.333336F,
            72.0F,
            10.0F,
            DeckStyle.accent(0.0F, 0.3F * k),
            DeckStyle.accent(0.2F, 0.14F * k),
            DeckStyle.accent(0.4F, 0.05F * k),
            DeckStyle.accent(0.2F, 0.14F * k)
         );
      }

      float size = 50.0F + 3.0F * hv;
      picture(ctx, c.id, x + (75.333336F - size) / 2.0F, y + 5.0F - 1.5F * hv, size);
      Ui.textCenter(
         ctx,
         Fonts.BOLD,
         Ui.ellipsize(Fonts.BOLD, c.name, 6.3F, 67.333336F),
         x + 37.666668F,
         y + 72.0F - 9.0F,
         6.3F,
         Colors.lerp(-4473925, -723724, Math.max(k, hv))
      );
      if (k > 0.02F) {
         Ui.stroke4(
            ctx,
            x,
            y,
            75.333336F,
            72.0F,
            10.0F,
            1.4F,
            DeckStyle.accent(0.0F, k),
            DeckStyle.accent(0.2F, k),
            DeckStyle.accent(0.4F, k),
            DeckStyle.accent(0.2F, k)
         );
         Ui.circle(ctx, x + 75.333336F - 9.5F, y + 9.5F, 5.6F * k, Theme.accent(0.1F));
         Ui.icon(ctx, "check", x + 75.333336F - 12.8F, y + 6.2F, 6.6F, Colors.withAlpha(-15856114, k));
      } else {
         Ui.stroke(ctx, x, y, 75.333336F, 72.0F, 10.0F, 1.0F, DeckStyle.white(0.045F + 0.06F * hv));
      }
   }

   private void bar(DrawContext ctx, float y, float view) {
      if (!(this.scrollMax <= 0.0F)) {
         float h = Math.max(18.0F, view * view / (view + this.scrollMax));
         Ui.rect(ctx, 705.0F, y + (view - h) * this.scroll / this.scrollMax, 2.4F, h, 1.2F, DeckStyle.accent(0.0F, 0.55F));
      }
   }

   private float footer(DrawContext ctx, WardrobeScreen.Choice now) {
      Cosmetics c = cosmetics();
      float y = 383.0F;
      if (slot.equals("twarz") && now != null && Wardrobe.adjustable(now.id)) {
         int q = Math.round(Wardrobe.lift(Wardrobe.worn()) * 4.0F);
         float k = (q + 16) / 32.0F;
         this.slideX = 462.0F;
         this.slideW = 238.0F;
         float hv = this.anim("height", this.sliding || this.over(462.0F, y - 16.0F, 238.0F, 28.0F));
         Ui.textMid(ctx, Fonts.BOLD, t("height"), 462.0F, y - 8.0F, 6.8F, -4473925);
         Ui.textRight(ctx, Fonts.BOLD, (q > 0 ? "+" : "") + String.format(Locale.ROOT, "%.2f px", new Object[]{q / 4.0F}), 700.0F, y - 8.0F, 6.4F, -723724);
         Ui.rect(ctx, 462.0F, y + 3.0F, 238.0F, 3.0F, 1.5F, DeckStyle.white(0.1F));
         float zero = 581.0F;
         float kx = 462.0F + 238.0F * k;
         Ui.gradH(ctx, Math.min(zero, kx), y + 3.0F, Math.abs(kx - zero), 3.0F, 1.5F, Theme.accent(0.0F), Theme.accent(0.35F));
         Ui.circleGlow(ctx, kx, y + 4.5F, 3.6F, 5.0F, DeckStyle.accent(0.2F, 0.25F + 0.3F * hv));
         Ui.circle(ctx, kx, y + 4.5F, 3.6F + 0.8F * hv, -1);
         this.hit(458.0F, y - 3.0F, 246.0F, 15.0F, b -> {
            this.sliding = true;
            this.slide();
         });
         return 360.0F;
      }

      if (slot.equals("glowa")) {
         this.toggle(ctx, "helmet", t("helmet"), 462.0F, y, 238.0F, !c.hatMode.is("hat_add"), () -> c.hatMode.cycle(1));
      } else if (slot.equals("bron")) {
         Ui.textMid(ctx, Fonts.REGULAR, t("no_cape"), 462.0F, y, 6.2F, -8026747);
      } else if (slot.equals("slad")) {
         Ui.textMid(ctx, Fonts.REGULAR, t("only_you"), 462.0F, y, 6.2F, -8026747);
      } else {
         this.toggle(ctx, "others", t("others"), 462.0F, y, 238.0F, c.others.on(), c.others::toggle);
      }

      if (now != null && now.first) {
         this.button(ctx, "colours", 462.0F, 346.0F, 238.0F, 21.0F, t("colours"), false, () -> {
            Wings w = Wifi.modules().get(Wings.class);
            ClickGuiScreen.click(true);
            switch (slot) {
               case "glowa":
                  this.showRows(t("colours"), c.hatAnimations, c.hatCustomColors, c.hatColor, c.bandColor);
                  break;
               case "balonik":
                  this.showRows(t("colours"), c.balloonHideFirstPerson, c.balloonCustomColor, c.balloonColor);
                  break;
               default:
                  this.showRows(t("colours"), (Setting<?>[])w.settings().stream().filter(s -> s != w.style).toArray(Setting[]::new));
            }
         });
         return 340.0F;
      } else {
         return 368.0F;
      }
   }

   private void slide() {
      float k = Math.max(0.0F, Math.min(1.0F, (this.mx - this.slideX) / this.slideW));
      Wardrobe.lift(Math.round((k * 2.0F - 1.0F) * 16.0F), false);
   }

   private void showRows(String title, Setting<?>... settings) {
      ClickGuiScreen.click(title != null);
      this.dragRow = null;
      this.scroll = this.scrollTarget = 0.0F;
      this.rows = null;
      if (title != null) {
         this.rowsTitle = title;
         this.rows = new ArrayList();

         for (Setting<?> s : settings) {
            DeckRows.Row r = DeckRows.of(s);
            if (r != null) {
               this.rows.add(r);
            }
         }
      }
   }

   private void settings(DrawContext ctx) {
      float hv = this.anim("rowsback", this.over(459.0F, 58.0F, 20.0F, 20.0F));
      Ui.rect(ctx, 461.0F, 59.5F, 17.0F, 17.0F, 6.0F, Colors.lerp(268435455, 452984831, hv));
      Ui.icon(ctx, "chevron_left", 466.0F, 64.5F, 7.0F, -723724);
      this.hit(459.0F, 58.0F, 20.0F, 20.0F, b -> this.showRows(null));
      Ui.textMid(ctx, Fonts.DISPLAY, this.rowsTitle, 485.0F, 68.0F, 11.5F, -723724);
      float y0 = 84.0F;
      float view = 384.0F - y0;
      float pad = 10.0F;
      float inner = 238.0F - 2.0F * pad;
      float total = 0.0F;

      for (DeckRows.Row r : this.rows) {
         total += r.height(inner) * Easing.smooth(r.reveal.to(r.visible() ? 1.0F : 0.0F));
      }

      this.scrollMax = Math.max(0.0F, total + 12.0F - view);
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, this.scrollMax));
      this.scroll = this.scroll + (this.scrollTarget - this.scroll) * Math.min(1.0F, Frame.delta() * 18.0F);
      float card = Math.min(view, total + 12.0F);
      Ui.rect(ctx, 462.0F, y0, 238.0F, card, 11.0F, DeckStyle.white(0.04F));
      Ui.stroke(ctx, 462.0F, y0, 238.0F, card, 11.0F, 1.0F, DeckStyle.white(0.055F));
      Ui.pushScissor(ctx, 462.0F, y0 + 1.0F, 238.0F, card - 2.0F);
      boolean hover = this.dragRow == null && this.over(462.0F, y0, 238.0F, card);
      float y = y0 + 6.0F - this.scroll;
      this.hit(462.0F, y0, 238.0F, card, this::clickRows);

      for (DeckRows.Row r : this.rows) {
         float k = Easing.smooth(r.reveal.get());
         float h = r.height(inner) * k;
         if (!(k < 0.01F)) {
            r.layout(462.0F + pad, y, inner);
            if (y + h > y0 && y < y0 + card) {
               Ui.pushScissor(ctx, 463.0F, y, 236.0F, h);
               Ui.pushAlpha(k);
               r.render(ctx, this.mx, this.my, hover || r.isDragging());
               Ui.popAlpha();
               Ui.popScissor(ctx);
               String about = hover ? r.tooltip(this.mx, this.my) : null;
               if (about != null) {
                  this.tip = about;
               }
            }

            y += h;
         }
      }

      Ui.popScissor(ctx);
      this.bar(ctx, y0, card);
      if (this.tip != null) {
         float ty = y0 + card + 12.0F;

         for (String line : Ui.wrap(Fonts.REGULAR, this.tip, 6.2F, 238.0F)) {
            if (ty > 396.0F) {
               break;
            }

            Ui.textMid(ctx, Fonts.REGULAR, line, 462.0F, ty, 6.2F, -8026747);
            ty += 9.0F;
         }
      }
   }

   private void clickRows(int button) {
      for (DeckRows.Row r : this.rows) {
         if (r.visible() && !(r.reveal.get() < 0.5F) && r.mouseClicked(this.mx, this.my, button)) {
            if (r.isDragging()) {
               this.dragRow = r;
            }

            return;
         }
      }
   }

   private void outfits(DrawContext ctx) {
      List<Wardrobe.Outfit> all = Wardrobe.outfits();
      boolean room = all.size() < 24;
      float w = 684.0F;
      float y = 62.0F;
      int cells = all.size() + (room ? 1 : 0);
      this.outMax = Math.max(0.0F, cells * 137.0F - 9.0F - w);
      this.outTarget = Math.max(0.0F, Math.min(this.outTarget, this.outMax));
      this.outScroll = this.outScroll + (this.outTarget - this.outScroll) * Math.min(1.0F, Frame.delta() * 16.0F);
      if (Math.abs(this.outTarget - this.outScroll) < 0.05F) {
         this.outScroll = this.outTarget;
      }

      Ui.pushScissor(ctx, 13.0F, y - 3.0F, w + 6.0F, 274.0F);

      for (int i = 0; i < cells; i++) {
         float x = 16.0F + i * 137.0F - this.outScroll;
         if (!(x > 16.0F + w) && !(x + 128.0F < 16.0F)) {
            float hx = Math.max(x, 16.0F);
            float hw = Math.min(x + 128.0F, 16.0F + w) - hx;
            if (i == all.size()) {
               this.empty(ctx, x, y, this.over(hx, y, hw, 268.0F));
            } else {
               this.card(ctx, i, (Wardrobe.Outfit)all.get(i), x, y, this.over(hx, y, hw, 268.0F));
            }

            if (i == all.size()) {
               this.hit(hx, y, hw, 268.0F, b -> this.keep());
            }
         }
      }

      Ui.popScissor(ctx);
      if (this.outMax > 0.0F) {
         float bw = Math.max(40.0F, w * w / (w + this.outMax));
         Ui.rect(ctx, 16.0F + (w - bw) * this.outScroll / this.outMax, y + 268.0F + 6.0F, bw, 2.4F, 1.2F, DeckStyle.accent(0.0F, 0.55F));
      }

      float cy = 380.0F;
      Ui.textMid(ctx, Fonts.BOLD, t("next"), 16.0F, cy - 4.5F, 7.2F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, t("next.what"), 16.0F, cy + 5.5F, 6.0F, -8026747);
      this.keyField(ctx, Cosmetics.NEXT_OUTFIT, 700.0F, cy);
   }

   private void keyField(DrawContext ctx, KeyBinding bind, float right, float cy) {
      boolean on = this.binding == bind;
      String key = on ? t("next.press") : (bind.isUnbound() ? t("next.none") : bind.getBoundKeyLocalizedText().getString());
      float kw = Math.max(54.0F, Ui.width(Fonts.BOLD, key, 7.0F) + 20.0F);
      float kx = right - kw;
      float hv = this.anim("bindkey", this.over(kx, cy - 10.0F, kw, 20.0F));
      Ui.rect(ctx, kx, cy - 10.0F, kw, 20.0F, 7.0F, on ? DeckStyle.accent(0.0F, 0.22F) : Colors.lerp(268435455, 452984831, hv));
      Ui.stroke(ctx, kx, cy - 10.0F, kw, 20.0F, 7.0F, 1.0F, on ? DeckStyle.accent(0.0F, 0.7F) : DeckStyle.white(0.08F));
      Ui.textCenter(ctx, Fonts.BOLD, key, kx + kw / 2.0F, cy, 7.0F, on ? -723724 : -4473925);
      this.hit(kx, cy - 10.0F, kw, 20.0F, b -> {
         this.binding = on ? null : bind;
         ClickGuiScreen.click(true);
      });
   }

   private void card(DrawContext ctx, int i, Wardrobe.Outfit o, float x, float y, boolean over) {
      boolean on = o.worn.equals(Cosmetics.all());
      boolean naming = o == this.renamed;
      float k = this.anim("out" + i, on);
      float hv = this.anim("outh" + i, over);
      Ui.gradV(ctx, x, y, 128.0F, 268.0F, 13.0F, DeckStyle.white(0.085F + 0.04F * hv), DeckStyle.white(0.035F + 0.03F * hv));
      if (k > 0.01F) {
         Ui.rect4(
            ctx,
            x,
            y,
            128.0F,
            268.0F,
            13.0F,
            DeckStyle.accent(0.0F, 0.24F * k),
            DeckStyle.accent(0.2F, 0.12F * k),
            DeckStyle.accent(0.4F, 0.04F * k),
            DeckStyle.accent(0.2F, 0.12F * k)
         );
      }

      Ui.stroke(ctx, x, y, 128.0F, 268.0F, 13.0F, k > 0.5F ? 1.4F : 1.0F, Colors.lerp(DeckStyle.white(0.05F + 0.06F * hv), Theme.accent(0.0F), k));
      boolean wide = Cosmetics.style("skrzydla").modes.contains(o.worn.getOrDefault("skrzydla", ""));
      this.stage(
         ctx,
         1 + i,
         o.worn,
         false,
         -24.0F + 40.0F * hv * (float)Math.sin(Frame.time() * 1.4),
         wide ? 9.8F : 9.0F,
         1.4F,
         7.0F,
         x + 1.0F,
         y + 4.0F,
         126.0F,
         218.0F
      );
      if (naming) {
         Ui.rect(ctx, x + 7.0F, y + 268.0F - 41.0F, 114.0F, 17.0F, 5.0F, DeckStyle.white(0.1F));
         Ui.stroke(ctx, x + 7.0F, y + 268.0F - 41.0F, 114.0F, 17.0F, 5.0F, 1.0F, DeckStyle.accent(0.0F, 0.7F));
      }

      String name = naming ? this.typed : o.name;
      String shown = Ui.ellipsize(Fonts.BOLD, name, 8.0F, 102.0F);
      float tx = x + 11.0F;
      float ty = y + 268.0F - 32.5F;
      float tw = Ui.textMid(ctx, Fonts.BOLD, shown, tx, ty, 8.0F, -723724);
      if (naming && Frame.time() % 1.0 < 0.55) {
         Ui.rect(ctx, tx + (shown.isEmpty() ? 0.0F : tw) + 1.0F, ty - 5.0F, 1.0F, 10.0F, 0.0F, Theme.accent(0.0F));
      }

      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         on ? t("worn") : things(Wardrobe.count(o.worn)),
         tx,
         y + 268.0F - 14.0F,
         6.2F,
         on ? Colors.lerp(-4473925, Theme.accent(0.0F), 0.8F) : -8026747
      );
      this.hit(Math.max(x, 16.0F), y, Math.min(x + 128.0F, 700.0F) - Math.max(x, 16.0F), 268.0F, b -> {
         this.stopTyping(true);
         if (!on) {
            Cosmetics.wearAll(o.worn);
            ClickGuiScreen.toggled(true);
         }
      });
      if (!(hv < 0.02F) || naming) {
         Ui.pushAlpha(Math.max(hv, naming ? 1.0F : 0.0F));
         this.small(ctx, "ren" + i, naming ? "check" : "nametag", x + 128.0F - 45.0F, y + 8.0F, -1, () -> {
            if (naming) {
               this.stopTyping(true);
            } else {
               this.stopTyping(true);
               this.renamed = o;
               this.typed = o.name;
               this.edit.deselect();
            }

            ClickGuiScreen.click(true);
         });
         this.small(ctx, "del" + i, "close", x + 128.0F - 25.0F, y + 8.0F, -38024, () -> {
            this.stopTyping(false);
            Wardrobe.delete(o);

            while (this.figures.size() > 1) {
               ((Stage)this.figures.removeLast()).release();
            }

            ClickGuiScreen.toggled(false);
         });
         Ui.popAlpha();
      }
   }

   private void small(DrawContext ctx, String id, String icon, float x, float y, int color, Runnable action) {
      float hv = this.anim(id, this.over(x, y, 17.0F, 17.0F));
      Ui.rect(ctx, x, y, 17.0F, 17.0F, 6.0F, Colors.lerp(-2146101995, -1071044311, hv));
      Ui.stroke(ctx, x, y, 17.0F, 17.0F, 6.0F, 1.0F, DeckStyle.white(0.08F + 0.08F * hv));
      Ui.icon(ctx, icon, x + 4.75F, y + 4.75F, 7.5F, Colors.lerp(-4473925, color, hv));
      if (this.over(x, y, 17.0F, 17.0F) || hv > 0.5F) {
         this.hit(x, y, 17.0F, 17.0F, b -> action.run());
      }
   }

   private void empty(DrawContext ctx, float x, float y, boolean over) {
      float hv = this.anim("outnew", over);
      float cx = x + 64.0F;
      float cy = y + 134.0F - 14.0F;
      Ui.rect(ctx, x, y, 128.0F, 268.0F, 13.0F, DeckStyle.white(0.02F + 0.04F * hv));
      Ui.stroke(ctx, x, y, 128.0F, 268.0F, 13.0F, 1.0F, Colors.lerp(DeckStyle.white(0.1F), Theme.accent(0.0F), 0.8F * hv));
      Ui.circleGlow(ctx, cx, cy, 14.0F, 18.0F, DeckStyle.accent(0.0F, 0.12F + 0.18F * hv));
      Ui.circle(ctx, cx, cy, 15.0F, Colors.lerp(587202559, Theme.accent(0.0F), 0.9F * hv));
      Ui.icon(ctx, "plus", cx - 6.0F, cy - 6.0F, 12.0F, Colors.lerp(-723724, -15856114, hv));
      Ui.textCenter(ctx, Fonts.BOLD, t("new"), cx, cy + 30.0F, 7.6F, -723724);
      float ty = cy + 43.0F;

      for (String line : Ui.wrap(Fonts.REGULAR, t("new.what"), 6.0F, 104.0F)) {
         Ui.textCenter(ctx, Fonts.REGULAR, line, cx, ty, 6.0F, -8026747);
         ty += 8.5F;
      }
   }

   private static EmotesModule dances() {
      return Wifi.modules().get(EmotesModule.class);
   }

   private void emotePage(DrawContext ctx) {
      EmotesModule m = dances();
      List<EmoteClip.Info> wheel = m.wheel();
      int used = (int)wheel.stream().filter(Objects::nonNull).count();
      Ui.textMid(ctx, Fonts.DISPLAY, t("page.emotes"), 16.0F, 68.0F, 11.5F, -723724);
      String count = t("emotes.wheel") + "  " + used + " / 8";
      Ui.textRight(ctx, Fonts.BOLD, count, 468.0F, 68.0F, 6.6F, -4473925);
      Ui.textMid(
         ctx,
         Fonts.REGULAR,
         t(this.place >= 0 ? "emotes.into" : "emotes.hint"),
         16.0F,
         82.0F,
         6.2F,
         this.place >= 0 ? Colors.lerp(-4473925, Theme.accent(0.0F), 0.7F) : -8026747
      );
      List<EmoteClip.Info> all = EmoteClip.list();
      float top = 92.0F;
      float view = 390.0F - top;
      this.emoMax = Math.max(0.0F, (all.size() + 4) / 5 * 78.0F - 6.0F + 4.0F - view);
      this.emoTarget = Math.max(0.0F, Math.min(this.emoTarget, this.emoMax));
      this.emoScroll = this.emoScroll + (this.emoTarget - this.emoScroll) * Math.min(1.0F, Frame.delta() * 18.0F);
      if (Math.abs(this.emoTarget - this.emoScroll) < 0.05F) {
         this.emoScroll = this.emoTarget;
      }

      boolean inside = this.over(16.0F, top, 452.0F, view);
      Ui.pushScissor(ctx, 12.0F, top, 460.0F, view);

      for (int i = 0; i < all.size(); i++) {
         EmoteClip.Info e = (EmoteClip.Info)all.get(i);
         float x = 16.0F + i % 5 * 91.6F;
         float y = top + 2.0F + i / 5 * 78.0F - this.emoScroll;
         if (!(y >= top + view) && !(y + 72.0F <= top)) {
            boolean over = inside && this.over(x, y, 85.6F, 72.0F);
            if (over) {
               EmotesModule.hover(e.id());
            }

            this.emoteTile(ctx, e, x, y, m.place(e.id()), over);
            float a = Math.max(y, top);
            float b = Math.min(y + 72.0F, top + view);
            this.hit(x, a, 85.6F, b - a, button -> this.choose(m, e.id()));
         }
      }

      Ui.popScissor(ctx);
      if (this.emoMax > 0.0F) {
         float bh = Math.max(18.0F, view * view / (view + this.emoMax));
         Ui.rect(ctx, 473.0F, top + (view - bh) * this.emoScroll / this.emoMax, 2.4F, bh, 1.2F, DeckStyle.accent(0.0F, 0.55F));
      }

      float mid = 593.0F;
      Ui.push(ctx);
      Ui.translate(ctx, mid, 203.0F);
      Ui.scale(ctx, 1.0F, 0.2F);
      Ui.circleGlow(ctx, 0.0F, 0.0F, 40.0F, 62.0F, DeckStyle.accent(0.0F, 0.3F));
      Ui.circleGlow(ctx, 0.0F, 0.0F, 14.0F, 30.0F, Integer.MIN_VALUE);
      Ui.pop(ctx);
      if (this.dancer == null && Stage.available()) {
         this.dancer = Stage.showroom();
      }

      if (this.dancer != null && !this.dancer.failed()) {
         this.dancer.dress(Wardrobe.worn(), false, this.turn, 10.4F, 1.25F, 7.0F);
         if (this.dancer.update(m)) {
            StageView.draw(ctx, this.dancer, 476.0F, 54.0F, 234.0F, 184.0F);
         }
      } else {
         Ui.icon(ctx, "user", mid - 14.0F, 130.0F, 28.0F, -8026747);
         Ui.textCenter(ctx, Fonts.REGULAR, t("no_world"), mid, 172.0F, 6.6F, -8026747);
      }

      this.hit(486.0F, 56.0F, 214.0F, 178.0F, b -> this.turning = true);
      EmoteClip.Info shown = EmoteClip.info(EmotesModule.shown());
      if (shown != null) {
         Ui.textCenter(ctx, Fonts.DISPLAY, shown.name(), mid, 240.0F, 9.0F, -723724);
      }

      float size = 49.75F;
      float y0 = 253.0F;

      for (int i = 0; i < wheel.size(); i++) {
         EmoteClip.Info e = (EmoteClip.Info)wheel.get(i);
         int n = i;
         float x = 486.0F + i % 4 * (size + 5.0F);
         float y = y0 + i / 4 * (size + 5.0F);
         boolean over = this.over(x, y, size, size);
         if (over && e != null) {
            EmotesModule.hover(e.id());
         }

         float k = this.anim("place" + i, this.place == i);
         float hv = this.anim("placeh" + i, over);
         if (e == null) {
            Ui.rect(ctx, x, y, size, size, 9.0F, DeckStyle.white(0.02F + 0.04F * hv));
            Ui.icon(ctx, "plus", x + size / 2.0F - 4.0F, y + size / 2.0F - 4.0F, 8.0F, Colors.lerp(-8026747, -723724, hv));
         } else {
            Ui.gradV(ctx, x, y, size, size, 9.0F, DeckStyle.white(0.085F + 0.045F * hv), DeckStyle.white(0.045F + 0.035F * hv));
            EmoteIcons.draw(ctx, e.id(), x + size / 2.0F, y + size / 2.0F + 1.5F, size - 9.0F + 2.0F * hv, DeckStyle.white(Ui.alpha()));
         }

         Ui.stroke(ctx, x, y, size, size, 9.0F, 1.0F + 0.5F * k, Colors.lerp(DeckStyle.white(0.05F + 0.07F * hv), Theme.accent(0.0F), k));
         Ui.textMid(ctx, Fonts.BOLD, String.valueOf(i + 1), x + 4.5F, y + 7.0F, 5.6F, -8026747);
         this.hit(x, y, size, size, b -> {
            this.place = this.place == n ? -1 : n;
            ClickGuiScreen.click(true);
         });
         if (e != null && hv > 0.02F) {
            Ui.pushAlpha(hv);
            float bx = x + size - 14.5F;
            float by = y + 2.5F;
            float cv = this.anim("placex" + i, this.over(bx, by, 12.0F, 12.0F));
            Ui.circle(ctx, bx + 6.0F, by + 6.0F, 6.0F, Colors.lerp(-1071044311, -38024, cv));
            Ui.icon(ctx, "close", bx + 3.5F, by + 3.5F, 5.0F, -1);
            Ui.popAlpha();
            if (hv > 0.5F) {
               this.hit(bx, by, 12.0F, 12.0F, b -> {
                  m.put(n, null);
                  ClickGuiScreen.toggled(false);
               });
            }
         }
      }

      float cy = 380.0F;
      Ui.textMid(ctx, Fonts.BOLD, t("emotes.key"), 486.0F, cy - 4.5F, 7.2F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, t("emotes.key.what"), 486.0F, cy + 5.5F, 6.0F, -8026747);
      this.keyField(ctx, EmotesModule.KEY, 700.0F, cy);
   }

   private void emoteTile(DrawContext ctx, EmoteClip.Info e, float x, float y, int at, boolean over) {
      float k = this.anim("emo:" + e.id(), at >= 0);
      float hv = this.anim("emoh:" + e.id(), over);
      y -= 1.2F * hv;
      if (hv > 0.01F) {
         Ui.shadow(ctx, x, y + 3.0F, 85.6F, 72.0F, 10.0F, 11.0F, DeckStyle.black(0.32F * hv));
      }

      Ui.gradV(ctx, x, y, 85.6F, 72.0F, 10.0F, DeckStyle.white(0.085F + 0.045F * hv), DeckStyle.white(0.045F + 0.035F * hv));
      if (k > 0.01F) {
         Ui.rect4(
            ctx,
            x,
            y,
            85.6F,
            72.0F,
            10.0F,
            DeckStyle.accent(0.0F, 0.3F * k),
            DeckStyle.accent(0.2F, 0.14F * k),
            DeckStyle.accent(0.4F, 0.05F * k),
            DeckStyle.accent(0.2F, 0.14F * k)
         );
      }

      EmoteIcons.draw(ctx, e.id(), x + 42.8F, y + 30.0F - 1.5F * hv, 50.0F + 3.0F * hv, DeckStyle.white(Ui.alpha()));
      Ui.textCenter(
         ctx, Fonts.BOLD, Ui.ellipsize(Fonts.BOLD, e.name(), 6.3F, 77.6F), x + 42.8F, y + 72.0F - 9.0F, 6.3F, Colors.lerp(-4473925, -723724, Math.max(k, hv))
      );
      if (k > 0.02F) {
         Ui.stroke4(
            ctx, x, y, 85.6F, 72.0F, 10.0F, 1.4F, DeckStyle.accent(0.0F, k), DeckStyle.accent(0.2F, k), DeckStyle.accent(0.4F, k), DeckStyle.accent(0.2F, k)
         );
         Ui.circle(ctx, x + 85.6F - 9.5F, y + 9.5F, 5.8F * k, Theme.accent(0.1F));
         if (at >= 0) {
            Ui.textCenter(ctx, Fonts.BOLD, String.valueOf(at + 1), x + 85.6F - 9.5F, y + 9.5F, 6.4F, Colors.withAlpha(-15856114, k));
         }
      } else {
         Ui.stroke(ctx, x, y, 85.6F, 72.0F, 10.0F, 1.0F, DeckStyle.white(0.045F + 0.06F * hv));
      }
   }

   private void choose(EmotesModule m, String id) {
      int at = m.place(id);
      if (this.place >= 0) {
         if (at != this.place) {
            m.put(this.place, id);
         }

         this.place = -1;
      } else if (at >= 0) {
         m.put(at, null);
      } else {
         if (m.free() < 0) {
            this.say(t("emotes.full"));
            return;
         }

         m.put(m.free(), id);
      }

      ClickGuiScreen.toggled(m.place(id) >= 0);
   }

   private static String things(int n) {
      boolean few = n % 10 >= 2 && n % 10 <= 4 && (n % 100 < 12 || n % 100 > 14);
      return n + " " + t(n == 1 ? "things.one" : (few ? "things.few" : "things.many"));
   }

   private void keep() {
      this.stopTyping(true);
      Map<String, String> now = Cosmetics.all();
      if (now.isEmpty()) {
         this.say(t("keep.nothing"));
      } else {
         for (Wardrobe.Outfit o : Wardrobe.outfits()) {
            if (o.worn.equals(now)) {
               this.say(Lang.get("wifi.wardrobe.keep.same", o.name));
               return;
            }
         }

         if (!Wardrobe.keep(t("outfit") + " " + (Wardrobe.outfits().size() + 1), now)) {
            this.say(t("keep.full"));
         } else {
            ClickGuiScreen.toggled(true);
            this.go(WardrobeScreen.Page.OUTFITS);
            this.renamed = (Wardrobe.Outfit)Wardrobe.outfits().getLast();
            this.typed = this.renamed.name;
            this.edit.handle(65, true, this.typed, v -> {});
            this.outTarget = 1000000.0F;
         }
      }
   }

   private void stopTyping(boolean save) {
      if (this.renamed != null) {
         String name = this.typed.strip();
         if (save && !name.isEmpty() && !name.equals(this.renamed.name)) {
            Wardrobe.rename(this.renamed, name);
         }

         this.renamed = null;
      }
   }

   private void say(String text) {
      this.note = text;
      this.noteUntil = Frame.time() + 2.6;
      ClickGuiScreen.click(false);
   }

   private void note(DrawContext ctx) {
      float k = this.anim("note", Frame.time() < this.noteUntil);
      if (!(k < 0.01F) && !this.note.isEmpty()) {
         float w = Ui.width(Fonts.BOLD, this.note, 7.0F) + 24.0F;
         float x = (716.0F - w) / 2.0F;
         float y = 334.0F + 6.0F * (1.0F - k);
         Ui.pushAlpha(k);
         DeckStyle.glass(ctx, x, y, w, 22.0F, 11.0F, 0.96F, 1.0F);
         Ui.textCenter(ctx, Fonts.BOLD, this.note, 358.0F, y + 11.0F, 7.0F, -723724);
         Ui.popAlpha();
      }
   }

   private void point(double x, double y) {
      this.mx = (float)(x - this.left) / this.scale;
      this.my = (float)(y - this.top) / this.scale;
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      this.point(x, y);
      if (this.binding != null && button > 1) {
         this.bind(Type.field_1672.createFromCode(button));
         return true;
      }

      if (button != 0) {
         return false;
      }

      for (int i = this.hits.size() - 1; i >= 0; i--) {
         WardrobeScreen.Hit h = (WardrobeScreen.Hit)this.hits.get(i);
         if (this.over(h.x, h.y, h.w, h.h)) {
            h.action.accept(button);
            return true;
         }
      }

      this.stopTyping(true);
      return true;
   }

   @Override
   protected boolean onMouseDrag(double x, double y, int button, double dx, double dy) {
      this.point(x, y);
      if (this.dragRow != null) {
         this.dragRow.mouseDragged(this.mx, this.my, false);
      } else if (this.sliding) {
         this.slide();
      } else {
         if (!this.turning) {
            return false;
         }

         this.turn = (this.turn - (float)dx / this.scale * 0.9F) % 360.0F;
      }

      return true;
   }

   @Override
   protected boolean onMouseUp(double x, double y, int button) {
      if (this.dragRow != null) {
         this.dragRow.mouseReleased();
      }

      if (this.sliding) {
         Wardrobe.lift(Math.round(Wardrobe.lift(Wardrobe.worn()) * 4.0F), true);
      }

      this.dragRow = null;
      this.sliding = this.turning = false;
      return true;
   }

   public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
      if (!Double.isFinite(vertical)) {
         return true;
      }

      this.point(x, y);
      if (this.page == WardrobeScreen.Page.EMOTES) {
         this.emoTarget = Math.max(0.0F, Math.min(this.emoMax, this.emoTarget - (float)vertical * 34.0F));
      } else if (this.page == WardrobeScreen.Page.OUTFITS) {
         this.outTarget = Math.max(0.0F, Math.min(this.outMax, this.outTarget - (float)(vertical + horizontal) * 60.0F));
      } else if (this.mx < 190.0F && this.my > 50.0F) {
         int at = List.of(Wardrobe.SLOTS).indexOf(slot);
         slot = Wardrobe.SLOTS[Math.floorMod(at + (vertical < 0.0 ? 1 : -1), Wardrobe.SLOTS.length)];
         this.rows = null;
         this.scroll = this.scrollTarget = 0.0F;
      } else {
         this.scrollTarget = Math.max(0.0F, Math.min(this.scrollMax, this.scrollTarget - (float)vertical * 34.0F));
      }

      return true;
   }

   private void bind(Key key) {
      this.binding.setBoundKey(key);
      KeyBinding.updateKeysByCode();
      MinecraftClient.getInstance().options.write();
      this.binding = null;
      ClickGuiScreen.click(true);
   }

   @Override
   protected boolean onKey(int key, int scancode, int mods) {
      if (this.binding != null) {
         if (key == 256) {
            this.binding = null;
         } else if (key != 259 && key != 261) {
            this.bind(key == -1 ? Type.field_1671.createFromCode(scancode) : Type.field_1668.createFromCode(key));
         } else {
            this.bind(InputUtil.UNKNOWN_KEY);
         }

         return true;
      } else if (this.renamed == null) {
         if (key != 256) {
            return false;
         }

         this.back();
         return true;
      } else {
         if (key == 257 || key == 335) {
            this.stopTyping(true);
         } else if (key == 256) {
            this.stopTyping(false);
         } else {
            this.edit.handle(key, ctrl(mods), this.typed, v -> this.typed = v);
         }

         return true;
      }
   }

   @Override
   protected boolean onChar(String text) {
      if (this.renamed != null && this.binding == null) {
         this.edit.insert(this.typed, text, v -> this.typed = v);
         return true;
      } else {
         return false;
      }
   }

   private void back() {
      if (this.rows != null) {
         this.showRows(null);
      } else if (this.page != WardrobeScreen.Page.WARDROBE) {
         this.go(WardrobeScreen.Page.WARDROBE);
      } else {
         this.close();
      }
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   public void removed() {
      this.stopTyping(true);
      Cosmetics.walking = false;

      for (Stage s : this.figures) {
         s.release();
      }

      this.figures.clear();
      if (this.dancer != null) {
         this.dancer.release();
      }

      this.dancer = null;
      Wifi.saveNow();
      super.removed();
   }

   @Environment(EnvType.CLIENT)
   private record Choice(String id, String name, boolean first) {
   }

   @Environment(EnvType.CLIENT)
   private record Hit(float x, float y, float w, float h, IntConsumer action) {
   }

   @Environment(EnvType.CLIENT)
   private enum Page {
      WARDROBE,
      OUTFITS,
      EMOTES;
   }
}
