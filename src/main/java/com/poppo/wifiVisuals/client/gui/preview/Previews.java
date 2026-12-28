package com.poppo.wifiVisuals.client.gui.preview;

import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.OptionGallery;
import com.poppo.wifiVisuals.client.gui.Previewable;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class Previews {
   private static final Map<Module, Previewable> CACHE = new IdentityHashMap();

   private Previews() {
   }

   public static Previewable of(Module m) {
      if (m == null) {
         return null;
      } else if (m instanceof Previewable p) {
         return p;
      } else {
         if (CACHE.containsKey(m)) {
            return (Previewable)CACHE.get(m);
         }

         Previewable p = m instanceof HudModule hud ? new Previews.HudCard(hud) : (m.preview() != null ? new Previews.StageCard(m) : null);
         CACHE.put(m, p);
         return p;
      }
   }

   public static boolean clickable(Module m) {
      return false;
   }

   public static void toggleLive(Module m) {
      if (LivePreview.module() == m) {
         LivePreview.stop();
      } else {
         LivePreview.start(m);
      }
   }

   public static void controlButton(DrawContext ctx, float x, float y, float size, String icon, boolean crossed) {
      float r = size / 2.0F;
      float cx = x + r;
      float cy = y + r;
      Ui.circle(ctx, cx, cy, r, -1609296876);
      Ui.ring(ctx, cx, cy, r, 0.8F, 822083583);
      float is = size * 0.55F;
      Ui.icon(ctx, icon, cx - is / 2.0F, cy - is / 2.0F, is, crossed ? -6118750 : -1);
      if (crossed) {
         Ui.line(ctx, cx - r * 0.55F, cy - r * 0.55F, cx + r * 0.55F, cy + r * 0.55F, 1.1F, -42390);
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class HudCard implements Previewable {
      final HudModule hud;
      boolean failed;

      HudCard(HudModule hud) {
         this.hud = hud;
      }

      @Override
      public float previewHeight(float width) {
         return 90.0F;
      }

      @Override
      public void drawPreview(DrawContext ctx, float x, float y, float w, float h) {
         Ui.gradV(ctx, x, y, w, h, 8.0F, -14145496, -15263977);
         Ui.stroke(ctx, x, y, w, h, 8.0F, 1.0F, 385875967);
         if (!this.failed) {
            try {
               this.hud.prepareDraw(ctx, true);
            } catch (RuntimeException e) {
               this.failed = true;
               return;
            }

            float sc = Math.max(0.05F, this.hud.scale.f());
            float hw = this.hud.scaledWidth() / sc;
            float hh = this.hud.scaledHeight() / sc;
            if (!(hw > 1.0F) || !(hh > 1.0F)) {
               hw = 40.0F;
               hh = 12.0F;
            }

            float top = y + 4.0F;
            float avail = h - 22.0F;
            float s = Math.min(2.4F, Math.min((w - 18.0F) / hw, avail / hh));
            Ui.pushScissor(ctx, x, y, w, h - 14.0F);
            Ui.push(ctx);
            Ui.translate(ctx, x + (w - hw * s) / 2.0F, top + (avail - hh * s) / 2.0F + 2.0F);
            Ui.scale(ctx, s, s);
            boolean vivid = Ui.setVividHud(true);

            try {
               this.hud.drawStyled(ctx, 1.0F, true);
            } catch (RuntimeException e) {
               this.failed = true;
            } finally {
               Ui.setVividHud(vivid);
               Ui.pop(ctx);
               Ui.popScissor(ctx);
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class StageCard implements Previewable {
      final Module m;
      private final float[] stopBtn = new float[3];
      private final float[] soundBtn = new float[3];

      StageCard(Module m) {
         this.m = m;
      }

      @Override
      public float previewHeight(float width) {
         return Math.round(width * 0.56F);
      }

      @Override
      public void drawPreview(DrawContext ctx, float x, float y, float w, float h) {
         Stage stage = Stage.get();
         this.stopBtn[2] = this.soundBtn[2] = 0.0F;
         if (!Stage.available() || !stage.update(this.m)) {
            Ui.gradV(ctx, x, y, w, h, 6.0F, -14145496, -15263977);
            Ui.stroke(ctx, x, y, w, h, 6.0F, 1.0F, 385875967);
            Ui.textCenter(ctx, Fonts.REGULAR, Lang.get("wifi.ui.stage.none"), x + w / 2.0F, y + h / 2.0F, 5.2F, -6842473);
         } else if (!OptionGallery.covers(ctx, x, y, w, h)) {
            StageView.draw(ctx, stage, x, y, w, h);
            stage.drawOverlay(ctx, x, y, w, h);
            float fade = stage.fade();
            if (fade > 0.01F) {
               Ui.rect(ctx, x, y, w, h, 0.0F, Colors.withAlpha(-16382458, fade));
            }

            Ui.stroke(ctx, x, y, w, h, 0.0F, 1.0F, 520093695);
            float size = 11.0F;
            float gap = 3.5F;
            float by = y + 4.0F;
            float sx = x + w - 4.0F - size;
            float px = sx - gap - size;
            boolean stopped = Stage.stopped();
            boolean muted = Stage.muted();
            Previews.controlButton(ctx, px, by, size, stopped ? "play" : "pause", false);
            Previews.controlButton(ctx, sx, by, size, "music", muted);
            this.stopBtn[0] = px;
            this.stopBtn[1] = by;
            this.stopBtn[2] = size;
            this.soundBtn[0] = sx;
            this.soundBtn[1] = by;
            this.soundBtn[2] = size;
         }
      }

      @Override
      public boolean mouseClicked(float mx, float my) {
         if (inside(this.stopBtn, mx, my)) {
            Stage.stopped(!Stage.stopped());
            return true;
         } else if (inside(this.soundBtn, mx, my)) {
            Stage.muted(!Stage.muted());
            return true;
         } else {
            return false;
         }
      }

      private static boolean inside(float[] b, float mx, float my) {
         float pad = 1.5F;
         return b[2] > 0.0F && mx >= b[0] - pad && mx <= b[0] + b[2] + pad && my >= b[1] - pad && my <= b[1] + b[2] + pad;
      }
   }
}
