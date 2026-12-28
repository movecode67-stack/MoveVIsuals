package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import java.util.UUID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.Sound;
import net.minecraft.client.sound.WeightedSoundSet;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;
import net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

@Environment(EnvType.CLIENT)
public final class EatSounds extends Module {
   private static final String CLASSIC = "eat_minecraft";
   private static final String WIFICRAFT = "eat_wificraft";
   private static final String CRUNCH = "eat_crunch";
   private static final String MAGIC = "eat_magic";
   private static final String CARROT = "eat_carrot";
   private static final String COOKIE = "eat_cookie";
   private static final String CRISPS = "eat_crisps";
   private static final String[] PACKS = new String[]{"eat_minecraft", "eat_wificraft", "eat_crunch", "eat_magic", "eat_carrot", "eat_cookie", "eat_crisps"};
   public final ModeSetting normalSound = this.add(new ModeSetting("normal_sound", "eat_minecraft", PACKS));
   public final NumberSetting volume = this.add(new NumberSetting("volume", 100.0, 0.0, 300.0, 1.0).unit("%"));
   public final NumberSetting pitch = this.add(new NumberSetting("pitch", 1.0, 0.5, 2.0, 0.05).unit("×"));
   public final BoolSetting randomizePitch = this.add(new BoolSetting("randomize_pitch", false));
   public final BoolSetting differentGoldenApple = this.add(new BoolSetting("different_golden_apple", false));
   public final ModeSetting goldenAppleSound = this.add(new ModeSetting("golden_apple_sound", "eat_crunch", PACKS)).visibleIf(this.differentGoldenApple::on);
   public final BoolSetting differentEnchantedApple = this.add(new BoolSetting("different_enchanted_apple", false));
   public final ModeSetting enchantedAppleSound = this.add(new ModeSetting("enchanted_apple_sound", "eat_magic", PACKS))
      .visibleIf(this.differentEnchantedApple::on);
   private EatSounds.FinishCue finishCue;

   public EatSounds() {
      super("eat_sounds", Category.ENTITY, "bell");
   }

   private String packFor(ItemStack food) {
      if (food.isOf(Items.field_8463) && this.differentGoldenApple.on()) {
         return this.goldenAppleSound.get();
      } else {
         return food.isOf(Items.field_8367) && this.differentEnchantedApple.on() ? this.enchantedAppleSound.get() : this.normalSound.get();
      }
   }

   @Override
   public void onDisable() {
      this.finishCue = null;
   }

   private static EatSounds active() {
      if (Wifi.modules() == null) {
         return null;
      }

      EatSounds module = Wifi.modules().get(EatSounds.class);
      return module != null && module.isEnabled() ? module : null;
   }

   public static void playBite(LivingEntity eater, ItemStack food, SoundEvent original, float volume, float pitch, boolean finishing) {
      EatSounds module = eater == mc.player ? active() : null;
      if (module == null) {
         eater.playSound(original, volume, pitch);
      } else {
         SoundEvent sound = switch (module.packFor(food)) {
            case "eat_wificraft" -> Sounds.own("eat.wificraft");
            case "eat_crunch" -> Sounds.own("eat.crunch");
            case "eat_magic" -> Sounds.own("eat.magic");
            case "eat_carrot" -> Sounds.own("eat.carrot");
            case "eat_cookie" -> Sounds.own("eat.cookie");
            case "eat_crisps" -> Sounds.own("eat.crisps");
            default -> original;
         };
         float gain = module.volume.f() / 100.0F;
         float pitchScale = module.pitch.f();
         Random random = eater.getRandom();
         if (module.randomizePitch.on()) {
            pitchScale *= (float)Math.pow(2.0, (random.nextFloat() - 0.5F) / 2.0F);
         }

         if (finishing) {
            float finishGain = sound == original ? gain : 0.0F;
            module.finishCue = finishGain == 1.0F && pitchScale == 1.0F
               ? null
               : new EatSounds.FinishCue(
                  eater.getUuid(),
                  original,
                  new Vec3d(eater.getX(), eater.getY(), eater.getZ()),
                  System.nanoTime(),
                  finishGain,
                  pitchScale
               );
         }

         float loudness = volume * gain;
         float adjustedPitch = MathHelper.clamp(pitch * pitchScale, 0.5F, 2.0F);
         if (loudness > 0.0F && !playBoosted(sound, eater.getSoundCategory(), loudness, adjustedPitch, random)) {
            eater.playSound(sound, loudness, adjustedPitch);
         }
      }
   }

   public static boolean handleFinishPacket(PlaySoundS2CPacket packet) {
      EatSounds module = active();
      EatSounds.FinishCue cue = module == null ? null : module.finishCue;
      SoundEvent sound = (SoundEvent)packet.getSound().comp_349();
      if (cue != null
         && mc.player != null
         && cue.player().equals(mc.player.getUuid())
         && cue.vanilla().equals(sound)
         && System.nanoTime() - cue.time() <= 500000000L) {
         double x = packet.getX();
         double y = packet.getY();
         double z = packet.getZ();
         if (cue.position().squaredDistanceTo(x, y, z) > 0.56 && mc.player.squaredDistanceTo(x, y, z) > 0.56) {
            return false;
         }

         module.finishCue = null;
         float volume = packet.getVolume() * cue.gain();
         float pitch = MathHelper.clamp(packet.getPitch() * cue.pitchScale(), 0.5F, 2.0F);
         if (volume > 0.0F && !playBoosted(sound, packet.getCategory(), volume, pitch, Random.create(packet.getSeed()))) {
            mc.world.playSound(mc.player, x, y, z, packet.getSound(), packet.getCategory(), volume, pitch, packet.getSeed());
         }

         return true;
      } else {
         return false;
      }
   }

   private static boolean playBoosted(SoundEvent event, SoundCategory category, float volume, float pitch, Random random) {
      if (volume <= 1.0F) {
         return false;
      }

      WeightedSoundSet set = mc.getSoundManager().get(Mc.uiSound(event, pitch, volume).getId());
      if (set != null && set.getWeight() != 0) {
         Sound clip = set.method_4887(random);
         if (clip != null && !clip.isStreamed()) {
            float channel = mc.options.getSoundVolume(category);
            return CustomSounds.playResource(
               clip.getLocation(), pitch * clip.getPitch().get(random), volume * clip.getVolume().get(random) * channel
            );
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Environment(EnvType.CLIENT)
   private record FinishCue(UUID player, SoundEvent vanilla, Vec3d position, long time, float gain, float pitchScale) {
   }
}
