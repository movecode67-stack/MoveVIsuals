package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.modules.hud.HotbarCustomizer;
import com.poppo.wifiVisuals.client.modules.hud.PotionHud;
import com.poppo.wifiVisuals.client.modules.hud.SmoothHotbar;
import com.poppo.wifiVisuals.client.modules.world.CleanView;
import com.poppo.wifiVisuals.client.modules.world.Crosshair;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.function.Function;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(InGameHud.class)
public abstract class InGameHudMixin {
   @Redirect(
      method = "renderCrosshair",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Ljava/util/function/Function;Lnet/minecraft/util/Identifier;IIII)V"),
      require = 0
   )
   private void wifi$hideVanillaCrosshair(DrawContext ctx, Function<Identifier, RenderLayer> layers, Identifier sprite, int x, int y, int w, int h) {
      if (!Crosshair.hidesVanilla() || !"hud/crosshair".equals(sprite.getPath())) {
         ctx.drawGuiTexture(layers, sprite, x, y, w, h);
      }
   }

   @Inject(method = "renderCrosshair", at = @At("RETURN"))
   private void wifi$crosshair(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (Wifi.modules() != null) {
         Crosshair c = Wifi.modules().get(Crosshair.class);
         if (c != null && c.isEnabled()) {
            Ui.resetState();
            c.draw(ctx);
         }
      }
   }

   @Inject(method = "renderStatusEffectOverlay", at = @At("HEAD"), cancellable = true)
   private void wifi$statusEffects(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (Wifi.modules() != null) {
         PotionHud p = Wifi.modules().get(PotionHud.class);
         if (p != null && p.isEnabled() && p.hideVanilla.on()) {
            ci.cancel();
         }
      }
   }

   @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
   private void wifi$hotbar(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
      if (Wifi.modules() != null) {
         SmoothHotbar h = Wifi.modules().get(SmoothHotbar.class);
         if (h != null && h.isEnabled() && h.canReplace()) {
            float tickDelta = Mc.tickDelta(tickCounter);
            h.renderHotbar(ctx, tickDelta);
            HotbarCustomizer.render(ctx, tickDelta, true);
            ci.cancel();
         }
      }
   }

   @Inject(method = "renderHotbar", at = @At("RETURN"))
   private void wifi$hotbarLabels(DrawContext ctx, RenderTickCounter tickCounter, CallbackInfo ci) {
      HotbarCustomizer.render(ctx, Mc.tickDelta(tickCounter), false);
   }

   @Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
   private void wifi$vignette(DrawContext context, Entity entity, CallbackInfo ci) {
      CleanView c = CleanView.active();
      if (c != null && c.vignette.on()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
   private void wifi$portal(DrawContext context, float nauseaStrength, CallbackInfo ci) {
      CleanView c = CleanView.active();
      if (c != null && c.portal.on()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSpyglassOverlay", at = @At("HEAD"), cancellable = true)
   private void wifi$spyglass(DrawContext context, float scale, CallbackInfo ci) {
      CleanView c = CleanView.active();
      if (c != null && c.spyglass.on()) {
         ci.cancel();
      }
   }

   @Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
   private void wifi$overlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
      CleanView c = CleanView.active();
      if (c != null) {
         String path = texture.getPath();
         if (c.pumpkin.on() && path.contains("pumpkin")) {
            ci.cancel();
         } else if (c.freezing.on() && path.contains("powder_snow")) {
            ci.cancel();
         }
      }
   }
}
