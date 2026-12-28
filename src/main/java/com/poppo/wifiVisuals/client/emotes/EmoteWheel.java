package com.poppo.wifiVisuals.client.emotes;

import com.poppo.wifiVisuals.client.compat.CompatScreen;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.WardrobeScreen;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.canvas.GuiCanvas;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.InputUtil.Key;
import net.minecraft.client.util.InputUtil.Type;

@Environment(EnvType.CLIENT)
public final class EmoteWheel extends CompatScreen {
   private static final int MIDDLE = -2;
   private static final int NOTHING = -1;
   private final List<EmoteClip.Info> list = Wifi.modules().<EmotesModule>get(EmotesModule.class).wheel();
   private final float[] grow = new float[this.list.size()];
   private final long opened = System.currentTimeMillis();
   private boolean released;
   private long last = System.nanoTime();

   public EmoteWheel() {
      super(Lang.text("wifi.module.emotes"));
      Wifi.modules().<EmotesModule>get(EmotesModule.class).prepare();
   }

   private static String t(String key) {
      return Lang.get("wifi.emotes." + key);
   }

   private float radius() {
      return Math.min(this.width, this.height) * 0.335F;
   }

   private int at(double mx, double my) {
      double dx = mx - this.width / 2.0;
      double dy = my - this.height / 2.0;
      double far = Math.sqrt(dx * dx + dy * dy);
      float r = this.radius();
      if (far < r * 0.52) {
         return -2;
      }

      if (far > r * 1.6) {
         return -1;
      }

      double turn = Math.atan2(dx, -dy) / (Math.PI * 2);
      return Math.floorMod((int)Math.floor((turn + 0.5 / this.list.size()) * this.list.size()), this.list.size());
   }

   private void pick(int i) {
      if (i >= 0 && this.list.get(i) == null) {
         this.close();
         WardrobeScreen.emotes();
      } else {
         if (i == -2) {
            Emotes.stop();
         } else {
            if (i < 0 || !Emotes.ready()) {
               return;
            }

            Emotes.start(((EmoteClip.Info)this.list.get(i)).id());
         }

         this.close();
         if (this.client != null) {
            this.client.options.attackKey.setPressed(false);
         }
      }
   }

   @Override
   protected void blur(DrawContext ctx, float delta) {
   }

