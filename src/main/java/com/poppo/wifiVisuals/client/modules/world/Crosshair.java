package com.poppo.wifiVisuals.client.modules.world;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.hit.EntityHitResult;

@Environment(EnvType.CLIENT)
public class Crosshair extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "cross", "cross", "dot", "circle", "cross_dot"));
   public final NumberSetting size = this.add(new NumberSetting("size", 4.0, 1.0, 10.0, 0.5));
   public final NumberSetting gap = this.add(new NumberSetting("gap", 2.0, 0.0, 8.0, 0.5));
   public final NumberSetting thickness = this.add(new NumberSetting("thickness", 1.0, 0.5, 3.0, 0.25));
   public final BoolSetting dynamic = this.add(new BoolSetting("dynamic", true));
   public final BoolSetting themeColor = this.add(new BoolSetting("theme_color", true).section("wifi.section.colors"));
   public final ColorSetting color = this.add(new ColorSetting("color", -1)).visibleIf(() -> !this.themeColor.on());
   public final BoolSetting outline = this.add(new BoolSetting("outline", true));
   public final BoolSetting targetColor = this.add(new BoolSetting("target_color", true));
   private final Anim spread = new Anim(0.0F, 14.0F);
   private final Anim onTarget = new Anim(0.0F, 14.0F);

   public Crosshair() {
      super("crosshair", Category.WORLD, "crosshair");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   public static boolean hidesVanilla() {
      Crosshair c = Wifi.modules() == null ? null : Wifi.modules().get(Crosshair.class);
      return c != null && c.isEnabled();
   }

   @Override
   public Play preview() {
      final Anim previewSpread = new Anim(0.0F, 14.0F);
      final Anim previewTarget = new Anim(0.0F, 14.0F);
      return new Plays.Over(Plays.hits(this)) {
         @Override
         public void start(Stage s) {
            super.start(s);
            s.eyes(true);
            s.hero().pitch = 8.0F;
         }

         @Override
         public void overlay(Stage s, DrawContext ctx, float x, float y, float w, float h) {
            float sp = previewSpread.to(Crosshair.this.dynamic.on() ? s.attackCooldown() : 0.0F);
            float tgt = previewTarget.to(Crosshair.this.targetColor.on() && s.foe().visible ? 1.0F : 0.0F);
            Crosshair.this.drawAt(ctx, x + w / 2.0F, y + h / 2.0F, sp, tgt);
         }
      };
   }

   public void draw(DrawContext ctx) {
      if (mc.player != null && !mc.options.hudHidden) {
         if (mc.options.getPerspective().isFirstPerson()) {
            if (!mc.player.isSpectator()) {
               float cx = ctx.getScaledWindowWidth() / 2.0F;
               float cy = ctx.getScaledWindowHeight() / 2.0F;
               float cd = this.dynamic.on() ? 1.0F - mc.player.getAttackCooldownProgress(0.0F) : 0.0F;
               float sp = this.spread.to(cd);
               float tgt = this.onTarget.to(this.targetColor.on() && mc.crosshairTarget instanceof EntityHitResult ? 1.0F : 0.0F);
               this.drawAt(ctx, cx, cy, sp, tgt);
            }
         }
      }
   }

   public void drawAt(DrawContext ctx, float cx, float cy, float sp, float tgt) {
      int col = this.themeColor.on() ? Theme.accent(0.0F) : this.color.color();
      col = Colors.lerp(col, -50354, tgt);
      float g = this.gap.f() + sp * 3.0F;
      float len = this.size.f();
      float t = this.thickness.f();
      int out = -1342177280;
      String s = this.style.get();
      if (s.startsWith("cross")) {
         this.line(ctx, cx - t / 2.0F, cy - g - len, t, len, col, out);
         this.line(ctx, cx - t / 2.0F, cy + g, t, len, col, out);
         this.line(ctx, cx - g - len, cy - t / 2.0F, len, t, col, out);
         this.line(ctx, cx + g, cy - t / 2.0F, len, t, col, out);
      }

      if (s.equals("dot") || s.equals("cross_dot")) {
         if (this.outline.on()) {
            Ui.circle(ctx, cx, cy, t + 0.9F, out);
         }

         Ui.circle(ctx, cx, cy, t + 0.3F, col);
      }

      if (s.equals("circle")) {
         float r = 3.0F + g;
         if (this.outline.on()) {
            Ui.ring(ctx, cx, cy, r, t + 1.2F, out);
         }

         Ui.ring(ctx, cx, cy, r, t, col);
         Ui.circle(ctx, cx, cy, 0.8F, col);
      }
   }

   private void line(DrawContext ctx, float x, float y, float w, float h, int col, int out) {
      if (this.outline.on()) {
         Ui.rect(ctx, x - 0.6F, y - 0.6F, w + 1.2F, h + 1.2F, 0.8F, out);
      }

      Ui.rect(ctx, x, y, w, h, Math.min(w, h) / 2.0F, col);
   }
}
