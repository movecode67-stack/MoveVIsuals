package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.compat.UserMark;
import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(PlayerListHud.class)
public abstract class PlayerListNameMixin {
   @Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true, require = 0)
   private void wifi$markPlayer(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
      Text name = (Text)cir.getReturnValue();
      Text marked = WifiBadge.decorateEntry(name, UserMark.profileId(entry), UserMark.profileName(entry));
      if (marked != name) {
         cir.setReturnValue(marked);
      }
   }
}