   public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
      ctx.fill(0, 0, this.width, this.height, 1711276032);
   }

   public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
      this.backdrop(ctx, mouseX, mouseY, delta);
      Ui.resetState();
      GuiCanvas c = new GuiCanvas(ctx);
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.last) / 1.0E9F);
      this.last = now;
      float in = 1.0F - (float)Math.pow(1.0F - Math.min(1.0F, (float)(System.currentTimeMillis() - this.opened) / 180.0F), 3.0);
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      float r = this.radius() * (0.9F + 0.1F * in);
      int hover = this.at(mouseX, mouseY);
      int n = this.list.size();
      boolean ready = Emotes.ready();
      boolean dancing = Emotes.selfDancing();
      float outer = r * 1.36F;
      float hole = r * 0.52F;
      float part = 1.0F / n;
      c.pushAlpha(in);
      c.circleGlow(cx, cy, outer, r * 0.3F, Integer.MIN_VALUE);
      c.circle(cx, cy, outer, -1039200497);
      c.ring(cx, cy, outer - 0.5F, 1.0F, 788529151);

      for (int i = 0; i < n; i++) {
         double a = (Math.PI * 2) * (i + 0.5) * part;
         float sx = (float)Math.sin(a);
         float sy = -((float)Math.cos(a));
         Ui.line(ctx, cx + sx * hole * 1.12F, cy + sy * hole * 1.12F, cx + sx * outer * 0.95F, cy + sy * outer * 0.95F, 0.7F, 385875967);
      }

      float size = Math.min(r * 0.62F, (float)((Math.PI * 2) * r * part) * 0.94F);

      for (int i = 0; i < n; i++) {
         this.grow[i] = this.grow[i] + ((i == hover ? 1.0F : 0.0F) - this.grow[i]) * (1.0F - (float)Math.exp(-dt * 14.0F));
         float g = this.grow[i];
         double a = (Math.PI * 2) * i * part;
         float sx = (float)Math.sin(a);
         float sy = -((float)Math.cos(a));
         float x = cx + sx * r * (0.95F + 0.03F * g);
         float y = cy + sy * r * (0.95F + 0.03F * g);
         EmoteClip.Info emote = (EmoteClip.Info)this.list.get(i);
         boolean on = emote != null && emote.id().equals(Emotes.selfId());
         int accent = on ? -8458072 : 0xFF000000 | Theme.accent(i * part);
         float lit = Math.max(g, on ? 0.55F : 0.0F);
         if (lit > 0.01F) {
            c.circleGlow(x, y, size * 0.2F, size * 0.62F, Colors.withAlpha(accent, 0.42F * lit));
            float sweep = part * 0.72F * (0.4F + 0.6F * lit);
            c.arc(cx, cy, outer - 3.2F, 2.4F, i * part - 0.25F - sweep / 2.0F, sweep, Colors.withAlpha(accent, lit));
         }

         if (emote == null) {
            c.icon("plus", x - size * 0.09F, y - size * 0.09F, size * 0.18F, Colors.withAlpha(-1, 0.3F + 0.6F * g));
         } else {
            EmoteIcons.draw(
               ctx,
               emote.id(),
               x,
               y - size * 0.03F * g,
               size * (0.94F + 0.16F * g),
               Colors.withAlpha(!ready && !dancing ? -7631989 : -1, in * (0.86F + 0.14F * lit))
            );
         }

         c.textCenter(
            Fonts.BOLD,
            String.valueOf(i + 1),
            cx + sx * hole * 1.2F,
            cy + sy * hole * 1.2F,
            Math.max(5.5F, r * 0.052F),
            Colors.withAlpha(-1, 0.35F + 0.6F * lit)
         );
      }

      boolean stop = hover == -2 && dancing;
      boolean empty = hover >= 0 && this.list.get(hover) == null;
      c.circle(cx, cy, hole, stop ? -432335322 : -652732392);
      c.ring(cx, cy, hole - 0.5F, 1.2F, stop ? -38278 : Colors.withAlpha(0xFF000000 | Theme.accent(0.2F), 0.75F));
      String name = empty ? t("empty") : (hover >= 0 ? ((EmoteClip.Info)this.list.get(hover)).name() : (stop ? t("stop") : Lang.get("wifi.module.emotes")));
      String hint = empty
         ? t("choose")
         : (!ready && !dancing ? t("wait") : (stop ? EmoteClip.info(Emotes.selfId()).name() : (hover >= 0 ? t("click") : t("pick"))));
      fit(c, Fonts.BOLD, name, cx, cy - r * 0.045F, r * 0.145F, hole * 1.65F, -1);
      fit(c, Fonts.REGULAR, hint, cx, cy + r * 0.12F, r * 0.078F, hole * 1.6F, !ready && !dancing ? -17982 : -1275068417);
      c.popAlpha();
      Key key = InputUtil.fromTranslationKey(EmotesModule.KEY.getBoundKeyTranslationKey());
      if (!this.released && key.getCategory() == Type.field_1668 && key.getCode() > 0 && !Mc.isKeyDown(key.getCode())) {
         this.released = true;
         if (System.currentTimeMillis() - this.opened > 250L) {
            this.pick(hover);
         }
      }
   }

   private static void fit(GuiCanvas c, SdfFont font, String text, float cx, float cy, float size, float max, int color) {
      float w = font.width(text, size);
      c.textCenter(font, text, cx, cy, w > max ? size * max / w : size, color);
   }

   @Override
   protected boolean onMouseDown(double mx, double my, int button) {
      if (button != 0) {
         return false;
      }

      int i = this.at(mx, my);
      if (i == -1) {
         this.close();
      } else {
         this.pick(i);
      }

      return true;
   }

   @Override
   protected boolean onKey(int key, int scancode, int mods) {
      if (key >= 49 && key < 49 + this.list.size()) {
         this.pick(key - 49);
         return true;
      } else if (this.released && key == InputUtil.fromTranslationKey(EmotesModule.KEY.getBoundKeyTranslationKey()).getCode()) {
         this.close();
         return true;
      } else {
         return false;
      }
   }

   public boolean shouldPause() {
      return false;
   }
}
