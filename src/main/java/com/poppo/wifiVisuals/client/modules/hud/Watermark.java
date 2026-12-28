package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Watermark extends HudModule {
   public final BoolSetting ping = this.add(new BoolSetting("ping", true).section("wifi.section.content"));
   public final BoolSetting fps = this.add(new BoolSetting("fps", true));
   public final BoolSetting tps = this.add(new BoolSetting("tps", false));
   public final BoolSetting server = this.add(new BoolSetting("server", true));
   public final BoolSetting nick = this.add(new BoolSetting("nick", true));
   public final BoolSetting coords = this.add(new BoolSetting("coords", false));
   public final BoolSetting clock = this.add(new BoolSetting("clock", false));
   public final BoolSetting brand = this.add(new BoolSetting("brand", false));
   private static final float H = 20.0F;
   private final Map<String, Anim> widths = new HashMap();
   private final Anim total = new Anim(60.0F, 10.0F);
   private float shownFps = -1.0F;
   private float shownPing = -1.0F;

   public Watermark() {
      super("watermark", "logo", 0, 6.0F, 6.0F);
      this.usePanelStyle();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      float dt = Frame.delta();
      List<Watermark.Item> items = new ArrayList();
      if (this.ping.on()) {
         int latency = HudReadout.latency();
         this.shownPing = latency >= 0 && !(this.shownPing < 0.0F) ? this.shownPing + (latency - this.shownPing) * Math.min(1.0F, dt * 6.0F) : latency;
         items.add(new Watermark.Item("ping", "wifi", latency < 0 ? HudReadout.value(HudReadout.Kind.PING, editor) : Math.round(this.shownPing) + " ms"));
      }

      if (this.fps.on()) {
         int f = mc.getCurrentFps();
         this.shownFps = this.shownFps < 0.0F ? f : this.shownFps + (f - this.shownFps) * Math.min(1.0F, dt * 5.0F);
         items.add(new Watermark.Item("fps", "monitor", Math.round(this.shownFps) + " FPS"));
      }

      if (this.tps.on()) {
         items.add(new Watermark.Item("tps", "gauge", HudReadout.value(HudReadout.Kind.TPS, editor)));
      }

      if (this.server.on()) {
         items.add(new Watermark.Item("server", "cloud", HudReadout.serverAddress()));
      }

      if (this.nick.on()) {
         items.add(new Watermark.Item("nick", "user", mc.getSession().getUsername()));
      }

      if (this.coords.on() && mc.player != null) {
         items.add(
            new Watermark.Item(
               "coords",
               "pin",
               String.format(
                  Locale.ROOT,
                  "%d, %d, %d",
                  new Object[]{
                     (int)Math.floor(mc.player.getX()),
                     (int)Math.floor(mc.player.getY()),
                     (int)Math.floor(mc.player.getZ())
                  }
               )
            )
         );
      }

      if (this.clock.on()) {
         items.add(new Watermark.Item("clock", "clock", HudReadout.time()));
      }

      float tile = 14.0F;
      float lead = 3.0F + tile + (this.brand.on() ? 5.0F + Ui.width(Fonts.DISPLAY, "wifi", 8.5F) : 0.0F) + 7.0F;
      float target = lead;
      float[] w = new float[items.size()];

      for (int i = 0; i < items.size(); i++) {
         Watermark.Item it = (Watermark.Item)items.get(i);
         float want = 11.0F + Ui.width(Fonts.BOLD, it.text(), 6.8F) + 9.0F;
         Anim a = (Anim)this.widths.computeIfAbsent(it.key(), k -> new Anim(want, 12.0F));
         w[i] = a.to(want);
         target += want;
      }

      this.widths.keySet().removeIf(k -> items.stream().noneMatch(itx -> itx.key().equals(k)));
      float width = this.total.to(target);
      this.size(width, 20.0F);
      Glass.panel(ctx, 0.0F, 0.0F, width, 20.0F, 10.0F);
      double cycle = Frame.time() % 7.0;
      if (cycle < 1.4) {
         float p = (float)(cycle / 1.4);
         float gx = -30.0F + (width + 60.0F) * p;
         float a = (float)Math.sin(Math.PI * p) * 0.8F;
         Ui.gradH(ctx, Math.max(4.0F, gx - 18.0F), 0.0F, 18.0F, 1.0F, 0.5F, Colors.withAlpha(Theme.accent(0.3F), 0.0F), Colors.withAlpha(Theme.accent(0.3F), a));
         Ui.gradH(ctx, gx, 0.0F, 18.0F, 1.0F, 0.5F, Colors.withAlpha(Theme.accent(0.3F), a), Colors.withAlpha(Theme.accent(0.3F), 0.0F));
      }

      float breathe = 0.5F + 0.5F * (float)Math.sin(Frame.time() * 1.8);
      float tx = 3.0F;
      float ty = (20.0F - tile) / 2.0F;
      Ui.shadow(ctx, tx, ty, tile, tile, 4.5F, 5.0F + 2.0F * breathe, Colors.withAlpha(Theme.accent(0.0F), 0.35F + 0.2F * breathe));
      Ui.rect4(ctx, tx, ty, tile, tile, 4.5F, Theme.accent(0.0F), Theme.accent(0.3F), Theme.accent(0.6F), Theme.accent(0.3F));
      Ui.icon(ctx, "logo", tx + 2.5F, ty + 2.5F, tile - 5.0F, -1);
      float x = tx + tile + 5.0F;
      if (this.brand.on()) {
         Ui.textMidGrad(ctx, Fonts.DISPLAY, "wifi", x, 10.0F, 8.5F, -1184275, Colors.mixWhite(Theme.accent(0.4F), 0.55F));
         x += Ui.width(Fonts.DISPLAY, "wifi", 8.5F) + 7.0F;
      } else {
         x += 2.0F;
      }

      Ui.pushScissor(ctx, 0.0F, 0.0F, width - 4.0F, 20.0F);

      for (int i = 0; i < items.size(); i++) {
         Watermark.Item it = (Watermark.Item)items.get(i);
         Ui.icon(ctx, it.icon(), x, 6.0F, 8.0F, Theme.accent(i * 0.12F));
         Ui.textMid(ctx, Fonts.BOLD, it.text(), x + 11.0F, 10.0F, 6.8F, -1184275);
         x += w[i];
      }

      Ui.popScissor(ctx);
   }

   @Environment(EnvType.CLIENT)
   private record Item(String key, String icon, String text) {
   }
}
