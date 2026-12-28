package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Hooks;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.gui.HudEditorScreen;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.modules.hud.FloatingHud;
import com.poppo.wifiVisuals.client.modules.hud.TargetHud;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

@Environment(EnvType.CLIENT)
public final class HudManager {
   private HudManager() {
   }

   public static void register() {
      Hooks.registerHud();
   }

   public static void render(DrawContext ctx, RenderTickCounter tickCounter) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!mc.options.hudHidden && mc.player != null) {
         if (!(mc.currentScreen instanceof HudEditorScreen)) {
            Ui.resetState();
            KillEffects.renderOverlay(ctx);
            float td = Mc.tickDelta(tickCounter);
            float sw = ctx.getScaledWindowWidth();
            float sh = ctx.getScaledWindowHeight();

            for (Module m : Wifi.modules().all()) {
               if (m instanceof HudModule hud
                  && hud.isEnabled()
                  && hud.shouldRender()
                  && !(hud instanceof TargetHud target && target.followsInWorld())
                  && !FloatingHud.holds(hud)) {
                  drawElement(ctx, hud, td, sw, sh, false);
               }
            }
         }
      }
   }

   public static void drawElement(DrawContext ctx, HudModule hud, float td, float sw, float sh, boolean editor) {
      boolean previous = Ui.setVividHud(true);
      Ui.push(ctx);

      try {
         hud.prepareDraw(ctx, editor);
         Ui.translate(ctx, hud.screenX(sw), hud.screenY(sh));
         Ui.scale(ctx, hud.scale.f(), hud.scale.f());
         hud.drawStyled(ctx, td, editor);
      } catch (RuntimeException e) {
         WifiVisualsClient.LOGGER.error("HUD element {} failed", hud.id, e);
         hud.setEnabled(false, false);
      } finally {
         Ui.pop(ctx);
         Ui.setVividHud(previous);
      }
   }
}
