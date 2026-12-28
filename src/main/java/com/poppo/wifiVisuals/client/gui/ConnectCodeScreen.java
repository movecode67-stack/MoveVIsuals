package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public final class ConnectCodeScreen extends CompatScreen {
   private static final float W = 330.0F;
   private static final float H = 226.0F;
   private static final float PAD = 14.0F;
   private static final float CELL_W = 27.0F;
   private static final float CELL_H = 36.0F;
   private static final float CELL_GAP = 5.0F;
   private static final float DASH = 16.0F;
   private static final float BTN_H = 24.0F;
   private static final float BTN_GAP = 8.0F;
   private static final float BTN_Y = 162.0F;
   private static final int GOOD = -10755174;
   private static final int BAD = -28806;
   private final Screen parent;
   private final Capes capes;
   private final Module owner;
   private final List<ConnectCodeScreen.Button> buttons = new ArrayList();
   private final Map<String, Anim> hover = new HashMap();
   private final Anim reveal = new Anim(0.0F, 7.0F);
   private final Anim linkedAnim = new Anim(0.0F, 6.0F);
   private float scale = 1.0F;
   private float left;
   private float top;
   private long copiedAt = -1L;
   private String lastCode;

   private ConnectCodeScreen(Screen parent, Capes capes, Module owner) {
      super(Lang.text("wifi.capes.code.title"));
      this.parent = parent;
      this.capes = capes;
      this.owner = owner;
      capes.owner(owner);
      CapeSync.ensureCode();
   }

   public static void open(Capes capes, Module owner) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (!(client.currentScreen instanceof ConnectCodeScreen)) {
         client.setScreen(new ConnectCodeScreen(client.currentScreen, capes, owner));
      }
   }

   private static String tr(String id) {
      return Lang.get("wifi.capes.code." + id);
   }

   public boolean shouldPause() {
      return false;
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      this.scale = Math.min(1.9F, Math.min(this.width / 344.0F, this.height / 240.0F));
      this.left = (this.width - 330.0F * this.scale) / 2.0F;
      this.top = (this.height - 226.0F * this.scale) / 2.0F;
      float mx = (mouseX - this.left) / this.scale;
      float my = (mouseY - this.top) / this.scale;
      long now = Util.getMeasuringTimeMs();
      CapeSync.Connection c = CapeSync.connection();
      this.buttons.clear();
      Ui.push(ctx);
      Ui.translate(ctx, this.left, this.top);
      Ui.scale(ctx, this.scale, this.scale);
      int accent = Theme.accent(0.0F);
      float linkedT = this.linkedAnim.to(c.linked() ? 1.0F : 0.0F);
      int tint = Colors.lerp(accent, -10755174, linkedT);
      Ui.shadow(ctx, 0.0F, 4.0F, 330.0F, 226.0F, 14.0F, 24.0F, -1342177280);
      Ui.gradV(ctx, 0.0F, 0.0F, 330.0F, 226.0F, 14.0F, -14737633, -15790321);
      Ui.pushScissor(ctx, 0.0F, 0.0F, 330.0F, 226.0F);
      Ui.circleGlow(ctx, 165.0F, -20.0F, 70.0F, 150.0F, Colors.withAlpha(tint, 0.16F));
      Ui.popScissor(ctx);
      Ui.stroke(ctx, 0.0F, 0.0F, 330.0F, 226.0F, 14.0F, 1.0F, 385875967);
      boolean backHover = Ui.hover(mx, my, 14.0F, 16.0F, 26.0F, 26.0F);
      Ui.rect(ctx, 14.0F, 16.0F, 26.0F, 26.0F, 8.0F, backHover ? 452984831 : 268435455);
      Ui.icon(ctx, "chevron_left", 23.0F, 25.0F, 8.0F, -723724);
      Ui.textMid(ctx, Fonts.DISPLAY, tr("title"), 50.0F, 24.0F, 13.0F, -723724);
      Ui.textMid(ctx, Fonts.REGULAR, tr("subtitle"), 50.0F, 36.5F, 6.4F, -8026747);
      Ui.rect(ctx, 14.0F, 50.0F, 302.0F, 1.0F, 0.0F, 385875967);
      if (c.linked()) {
         this.drawLinked(ctx, c, now, mx, my);
      } else if (c.code() != null) {
         this.drawCode(ctx, c, now, mx, my);
      } else if (c.busy()) {
         this.drawLoading(ctx);
      } else {
         this.drawError(ctx, c, mx, my);
      }

      String note = tr(c.linked() ? "linked_note" : "private");
      Ui.icon(ctx, "shield", 14.0F, 205.0F, 7.0F, -8026747);
      Ui.textMid(ctx, Fonts.REGULAR, Ui.ellipsize(Fonts.REGULAR, note, 5.9F, 291.0F), 25.0F, 208.5F, 5.9F, -8026747);
      Ui.pop(ctx);
   }

   private void drawCode(DrawContext ctx, CapeSync.Connection c, long now, float mx, float my) {
      if (!c.code().equals(this.lastCode)) {
         this.lastCode = c.code();
         this.reveal.snap(0.0F);
      }

      boolean expired = c.expired(now);
      float shown = this.reveal.to(1.0F);
      String chars = c.code().replace("-", "");
      float total = 262.0F;
      float x = (330.0F - total) / 2.0F;
      float y = 66.0F;
      int accent = Theme.accent(0.0F);

      for (int i = 0; i < 8; i++) {
         float t = Math.clamp(shown * 8.0F - i * 0.6F, 0.0F, 1.0F);
         float cy = y + (1.0F - t) * 6.0F;
         Ui.rect(ctx, x, cy, 27.0F, 36.0F, 8.0F, expired ? 268435455 : Colors.withAlpha(accent, 0.09F));
         Ui.stroke(ctx, x, cy, 27.0F, 36.0F, 8.0F, 1.0F, expired ? 385875967 : Colors.withAlpha(accent, 0.45F));
         Ui.textCenter(
            ctx, Fonts.DISPLAY, String.valueOf(chars.charAt(i)), x + 13.5F, cy + 18.0F + 0.5F, 16.0F, Colors.withAlpha(expired ? -8026747 : -723724, t)
         );
         x += 27.0F;
         if (i == 3) {
            Ui.rect(ctx, x + 4.5F, y + 18.0F - 1.0F, 7.0F, 2.0F, 1.0F, -8026747);
            x += 16.0F;
         } else {
            x += 5.0F;
         }
      }

      if (expired) {
         Ui.textCenter(ctx, Fonts.BOLD, tr("expired"), 165.0F, 118.0F, 7.4F, -28806);
         Ui.textCenter(ctx, Fonts.REGULAR, tr("expired_hint"), 165.0F, 131.0F, 6.4F, -8026747);
         this.row(ctx, mx, my, new String[]{"new"}, "new");
      } else {
         Ui.textCenter(ctx, Fonts.BOLD, tr("type_on"), 165.0F, 118.0F, 7.2F, -723724);
         long rest = Math.max(0L, c.codeUntil() - now) / 1000L;
         String clock = String.format("%d:%02d", new Object[]{rest / 60L, rest % 60L});
         String waiting = Lang.get("wifi.capes.code.valid", clock);
         float ww = Ui.width(Fonts.REGULAR, waiting, 6.4F) + 16.0F;
         float spin = (float)(Frame.time() * 1.4 % 1.0);
         Ui.arc(ctx, 165.0F - ww / 2.0F + 4.0F, 131.0F, 3.4F, 1.1F, spin, 0.3F, Colors.withAlpha(accent, 0.9F));
         Ui.textMid(ctx, Fonts.REGULAR, waiting, 165.0F - ww / 2.0F + 12.0F, 131.0F, 6.4F, -8026747);
         boolean copied = this.copiedAt >= 0L && now - this.copiedAt < 2000L;
         this.row(ctx, mx, my, new String[]{copied ? "copied" : "copy", "close"}, copied ? "close" : "copy");
      }
   }

   private void drawLinked(DrawContext ctx, CapeSync.Connection c, long now, float mx, float my) {
      float cx = 165.0F;
      float cy = 84.0F;
      Ui.circleGlow(ctx, cx, cy, 16.0F, 22.0F, Colors.withAlpha(-10755174, 0.22F));
      Ui.circle(ctx, cx, cy, 16.0F, Colors.withAlpha(-10755174, 0.16F));
      Ui.circle(ctx, cx, cy, 11.0F, -10755174);
      Ui.icon(ctx, "check", cx - 5.5F, cy - 5.5F, 11.0F, -15856114);
      Ui.textCenter(ctx, Fonts.BOLD, tr("linked_title"), cx, 113.0F, 9.0F, -723724);
      String nick = c.nick().isEmpty() ? "" : Lang.get("wifi.capes.code.linked_as", c.nick()) + " · ";
      long minutes = Math.max(1L, (c.linkUntil() - now + 59999L) / 60000L);
      Ui.textCenter(ctx, Fonts.REGULAR, nick + Lang.get("wifi.capes.code.linked_time", minutes), cx, 126.0F, 6.4F, -4473925);
      Ui.textCenter(ctx, Fonts.REGULAR, tr("linked_hint"), cx, 137.0F, 6.2F, -8026747);
      this.row(ctx, mx, my, new String[]{"close"}, "close");
   }

   private void drawLoading(DrawContext ctx) {
      float spin = (float)(Frame.time() * 2.2 % 1.0);
      Ui.arc(ctx, 165.0F, 92.0F, 13.0F, 2.2F, spin, 0.3F, Colors.withAlpha(Theme.accent(0.0F), 0.95F));
      Ui.textCenter(ctx, Fonts.REGULAR, tr("loading"), 165.0F, 122.0F, 7.0F, -4473925);
   }

   private void drawError(DrawContext ctx, CapeSync.Connection c, float mx, float my) {
      float cx = 165.0F;
      float cy = 84.0F;
      Ui.circle(ctx, cx, cy, 14.0F, Colors.withAlpha(-28806, 0.16F));
      Ui.icon(ctx, "close", cx - 5.0F, cy - 5.0F, 10.0F, -28806);
      String message = c.error().isEmpty() ? Lang.get("wifi.website.unavailable") : Lang.get(c.error());
      List<String> lines = Ui.wrap(Fonts.REGULAR, message, 6.6F, 282.0F);
      float y = 112.0F;

      for (String line : lines.subList(0, Math.min(3, lines.size()))) {
         Ui.textCenter(ctx, Fonts.REGULAR, line, cx, y, 6.6F, -4473925);
         y += 10.0F;
      }

      this.row(ctx, mx, my, new String[]{"retry"}, "retry");
   }

   private void row(DrawContext ctx, float mx, float my, String[] ids, String primary) {
      float full = 302.0F;
      float w = ids.length == 1 ? 140.0F : (full - 8.0F * (ids.length - 1)) / ids.length;
      float x = (330.0F - (w * ids.length + 8.0F * (ids.length - 1))) / 2.0F;

      for (String id : ids) {
         boolean main = id.equals(primary);
         boolean hovered = Ui.hover(mx, my, x, 162.0F, w, 24.0F);
         float h = ((Anim)this.hover.computeIfAbsent(id, k -> new Anim(0.0F, 16.0F))).to(hovered ? 1.0F : 0.0F);
         if (main) {
            Ui.shadow(ctx, x, 164.0F, w, 24.0F, 8.0F, 10.0F, Colors.withAlpha(Theme.accent(0.0F), 0.25F + 0.2F * h));
            Ui.gradV(ctx, x, 162.0F, w, 24.0F, 8.0F, DeckStyle.accent(0.0F, 0.92F + 0.08F * h), DeckStyle.accent(0.5F, 0.82F + 0.13F * h));
         } else {
            Ui.rect(ctx, x, 162.0F, w, 24.0F, 8.0F, Colors.lerp(268435455, 452984831, h));
            Ui.stroke(ctx, x, 162.0F, w, 24.0F, 8.0F, 1.0F, Colors.lerp(385875967, 822083583, h));
         }
         String icon = switch (id) {
            case "copy" -> "layers";
            case "copied" -> "check";
            case "close" -> "check";
            case "new", "retry" -> "refresh";
            default -> "close";
         };
         String label = tr(id);
         float lw = Ui.width(Fonts.BOLD, label, 7.0F) + 12.0F;
         int color = main ? -15856114 : (id.equals("copied") ? -10755174 : -723724);
         Ui.icon(ctx, icon, x + (w - lw) / 2.0F, 170.5F, 7.5F, color);
         Ui.textMid(ctx, Fonts.BOLD, label, x + (w - lw) / 2.0F + 12.0F, 174.0F, 7.0F, color);
         this.buttons.add(new ConnectCodeScreen.Button(id, x, 162.0F, w, 24.0F));
         x += w + 8.0F;
      }
   }

   private void press(String id) {
      switch (id) {
         case "copy":
         case "copied":
            this.copy();
            break;
         case "new":
         case "retry":
            CapeSync.requestCode();
            break;
         case "close":
            this.close();
      }
   }

   private void copy() {
      CapeSync.Connection c = CapeSync.connection();
      if (c.code() != null && !c.linked() && !c.expired(Util.getMeasuringTimeMs())) {
         MinecraftClient.getInstance().keyboard.setClipboard(c.code());
         this.copiedAt = Util.getMeasuringTimeMs();
      }
   }

   @Override
   protected boolean onMouseDown(double x, double y, int button) {
      if (button != 0) {
         return false;
      }

      float mx = (float)(x - this.left) / this.scale;
      float my = (float)(y - this.top) / this.scale;
      if (Ui.hover(mx, my, 14.0F, 16.0F, 26.0F, 26.0F)) {
         this.close();
         return true;
      }

      for (ConnectCodeScreen.Button b : this.buttons) {
         if (Ui.hover(mx, my, b.x(), b.y(), b.w(), b.h())) {
            this.press(b.id());
            return true;
         }
      }

      return true;
   }

   @Override
   protected boolean onKey(int key, int code, int mods) {
      if (key == 256) {
         this.close();
         return true;
      } else if (ctrl(mods) && key == 67) {
         this.copy();
         return true;
      } else {
         return false;
      }
   }

   public void close() {
      if (this.client != null) {
         this.client.setScreen(this.parent);
      }
   }

   @Environment(EnvType.CLIENT)
   private record Button(String id, float x, float y, float w, float h) {
   }
}
