package com.poppo.wifiVisuals.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.poppo.wifiVisuals.client.gui.PinnedServerList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget.ServerEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ServerEntry.class)
public abstract class PinnedServerEntryMixin {
   @Shadow
   @Final
   private MultiplayerScreen screen;
   @Shadow
   @Final
   private ServerInfo server;

   @WrapOperation(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)I")
   )
   private int wifi$drawPinnedName(
      DrawContext context,
      TextRenderer font,
      String name,
      int x,
      int y,
      int color,
      Operation<Integer> original,
      @Local(argsOnly = true, ordinal = 5) int mouseX,
      @Local(argsOnly = true, ordinal = 6) int mouseY,
      @Local(argsOnly = true) boolean hovered
   ) {
      if (this.screen.getServerList() instanceof PinnedServerList && PinnedServerList.isBuiltIn(this.server)) {
         String star = "★";
         if (hovered && mouseX >= x - 1 && mouseX <= x + font.getWidth(star) && mouseY >= y - 1 && mouseY < y + 9 + 1) {
            this.screen.setTooltip(Text.translatable("wifi.server.pinned.tooltip", new Object[]{this.server.address}));
         }

         return (Integer)original.call(new Object[]{context, font, star, x, y, -11174});
      } else {
         return (Integer)original.call(new Object[]{context, font, name, x, y, color});
      }
   }

   @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private int wifi$reorderIndex(int index) {
      return this.screen.getServerList() instanceof PinnedServerList list ? Math.max(0, index - list.fixedRows()) : index;
   }

   @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/ServerList;size()I"))
   private int wifi$reorderSize(ServerList rows, Operation<Integer> original) {
      int size = (Integer)original.call(new Object[]{rows});
      if (rows instanceof PinnedServerList pinned) {
         return pinned.isPinned(this.server) ? 1 : size - pinned.fixedRows();
      } else {
         return size;
      }
   }

   @Inject(method = "swapEntries", at = @At("HEAD"), cancellable = true)
   private void wifi$preventMovingPin(int a, int b, CallbackInfo ci) {
      if (this.screen.getServerList() instanceof PinnedServerList list && (a < list.fixedRows() || b < list.fixedRows())) {
         ci.cancel();
      }
   }
}
