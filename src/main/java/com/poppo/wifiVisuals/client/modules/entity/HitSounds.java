package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.FileSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.sound.SoundEvents;

@Environment(EnvType.CLIENT)
public class HitSounds extends Module {
   private static final Random RANDOM = new Random();
   private static final String[] POOL = new String[]{
      "mc_hit",
      "mc_crit",
      "bell",
      "bonk2",
      "bubble2",
      "crit",
      "thump",
      "get",
      "heavy",
      "magic",
      "pok",
      "tick",
      "ting",
      "ting2",
      "kalimba",
      "mbira",
      "celesta",
      "sparkle",
      "smite",
      "zeus",
      "halo",
      "slice",
      "ricochet",
      "scratch",
      "squeak",
      "snap",
      "glitch",
      "wub",
      "thunder",
      "reward",
      "powerup",
      "punch",
      "smack",
      "bonk",
      "bass",
      "boom",
      "clang",
      "blade",
      "ding",
      "plink",
      "glass",
      "hitmarker",
      "tap",
      "pop",
      "laser",
      "zap",
      "retro",
      "crystal",
      "bubble",
      "thock",
      "coin",
      "woodblock",
      "undertale"
   };
   private static final String FALLBACK = "kalimba";
   public final ModeSetting sound = this.add(new ModeSetting("sound", "kalimba", join(POOL, new String[]{"custom"})));
   public final FileSetting file = this.add(new FileSetting("file")).visibleIf(() -> this.sound.is("custom"));
   public final ModeSetting critMode = this.add(new ModeSetting("crit_mode", "higher", "same", "higher", "lower", "double", "other"));
   public final NumberSetting critShift = this.add(new NumberSetting("crit_shift", 5.0, 1.0, 12.0, 1.0))
      .visibleIf(() -> this.critMode.is("higher") || this.critMode.is("lower"));
   public final ModeSetting critSound = this.add(new ModeSetting("crit_sound", "sparkle", join(POOL, new String[]{"custom"})))
      .visibleIf(() -> this.critMode.is("other"));
   public final FileSetting critFile = this.add(new FileSetting("crit_file")).visibleIf(() -> this.critMode.is("other") && this.critSound.is("custom"));
   public final BoolSetting openFolder = this.add(new BoolSetting("open_folder", false));
   public final BoolSetting muteVanilla = this.add(new BoolSetting("mute_vanilla", true));
   public final BoolSetting muteHurt = this.add(new BoolSetting("mute_hurt", true));
   public final BoolSetting cancelSound = this.add(new BoolSetting("cancel_sound", true));
   public final NumberSetting volume = this.add(new NumberSetting("volume", 1.0, 0.0, 3.0, 0.05).section("wifi.section.details"));
   public final NumberSetting pitch = this.add(new NumberSetting("pitch", 1.0, 0.5, 2.0, 0.05));
   public final ModeSetting pitchMode = this.add(new ModeSetting("pitch_mode", "combo", "fixed", "random", "combo", "scale", "melody"));
   public final NumberSetting step = this.add(new NumberSetting("step", 1.0, 1.0, 4.0, 1.0)).visibleIf(() -> this.pitchMode.is("combo"));
   public final NumberSetting resetAfter = this.add(new NumberSetting("reset_after", 10.0, 3.0, 24.0, 1.0)).visibleIf(() -> this.pitchMode.is("combo"));
   public final BoolSetting restart = this.add(new BoolSetting("restart", true)).visibleIf(() -> this.pitchMode.is("combo"));
   public final BoolSetting perTarget = this.add(new BoolSetting("combo_per_target", true)).visibleIf(this::comboPitch);
   public final BoolSetting comboTimeout = this.add(new BoolSetting("combo_timeout", false)).visibleIf(this::comboPitch);
   public final NumberSetting comboReset = this.add(new NumberSetting("combo_reset", 3.0, 0.4, 10.0, 0.1).unit("s"))
      .visibleIf(() -> this.comboPitch() && this.comboTimeout.on());
   public final BoolSetting onlyLiving = this.add(new BoolSetting("only_living", true));
   public final BoolSetting onlyPlayers = this.add(new BoolSetting("only_players", false));
   private static final int[] SCALE = new int[]{0, 2, 4, 7, 9, 12, 14, 16, 19, 21, 24};
   private static final int[] MELODY = new int[]{0, 4, 7, 12, 11, 7, 9, 4, 5, 9, 12, 16, 14, 12, 7, 11};
   private static final long MUTE_WINDOW = 1200L;
   private int combo;
   private int comboTarget = Integer.MIN_VALUE;
   private long lastHit;
   private long lastAttack;
   private double lastX;
   private double lastY;
   private double lastZ;
   private int lastTargetId = Integer.MIN_VALUE;
   private final Random random = new Random();
   private String heardSound;
   private String heardFile;
   private String heardCrit;
   private static final long CONFIRM_WINDOW = 900L;
   private final ArrayDeque<HitSounds.Swing> waiting = new ArrayDeque();
   private HitSounds.Swing confirmedNow;
   private long serverSoundsAt;

   public HitSounds() {
      super("hit_sounds", Category.ENTITY, "bell");
   }

