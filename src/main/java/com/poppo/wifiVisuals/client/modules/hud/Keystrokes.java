package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class Keystrokes extends HudModule {
   public final BoolSetting mouse = this.add(new BoolSetting("mouse", true).section("wifi.section.content"));
   public final BoolSetting cps = this.add(new BoolSetting("cps", true)).visibleIf(() -> this.mouseOn());
   public final BoolSetting space = this.add(new BoolSetting("space", true));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 0.55, 0.1, 1.0, 0.05).section("wifi.section.style"));
   private static final Deque<Long> LEFT = new ArrayDeque();
   private static final Deque<Long> RIGHT = new ArrayDeque();
   private static final float TILE = 21.0F;
   private static final float GAP = 2.5F;
   private static final float SPACE = 10.5F;

   public Keystrokes() {
      super("keystrokes", "keyboard", 2, 6.0F, 60.0F);
      this.usePanelStyle();
   }

   private boolean mouseOn() {
      return this.mouse.on();
   }

   public static void registerClick(int button) {
      Keystrokes k = Wifi.modules() == null ? null : Wifi.modules().get(Keystrokes.class);
      if (k != null && k.isEnabled()) {
         Deque<Long> clicks = button == 0 ? LEFT : (button == 1 ? RIGHT : null);
         if (clicks != null) {
            long now = System.nanoTime();
            prune(clicks, now);
            clicks.addLast(now);
         }
      }
   }

   private static int cps(Deque<Long> q) {
      prune(q, System.nanoTime());
      return q.size();
   }

   private static void prune(Deque<Long> q, long now) {
      while (!q.isEmpty() && now - q.peekFirst() >= 1000000000L) {
         q.removeFirst();
      }
   }

   @Override
   public void prepareDraw(DrawContext ctx, boolean editor) {
      this.size(68.0F, 44.5F + (this.mouse.on() ? 23.5F : 0.0F) + (this.space.on() ? 13.0F : 0.0F));
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      float k = 21.0F;
      float g = 2.5F;
      float w = this.width;
      float y = 0.0F;
      this.key(ctx, k + g, y, k, k, bound(mc.options.forwardKey), null, mc.options.forwardKey);
      y += k + g;
      this.key(ctx, 0.0F, y, k, k, bound(mc.options.leftKey), null, mc.options.leftKey);
      this.key(ctx, k + g, y, k, k, bound(mc.options.backKey), null, mc.options.backKey);
      this.key(ctx, (k + g) * 2.0F, y, k, k, bound(mc.options.rightKey), null, mc.options.rightKey);
      y += k + g;
      if (this.mouse.on()) {
         float mw = (w - g) / 2.0F;
         this.key(ctx, 0.0F, y, mw, k, "LMB", this.cps.on() ? cps(LEFT) + " CPS" : null, mc.options.attackKey);
         this.key(ctx, mw + g, y, mw, k, "RMB", this.cps.on() ? cps(RIGHT) + " CPS" : null, mc.options.useKey);
         y += k + g;
      }

      if (this.space.on()) {
         this.key(ctx, 0.0F, y, w, 10.5F, null, null, mc.options.jumpKey);
      }
   }

   private static String bound(KeyBinding binding) {
      return binding.getBoundKeyLocalizedText().getString().toUpperCase(Locale.ROOT);
   }

   private void key(DrawContext ctx, float x, float y, float w, float h, String label, String detail, KeyBinding binding) {
      boolean down = binding.isPressed();
      if (down) {
         Ui.rect(ctx, x, y, w, h, 4.0F, -1);
      } else if (this.liquidGlass()) {
         int tint = Theme.mix(0.32F);
         float alpha = this.opacity.f();
         Ui.gradV(ctx, x, y, w, h, 5.0F, Colors.withAlpha(Colors.lerp(-12500671, tint, 0.29F), alpha), Colors.withAlpha(1052688, alpha));
         Ui.stroke4(ctx, x, y, w, h, 5.0F, 0.7F, -1761607681, Colors.withAlpha(tint, 0.52F), 905969663, Colors.withAlpha(tint, 0.42F));
      } else {
         Ui.gradV(ctx, x, y, w, h, 4.0F, Colors.withAlpha(3223857, this.opacity.f()), Colors.withAlpha(1052688, this.opacity.f()));
         Ui.stroke(ctx, x, y, w, h, 4.0F, 0.55F, 732999856);
      }

      int tc = down ? -14342875 : -526345;
      float cx = x + w / 2.0F;
      float cy = y + h / 2.0F;
      if (label == null) {
         Ui.rect(ctx, cx - 11.0F, cy - 0.75F, 22.0F, 1.5F, 0.75F, tc);
      } else {
         SdfFont pixel = Fonts.minecraft();
         SdfFont font = pixel == null ? Fonts.BOLD : pixel;
         float cap = detail == null ? 8.2F : 8.8F;
         Ui.textCenter(ctx, font, Ui.ellipsize(font, label, cap, w - 4.0F), cx, detail == null ? cy : y + 7.0F, cap, tc);
         if (detail != null) {
            Ui.textCenter(ctx, font, detail, cx, y + 15.2F, 5.1F, down ? -12566464 : -1907998);
         }
      }
   }
}
