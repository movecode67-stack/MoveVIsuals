package com.poppo.wifiVisuals.client.mixin;

import com.mojang.datafixers.util.Pair;
import com.poppo.wifiVisuals.client.core.EatTracker;
import com.poppo.wifiVisuals.client.core.ServerTickRate;
import com.poppo.wifiVisuals.client.modules.entity.EatSounds;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityEquipmentUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundEvents;
import net.minecraft.sound.SoundCategory;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
   @Inject(method = "onWorldTimeUpdate", at = @At("TAIL"))
   private void wifi$serverTime(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
      ClientWorld world = MinecraftClient.getInstance().world;
      if (world != null) {
         ServerTickRate.sample(world);
      }
   }

   @Inject(method = "onTitle", at = @At("TAIL"))
   private void wifi$title(TitleS2CPacket packet, CallbackInfo ci) {
      KillEffects.onServerMessage(packet.comp_2281());
   }

   @Inject(method = "onSubtitle", at = @At("TAIL"))
   private void wifi$subtitle(SubtitleS2CPacket packet, CallbackInfo ci) {
      KillEffects.onServerMessage(packet.comp_2280());
   }

   @Inject(method = "onOverlayMessage", at = @At("TAIL"))
   private void wifi$overlay(OverlayMessageS2CPacket packet, CallbackInfo ci) {
      KillEffects.onServerMessage(packet.comp_2279());
   }

   @Inject(method = "onPlaySound", at = @At("HEAD"), cancellable = true)
   private void wifi$eatFinishSound(PlaySoundS2CPacket packet, CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (packet.getCategory() == SoundCategory.field_15254
         && packet.getVolume() == 1.0F
         && mc.isOnThread()
         && mc.world != null
         && EatSounds.handleFinishPacket(packet)) {
         ci.cancel();
      }
   }

   @Inject(method = "onEntityEquipmentUpdate", at = @At("HEAD"))
   private void wifi$equipment(EntityEquipmentUpdateS2CPacket packet, CallbackInfo ci) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.isOnThread() && mc.world != null) {
         if (mc.world.getEntityById(packet.getEntityId()) instanceof LivingEntity living) {
            for (Pair<EquipmentSlot, ItemStack> p : packet.getEquipmentList()) {
               EatTracker.equipment(living.getId(), (EquipmentSlot)p.getFirst(), living.getEquippedStack((EquipmentSlot)p.getFirst()), (ItemStack)p.getSecond());
            }
         }
      }
   }

   @Inject(method = "onPlaySound", at = @At("TAIL"))
   private void wifi$sound(PlaySoundS2CPacket packet, CallbackInfo ci) {
      if (packet.getSound().comp_349() == SoundEvents.field_19149) {
         EatTracker.burp(packet.getX(), packet.getY(), packet.getZ());
      }
   }
}
