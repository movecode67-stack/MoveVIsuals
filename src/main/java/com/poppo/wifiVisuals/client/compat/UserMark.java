package com.poppo.wifiVisuals.client.compat;

import com.poppo.wifiVisuals.client.mixin.PlayerModelPartsAccessor;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

import net.minecraft.util.Identifier;
import net.minecraft.client.network.PlayerListEntry;

@Environment(EnvType.CLIENT)
public final class UserMark {
   private static final Text BADGE = Text.literal("\ue000")
      .setStyle(net.minecraft.text.Style.EMPTY.withFont(Identifier.of("move-visuals", "badge")).withColor(16777215));
   private static final Text FLY_BADGE = Text.literal("\ue001").setStyle(BADGE.getStyle());

   private UserMark() {
   }

   public static Text badge() {
      return BADGE;
   }

   public static Text flyBadge() {
      return FLY_BADGE;
   }

   public static int modelParts(PlayerEntity player) {
      return (Byte)player.getDataTracker().get(PlayerModelPartsAccessor.wifi$modelParts()) & 0xFF;
   }

   public static String profileName(PlayerListEntry entry) {
      String name = entry.getProfile().getName();
      return name == null ? "" : name;
   }

   public static UUID profileId(PlayerListEntry entry) {
      return entry.getProfile().getId();
   }
}