   private static String[] join(String[]... parts) {
      return (String[])Arrays.stream(parts).flatMap(Arrays::stream).toArray(String[]::new);
   }

   private boolean comboPitch() {
      return !this.pitchMode.is("fixed") && !this.pitchMode.is("random");
   }

   @Override
   public String suffix() {
      return this.sound.is("custom") ? this.file.modeName(this.file.get()) : this.sound.modeName(this.sound.get());
   }

   @Override
   public void onEnable() {
      this.refreshFiles();
      this.remember();
   }

   @Override
   public void onTick() {
      if (mc.player != null) {
         if (this.openFolder.on()) {
            this.openFolder.set(false);
            CustomSounds.openFolder();
         }

         if (mc.player.age % 10 == 0 || mc.currentScreen != null) {
            this.refreshFiles();
         }

         if (!this.waiting.isEmpty()) {
            this.confirmByHurt();
         }

         if (mc.currentScreen != null && this.heardSound != null) {
            if (!this.sound.get().equals(this.heardSound) || !this.file.get().equals(this.heardFile)) {
               this.playHit(this.pitch.f());
            } else if (!this.critKey().equals(this.heardCrit)) {
               this.playCrit(this.pitch.f());
            }
         }

         this.remember();
      }
   }

   private void remember() {
      this.heardSound = this.sound.get();
      this.heardFile = this.file.get();
      this.heardCrit = this.critKey();
   }

   private String critKey() {
      return this.critMode.get() + "|" + this.critShift.i() + "|" + this.critSound.get() + "|" + this.critFile.get();
   }

   private void refreshFiles() {
      List<String> files = CustomSounds.files();
      this.file.setFiles(files);
      this.critFile.setFiles(files);
   }

