package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.core.PinnedServers;
import com.poppo.wifiVisuals.client.gui.PinnedServerList;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.DisconnectedScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.option.ServerList;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget.ServerEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerPinnedMixin {
   @Shadow
   protected MultiplayerServerListWidget serverListWidget;
   @Shadow
   private ServerList serverList;
   @Shadow
   private ButtonWidget buttonEdit;
   @Shadow
   private ButtonWidget buttonDelete;

   @Redirect(method = "init", at = @At(value = "NEW", target = "Lnet/minecraft/client/option/ServerList;"))
   private ServerList wifi$serverList(MinecraftClient client) {
      return new PinnedServerList(client);
   }

   @Inject(method = "connect(Lnet/minecraft/client/network/ServerInfo;)V", at = @At("HEAD"), cancellable = true)
   private void wifi$restoreOfficialDestination(ServerInfo info, CallbackInfo ci) {
      if (PinnedServerList.isBuiltIn(info)) {
         PinnedServerList.restoreOfficialIdentity(info);
         if (info.address.isEmpty()) {
            MinecraftClient.getInstance()
               .setScreen(
                  new DisconnectedScreen(
                     (Screen)this,
                     Text.translatable("wifi.server.pinned.integrity_title"),
                     Text.translatable("wifi.server.pinned.integrity_error")
                  )
               );
            ci.cancel();
         }
      }
   }

   @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
   private void wifi$refreshPinned(CallbackInfo ci) {
      if (this.serverList instanceof PinnedServers.Loaded loaded && loaded.wifi$pinnedVersion() != PinnedServers.version()) {
         ((MultiplayerScreenInvoker)this).wifi$refresh();
         ci.cancel();
      }
   }

   @Inject(method = "updateButtonActivationStates", at = @At("RETURN"))
   private void wifi$lockPinnedButtons(CallbackInfo ci) {
      if (this.wifi$pinnedSelected()) {
         this.buttonEdit.active = false;
         this.buttonDelete.active = false;
      }
   }

   @Inject(method = {"editEntry", "removeEntry"}, at = @At("HEAD"), cancellable = true)
   private void wifi$lockPinnedEntry(boolean confirmed, CallbackInfo ci) {
      if (confirmed && this.wifi$pinnedSelected()) {
         ci.cancel();
      }
   }

   @Unique
   private boolean wifi$pinnedSelected() {
      if (!(this.serverListWidget.getSelectedOrNull() instanceof ServerEntry entry)) {
         return false;
      } else {
         ServerInfo info = entry.getServer();
         return info instanceof PinnedServers.Pinned || this.serverList instanceof PinnedServerList pinned && pinned.isPinned(info);
      }
   }
}
