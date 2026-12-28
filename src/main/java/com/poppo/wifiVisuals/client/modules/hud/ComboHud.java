package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class ComboHud extends HudModule {
   public final ColorSetting color = this.add(new ColorSetting("color", -41009, true));
   public final NumberSetting from = this.add(new NumberSetting("from", 2.0, 1.0, 5.0, 1.0));
   public final NumberSetting keep = this.add(new NumberSetting("keep", 2.5, 1.0, 6.0, 0.1).unit("s"));
   public final BoolSetting timer = this.add(new BoolSetting("timer", true));
   public final BoolSetting glow = this.add(new BoolSetting("glow", true));
   private static final String WORD = "COMBO";
   private static final float NUM = 15.0F;
   private static final float SMALL = 4.6F;
   private static final float SPACING = 1.0F;
   private static final float GAP = 3.2F;
   private final Anim show = new Anim(0.0F, 12.0F);
   private int shown;
   private long seenHit;
   private long popAt;

   public ComboHud() {
      super("combo_hud", "bolt", 6, 34.0F, 24.0F);
   }

   private boolean live(long now) {
      int n = Combat.combo();
      if (n >= this.from.i() && !(now - Combat.lastHitTime() > this.keep.d() * 1000.0)) {
         LivingEntity t = Combat.target((long)(this.keep.d() * 1000.0) + 500L, false);
         return t != null && t.isAlive();
      } else {
         return false;
      }
   }

   @Override
   public boolean shouldRender() {
      return mc.player != null && (this.show.get() > 0.01F || this.live(System.currentTimeMillis()));
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      long now = System.currentTimeMillis();
      long last = Combat.lastHitTime();
      boolean live = this.live(now);
      if (live) {
         this.shown = Combat.combo();
      }

      if (last != this.seenHit) {
         this.seenHit = last;
         this.popAt = now;
      }

      float a = editor ? 1.0F : this.show.to(live ? 1.0F : 0.0F);
      int count = editor ? 3 : Math.max(1, this.shown);
      float pop = editor ? 0.0F : Math.max(0.0F, 1.0F - (float)(now - this.popAt) / 260.0F);
      pop *= pop;
      float left = editor ? 0.65F : Math.max(0.0F, Math.min(1.0F, 1.0F - (float)(now - last) / (float)(this.keep.d() * 1000.0)));
      SdfFont font = Fonts.POPPINS;
      String num = String.valueOf(count);
      float nw = font.width(num, 15.0F);
      float ww = wordWidth(font);
      float h = font.cap() * 15.0F + 4.0F;
      this.size(nw + 3.2F + ww + 2.0F, h);
      if (!(a < 0.02F)) {
         int acc = this.color.color(0.0F);
         int acc2 = this.color.color(0.5F);
         float base = 1.0F + font.cap() * 15.0F;
         float midY = 1.0F + font.cap() * 15.0F * 0.5F;
         if (this.glow.on()) {
            Ui.circleGlow(ctx, nw * 0.5F, midY, 4.5F + 5.0F * pop, 7.0F + 4.0F * pop, Colors.withAlpha(acc, (0.16F + 0.45F * pop) * a));
         }

         float grow = 1.0F + 0.32F * pop;
         float gx = nw * 0.5F * (1.0F - grow);
         float gb = base + font.cap() * 15.0F * (grow - 1.0F) * 0.5F;
         Ui.textShadow(ctx, font, num, gx, gb, 15.0F * grow, Colors.fade(Colors.lerp(-1, acc, pop), a));
         float x = nw + 3.2F;
         float wordBase = base - font.cap() * 15.0F * 0.18F;
         int wordCol = Colors.fade(Colors.lerp(-1052689, acc, 0.25F + 0.5F * pop), a);

         for (int i = 0; i < "COMBO".length(); i++) {
            x += Ui.textShadow(ctx, font, String.valueOf("COMBO".charAt(i)), x, wordBase, 4.6F, wordCol) + 1.0F;
         }

         if (this.timer.on()) {
            float tx = nw + 3.2F;
            float ty = wordBase + 2.2F;
            float tw = ww;
            Ui.rect(ctx, tx, ty, tw, 1.1F, 0.55F, Colors.fade(1090519039, a));
            if (left > 0.0F) {
               Ui.gradH(ctx, tx, ty, Math.max(1.1F, tw * left), 1.1F, 0.55F, Colors.fade(acc, a), Colors.fade(acc2, a));
            }
         }
      }
   }

   private static float wordWidth(SdfFont font) {
      float w = 0.0F;

      for (int i = 0; i < "COMBO".length(); i++) {
         w += font.width(String.valueOf("COMBO".charAt(i)), 4.6F) + 1.0F;
      }

      return w - 1.0F;
   }
}
