package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.core.Input;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.config.ConfigProfiles;
import com.poppo.wifiVisuals.client.core.config.StartConfig;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class StartPickScreen extends CompatScreen {
   private static final float W = 702.0F;
   private static final float H = 391.0F;
   private static final float PAD = 24.0F;
   private static final float GAP = 12.0F;
   private static final float CARD_Y = 74.0F;
   private static final float CARD_H = 198.0F;
   private static final float PICTURE_H = 122.0F;
   private static final float FOOT_Y = 343.0F;
   private final List<StartPickScreen.Choice> choices = new ArrayList();
   private final List<Anim> lift = new ArrayList();
   private final boolean reopened;
   private int picked;
   private int lastPreset;
   private int lastClicked = -1;
   private double lastClickAt;
   private float scale = 1.0F;
   private float left;
   private float top;
   private final Anim go = new Anim(0.0F, 16.0F);
   private final Anim skip = new Anim(0.0F, 16.0F);
   private final List<StartPickScreen.Hit> hits = new ArrayList();
   private static final int BLUE = -1447447;

   public StartPickScreen() {
      this(false);
   }

   StartPickScreen(boolean reopened) {
      super(Lang.text("wifi.start.title"));
      this.reopened = reopened;
      ConfigProfiles profiles = Wifi.profiles();
      if (profiles != null) {
         for (StartConfig start : profiles.starts()) {
            this.choices.add(new StartPickScreen.Choice(start, start.id, scene(start.id), profiles.enabled(start)));
         }
      }

      this.choices.add(new StartPickScreen.Choice(null, "zero", 3, 0));

      for (int i = 0; i < this.choices.size(); i++) {
         this.lift.add(new Anim(0.0F, 14.0F));
      }
   }

   public static boolean available() {
      return false;
   }

   static int scene(String id) {
      return switch (id) {
         case "pan_poppo" -> 0;
         case "snupxb" -> 1;
         case "wifi" -> 2;
         default -> 3;
      };
   }

   private static String tr(String id, Object... args) {
      return Lang.get("wifi.start." + id, args);
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.scale = Math.min(1.6F, Math.min(this.width / 718.0F, this.height / 407.0F));
      this.left = (this.width - 702.0F * this.scale) / 2.0F;
      this.top = (this.height - 391.0F * this.scale) / 2.0F;
      float mx = (mouseX - this.left) / this.scale;
      float my = (mouseY - this.top) / this.scale;
      this.hits.clear();
      Ui.push(ctx);
      Ui.translate(ctx, this.left, this.top);
      Ui.scale(ctx, this.scale, this.scale);
      Ui.shadow(ctx, 0.0F, 7.0F, 702.0F, 391.0F, 16.0F, 28.0F, -1342177280);
      Ui.gradV(ctx, 0.0F, 0.0F, 702.0F, 391.0F, 16.0F, -15066598, -15790321);
      Ui.stroke(ctx, 0.0F, 0.0F, 702.0F, 391.0F, 16.0F, 0.85F, DeckStyle.white(0.13F));
      MenuStyle.logo(ctx, 22.0F, 17.0F, 39.0F);
      Ui.textMid(ctx, Fonts.DISPLAY, tr("title"), 70.0F, 28.0F, 16.0F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, tr("subtitle"), 70.0F, 45.0F, 7.6F, -4473925);
      float langX = 606.0F;
      LanguageSwitch.draw(ctx, langX, 24.0F, 72.0F, 24.0F, mx, my);
      this.hits.add(new StartPickScreen.Hit(langX, 24.0F, 36.0F, 24.0F, () -> Lang.choose(true), null));
      this.hits.add(new StartPickScreen.Hit(langX + 36.0F, 24.0F, 36.0F, 24.0F, () -> Lang.choose(false), null));
      int presets = this.choices.size() - 1;
      float cw = (654.0F - (presets - 1) * 12.0F) / Math.max(1, presets);

      for (int i = 0; i < presets; i++) {
         this.drawCard(ctx, i, 24.0F + i * (cw + 12.0F), cw, mx, my);
      }

      this.drawBlank(ctx, presets, mx, my);
      this.drawFooter(ctx, mx, my);
      Ui.pop(ctx);
   }

   private float cardState(int i, float x, float y, float w, float h, float mx, float my) {
      this.hits.add(new StartPickScreen.Hit(x, y, w, h, () -> this.pick(i), () -> this.confirm(i)));
      boolean over = Ui.hover(mx, my, x, y, w, h);
      return ((Anim)this.lift.get(i)).to(i == this.picked ? 1.0F : (over ? 0.53F : 0.0F));
   }

   private void drawCard(DrawContext ctx, int i, float x, float w, float mx, float my) {
      StartPickScreen.Choice choice = (StartPickScreen.Choice)this.choices.get(i);
      float focus = this.cardState(i, x, 74.0F, w, 198.0F, mx, my);
      float y = 74.0F;
      Ui.shadow(ctx, x, y + 3.0F, w, 198.0F, 11.0F, 10.0F, DeckStyle.black(0.28F));
      Ui.rect(ctx, x, y, w, 198.0F, 11.0F, Colors.lerp(-14803426, -14211289, focus));
      Ui.profileLandscape(ctx, x + 4.0F, y + 4.0F, w - 8.0F, 122.0F, choice.scene(), Util.getMeasuringTimeMs());
      Ui.stroke(ctx, x, y, w, 198.0F, 11.0F, i == this.picked ? 1.4F : 0.8F, Colors.lerp(DeckStyle.white(0.11F), -1447447, focus));
      if (i == this.picked) {
         Ui.circle(ctx, x + w - 19.0F, y + 19.0F, 9.5F, DeckStyle.black(0.44F));
         Ui.circle(ctx, x + w - 19.0F, y + 19.0F, 8.0F, -328966);
         Ui.icon(ctx, "check", x + w - 24.0F, y + 14.0F, 10.0F, -2434342);
      }

      float tx = x + 13.0F;
      float tw = w - 26.0F;
      Ui.textMid(ctx, Fonts.DISPLAY, tr(choice.key()), tx, y + 145.0F, 12.5F, -723724);
      Ui.textRight(ctx, Fonts.REGULAR, modules(choice.modules()), tx + tw, y + 145.0F, 7.1F, -4473925);
      List<String> lines = Ui.wrap(Fonts.REGULAR, tr(choice.key() + ".desc"), 8.0F, tw);

      for (int k = 0; k < Math.min(3, lines.size()); k++) {
         Ui.textMid(ctx, Fonts.REGULAR, (String)lines.get(k), tx, y + 164.0F + k * 11, 8.0F, -3618616);
      }
   }

   private void drawBlank(DrawContext ctx, int i, float mx, float my) {
      float y = 284.0F;
      float w = 654.0F;
      float h = 42.0F;
      float focus = this.cardState(i, 24.0F, y, w, h, mx, my);
      Ui.rect(ctx, 24.0F, y, w, h, 9.0F, Colors.lerp(-15066598, -14211289, focus));
      Ui.stroke(ctx, 24.0F, y, w, h, 9.0F, i == this.picked ? 1.4F : 0.8F, Colors.lerp(DeckStyle.white(0.11F), -1447447, focus));
      Ui.icon(ctx, "plus", 38.0F, y + 15.0F, 12.0F, i == this.picked ? -1447447 : -4473925);
      Ui.textMid(ctx, Fonts.BOLD, tr("zero"), 60.0F, y + 15.0F, 9.0F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, tr("zero.desc"), 60.0F, y + 28.0F, 7.3F, -4473925);
      if (i == this.picked) {
         Ui.icon(ctx, "check", 24.0F + w - 26.0F, y + 15.0F, 12.0F, -1447447);
      }
   }

   private void drawFooter(DrawContext ctx, float mx, float my) {
      float cy = 356.0F;
      float x = this.shortcut(ctx, 24.0F, cy, "1–" + this.choices.size(), tr("pick"));
      this.shortcut(ctx, x + 17.0F, cy, "Enter", tr("confirm"));
      String goLabel = tr("go");
      float gw = Math.max(90.0F, Ui.width(Fonts.BOLD, goLabel, 8.3F) + 35.0F);
      float gx = 678.0F - gw;
      float g = this.go.to(Ui.hover(mx, my, gx, 343.0F, gw, 26.0F) ? 1.0F : 0.0F);
      Ui.gradV(ctx, gx, 343.0F, gw, 26.0F, 7.0F, -1776412, -2039584);
      Ui.stroke(ctx, gx, 343.0F, gw, 26.0F, 7.0F, 0.8F, DeckStyle.white(0.23F));
      Ui.rect(ctx, gx, 343.0F, gw, 26.0F, 7.0F, DeckStyle.white(0.12F * g));
      Ui.textCenter(ctx, Fonts.BOLD, goLabel, gx + gw / 2.0F, cy, 8.3F, -1);
      this.hits.add(new StartPickScreen.Hit(gx, 343.0F, gw, 26.0F, () -> this.confirm(this.picked), null));
      String skipLabel = tr(this.reopened ? "back" : "skip");
      float sw = Ui.width(Fonts.BOLD, skipLabel, 8.0F) + 25.0F;
      float sx = gx - 8.0F - sw;
      float s = this.skip.to(Ui.hover(mx, my, sx, 343.0F, sw, 26.0F) ? 1.0F : 0.0F);
      Ui.rect(ctx, sx, 343.0F, sw, 26.0F, 7.0F, DeckStyle.white(0.08F * s));
      Ui.textCenter(ctx, Fonts.BOLD, skipLabel, sx + sw / 2.0F, cy, 8.0F, Colors.lerp(-4473925, -723724, s));
      this.hits.add(new StartPickScreen.Hit(sx, 343.0F, sw, 26.0F, this::skipToMenu, null));
   }

   private float shortcut(DrawContext ctx, float x, float cy, String key, String label) {
      float w = Ui.width(Fonts.BOLD, key, 6.5F) + 11.0F;
      Ui.stroke(ctx, x, cy - 7.0F, w, 14.0F, 3.5F, 0.7F, DeckStyle.white(0.22F));
      Ui.textCenter(ctx, Fonts.BOLD, key, x + w / 2.0F, cy, 6.5F, -4473925);
      return x + w + 6.0F + Ui.textMid(ctx, Fonts.REGULAR, label, x + w + 6.0F, cy, 7.0F, -4473925);
   }

   private static String modules(int count) {
      int tens = count % 100;
      int ones = count % 10;
      String form = count == 1 ? "one" : (ones < 2 || ones > 4 || tens >= 12 && tens <= 14 ? "many" : "few");
      return Lang.get("wifi.ui.profiles.modules." + form, count);
   }

   private void pick(int i) {
      this.picked = i;
      if (((StartPickScreen.Choice)this.choices.get(i)).start() != null) {
         this.lastPreset = i;
      }
   }

   private void confirm(int i) {
      StartPickScreen.Choice choice = (StartPickScreen.Choice)this.choices.get(i);
      ConfigProfiles profiles = Wifi.profiles();
      if (profiles != null) {
         if (choice.start() == null) {
            profiles.applyBlank(this.reopened);
         } else {
            profiles.apply(choice.start(), this.reopened);
         }
      }

      this.finish(true);
   }

   private void skipToMenu() {
      this.finish(true);
   }

   private void finish(boolean menu) {
      Wifi.startPickDone();
      Wifi.saveNow();
      if (this.client != null) {
         if (menu) {
            this.client.setScreen(Input.menuScreen());
            ClickGuiScreen.whoosh();
         } else {
            this.client.setScreen(null);
         }
      }
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      if (button != 0) {
         return true;
      }

      float mx = (float)(x - this.left) / this.scale;
      float my = (float)(y - this.top) / this.scale;

      for (int k = this.hits.size() - 1; k >= 0; k--) {
         StartPickScreen.Hit hit = (StartPickScreen.Hit)this.hits.get(k);
         if (Ui.hover(mx, my, hit.x(), hit.y(), hit.w(), hit.h())) {
            ClickGuiScreen.click(true);
            if (hit.twice() != null && this.lastClicked == k && Frame.time() - this.lastClickAt < 0.35) {
               this.lastClicked = -1;
               hit.twice().run();
               return true;
            }

            this.lastClicked = k;
            this.lastClickAt = Frame.time();
            hit.click().run();
            return true;
         }
      }

      return true;
   }

   @Override
   protected boolean onKey(int key, int code, int mods) {
      switch (key) {
         case 32:
         case 257:
         case 335:
            this.confirm(this.picked);
            break;
         case 65:
         case 263:
            this.pick(Math.max(0, this.picked - 1));
            break;
         case 68:
         case 258:
         case 262:
            this.pick((this.picked + 1) % this.choices.size());
            break;
         case 256:
            this.finish(this.reopened);
            break;
         case 264:
            this.pick(this.choices.size() - 1);
            break;
         case 265:
            this.pick(this.lastPreset);
            break;
         default:
            if (key < 49 || key >= 49 + this.choices.size()) {
               return false;
            }

            this.pick(key - 49);
      }

      return true;
   }

   public void close() {
      this.finish(this.reopened);
   }

   @Environment(EnvType.CLIENT)
   private record Choice(StartConfig start, String key, int scene, int modules) {
   }

   @Environment(EnvType.CLIENT)
   private record Hit(float x, float y, float w, float h, Runnable click, Runnable twice) {
   }
}