   private int nextCombo(Entity target, long now) {
      boolean newTarget = this.perTarget.on() && target.getId() != this.comboTarget;
      boolean dead = target instanceof LivingEntity l && (!l.isAlive() || l.getHealth() <= 0.0F);
      boolean paused = this.comboTimeout.on() && now - this.lastHit > this.comboReset.d() * 1000.0;
      if (!this.perTarget.on() && !this.comboTimeout.on() && now - this.lastHit > 3000L) {
         paused = true;
      }

      this.combo = !newTarget && !paused && this.combo != 0 ? this.combo + 1 : 1;
      this.comboTarget = dead ? Integer.MIN_VALUE : target.getId();
      this.lastHit = now;
      return this.combo;
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   @Override
   public void onAttack(Entity target) {
      if (!this.onlyLiving.on() || target instanceof LivingEntity) {
         if (!this.onlyPlayers.on() || target instanceof PlayerEntity) {
            long now = System.currentTimeMillis();
            this.lastAttack = now;
            this.lastTargetId = target.getId();
            this.lastX = target.getX();
            this.lastY = target.getY() + target.getHeight() * 0.5;
            this.lastZ = target.getZ();
            boolean crit = Combat.lastWasCrit();
            if (this.cancelSound.on() && !Stage.previewing()) {
               HitSounds.Swing w = new HitSounds.Swing();
               w.target = target;
               w.crit = crit;
               w.at = now;
               w.hurtBefore = target instanceof LivingEntity l ? l.hurtTime : 0;
               this.waiting.addLast(w);

               while (this.waiting.size() > 8) {
                  this.waiting.removeFirst();
               }
            } else {
               this.hitSound(target, crit, now);
            }
         }
      }
   }

   private HitSounds.Swing oldestWaiting(long now) {
      while (!this.waiting.isEmpty() && now - ((HitSounds.Swing)this.waiting.peekFirst()).at > 900L) {
         this.waiting.removeFirst();
      }

      return (HitSounds.Swing)this.waiting.peekFirst();
   }

   private void confirm(HitSounds.Swing w) {
      if (!w.confirmed) {
         w.confirmed = true;
         this.waiting.remove(w);
         this.confirmedNow = w;
         Shapes.later(0.0F, () -> {
            if (this.confirmedNow == w) {
               this.confirmedNow = null;
            }

            this.hitSound(w.target, w.attackHeard ? w.critHeard : w.crit, System.currentTimeMillis());
         });
      }
   }

   private void confirmByHurt() {
      long now = System.currentTimeMillis();
      this.oldestWaiting(now);
      if (now - this.serverSoundsAt >= 30000L) {
         for (HitSounds.Swing w : (HitSounds.Swing[])this.waiting.toArray(new HitSounds.Swing[0])) {
            if (w.target instanceof LivingEntity l && l.hurtTime >= 9 && (w.hurtBefore == 0 || l.hurtTime > w.hurtBefore)) {
               this.confirm(w);
            }
         }
      }
   }

   private void hitSound(Entity target, boolean crit, long now) {
      int n = this.nextCombo(target, now) - 1;
      float base = this.pitch.f();

      float p = switch ((String)this.pitchMode.get()) {
         case "combo" -> {
            int hits = Math.max(1, this.resetAfter.i());
            int at = this.restart.on() ? n % hits : Math.min(n, hits - 1);
            yield Math.max(0.5F, Math.min(2.0F, base * (float)Math.pow(2.0, at * this.step.f() / 12.0)));
         }
         case "scale" -> Sounds.semitones(base, SCALE[n % SCALE.length]);
         case "melody" -> Sounds.semitones(base, MELODY[n % MELODY.length]);
         case "random" -> base * (0.94F + this.random.nextFloat() * 0.12F);
         default -> base;
      };
      if (crit) {
         this.playCrit(p);
      } else {
         this.playHit(p);
      }
   }

   private void playKey(String key, float p, float vol) {
      if (key.startsWith("mc_")) {
         boolean crit = key.equals("mc_crit");
         int variant = 1 + RANDOM.nextInt(crit ? 3 : 6);
         Identifier file = Identifier.ofVanilla("sounds/entity/player/attack/" + (crit ? "crit" : "strong") + variant + ".ogg");
         if (!CustomSounds.playResource(file, p, vol)) {
            Sounds.play(crit ? SoundEvents.field_15016 : SoundEvents.field_14840, p, Math.min(1.0F, vol));
         }
      } else {
         Sounds.playLoud("hit." + key, p, vol);
      }
   }

   private void playHit(float p) {
      float vol = this.volume.f();
      if (this.sound.is("custom")) {
         if (!CustomSounds.play(this.file.get(), p, vol)) {
            this.playKey("kalimba", p, vol);
         }
      } else {
         this.playKey(this.sound.get(), p, vol);
      }
   }

   private void playCrit(float p) {
      float shift = (float)Math.pow(2.0, this.critShift.d() / 12.0);
      switch ((String)this.critMode.get()) {
         case "higher":
            this.playHit(Math.min(2.0F, p * shift));
            break;
         case "lower":
            this.playHit(Math.max(0.5F, p / shift));
            break;
         case "double":
            this.playHit(p);
            float second = Math.min(2.0F, p * 1.4983F);
            Shapes.later(0.075F, () -> this.playHit(second));
            break;
         case "other":
            float vol = this.volume.f();
            if (this.critSound.is("custom")) {
               if (!CustomSounds.play(this.critFile.get(), p, vol)) {
                  this.playHit(p);
               }
            } else {
               this.playKey(this.critSound.get(), p, vol);
            }
            break;
         default:
            this.playHit(p);
      }
   }

   public static boolean mutes(SoundInstance sound) {
      if (Sounds.playingOwn()) {
         return false;
      }

      Identifier id = sound.getId();
      if (id != null && id.getNamespace().equals("minecraft")) {
         String path = id.getPath();
         boolean attack = path.startsWith("entity.player.attack.");
         boolean hurt = path.startsWith("entity.") && (path.endsWith(".hurt") || path.contains(".hurt_"));
         if (!attack && !hurt) {
            return false;
         }

         HitSounds m = Wifi.modules() == null ? null : Wifi.modules().get(HitSounds.class);
         if (m == null || !m.isEnabled() || mc.player == null) {
            return false;
         }

         if (System.currentTimeMillis() - m.lastAttack > 1200L) {
            return false;
         }

         if (attack) {
            boolean mine = sound.isRelative()
               || near(sound, mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ(), 4.0);
            if (mine && m.cancelSound.on()) {
               long now = System.currentTimeMillis();
               m.serverSoundsAt = now;
               if (path.equals("entity.player.attack.nodamage")) {
                  HitSounds.Swing w = m.oldestWaiting(now);
                  if (w != null) {
                     m.waiting.remove(w);
                  }

                  return false;
               }

               boolean landed = path.equals("entity.player.attack.strong")
                  || path.equals("entity.player.attack.weak")
                  || path.equals("entity.player.attack.crit")
                  || path.equals("entity.player.attack.sweep");
               HitSounds.Swing w = !landed ? null : (m.confirmedNow != null ? m.confirmedNow : m.oldestWaiting(now));
               if (w != null) {
                  w.attackHeard = true;
                  if (path.equals("entity.player.attack.crit")) {
                     w.critHeard = true;
                  }

                  m.confirm(w);
               }
            }

            return m.muteVanilla.on() && mine;
         } else {
            if (!m.muteHurt.on()) {
               return false;
            }

            if (near(sound, mc.player.getX(), mc.player.getY() + 0.9, mc.player.getZ(), 1.1)) {
               return false;
            }

            Entity target = mc.world == null ? null : mc.world.getEntityById(m.lastTargetId);
            return near(sound, m.lastX, m.lastY, m.lastZ, 3.5)
               ? true
               : target != null && near(sound, target.getX(), target.getY() + target.getHeight() * 0.5, target.getZ(), 3.0);
         }
      } else {
         return false;
      }
   }

   private static boolean near(SoundInstance s, double x, double y, double z, double r) {
      double dx = s.getX() - x;
      double dy = s.getY() - y;
      double dz = s.getZ() - z;
      return dx * dx + dy * dy + dz * dz < r * r;
   }

   @Environment(EnvType.CLIENT)
   private static final class Swing {
      Entity target;
      boolean crit;
      boolean critHeard;
      boolean attackHeard;
      long at;
      int hurtBefore;
      boolean confirmed;
   }
}
