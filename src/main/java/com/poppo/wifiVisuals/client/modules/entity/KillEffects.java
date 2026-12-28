package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.KillSoundSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.CustomSounds;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.gui.OptionPreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class KillEffects extends Module implements OptionPreview {
   public final ModeSetting trigger = this.add(new ModeSetting("trigger", "auto", KillWatch.TRIGGERS));
   public final ModeSetting effect = this.add(
      new ModeSetting(
         "effect",
         "pixelate",
         "random",
         "ascension",
         "orbital",
         "reaper",
         "crater",
         "tornado",
         "pixelate",
         "pixel_burst",
         "midas",
         "angel",
         "angel_2",
         "crystal",
         "ice",
         "assassin",
         "anvil",
         "coffin",
         "dismember",
         "slash",
         "lightning",
         "mini_lightning",
         "multi_lightning",
         "smite",
         "soul",
         "black_hole",
         "disintegrate",
         "shatter",
         "meteor",
         "sakura",
         "frost",
         "rune",
         "shark",
         "ufo",
         "kraken",
         "rocket",
         "flytrap",
         "ninja_frog",
         "mimic",
         "glacial_geyser",
         "amethyst_bloom",
         "grave_golem",
         "ragdoll",
         "ko",
         "blood_splash",
         "fallen_angel",
         "phoenix",
         "spirit_dragon",
         "butterflies",
         "heaven_gate",
         "constellation",
         "time_stop",
         "trex",
         "fire_dragon",
         "train",
         "gift"
      ) {
         @Override
         protected String sanitize(String mode) {
            return super.sanitize("eruption".equals(mode) ? "crater" : mode);
         }
      }
   );
   public final ModeSetting targets = this.add(new ModeSetting("targets", "all", "players", "all"));
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.0, 0.05));
   public final KillSoundSetting sound = this.add(new KillSoundSetting());
   public final NumberSetting volume = this.add(new NumberSetting("volume", 1.0, 0.0, 2.5, 0.05));
   public final BoolSetting flash = this.add(new BoolSetting("flash", true).section("wifi.section.scene"));
   public final NumberSetting shake = this.add(new NumberSetting("shake", 1.0, 0.0, 2.0, 0.05));
   public final BoolSetting impact = this.add(new BoolSetting("impact", true));
   private static final String[] EFFECTS = new String[]{
      "ascension",
      "orbital",
      "reaper",
      "crater",
      "tornado",
      "pixelate",
      "pixel_burst",
      "midas",
      "angel",
      "angel_2",
      "crystal",
      "ice",
      "assassin",
      "anvil",
      "coffin",
      "dismember",
      "slash",
      "lightning",
      "mini_lightning",
      "multi_lightning",
      "smite",
      "soul",
      "black_hole",
      "disintegrate",
      "shatter",
      "meteor",
      "sakura",
      "frost",
      "rune",
      "shark",
      "ufo",
      "kraken",
      "rocket",
      "flytrap",
      "ninja_frog",
      "mimic",
      "glacial_geyser",
      "amethyst_bloom",
      "grave_golem",
      "ragdoll",
      "ko",
      "blood_splash",
      "fallen_angel",
      "phoenix",
      "spirit_dragon",
      "butterflies",
      "heaven_gate",
      "constellation",
      "time_stop",
         "trex",
         "fire_dragon",
         "train",
         "gift"
   };
   private static final Set<String> VOXEL = Set.of(
      new String[]{
         "pixelate",
         "pixel_burst",
         "midas",
         "anvil",
         "crystal",
         "ice",
         "assassin",
         "coffin",
         "dismember",
         "smite",
         "slash",
         "soul",
         "disintegrate",
         "multi_lightning",
         "black_hole",
         "meteor",
         "angel",
         "angel_2",
         "sakura",
         "rune",
         "shatter",
         "frost",
         "shark",
         "ufo",
         "kraken",
         "rocket",
         "flytrap",
         "ninja_frog",
         "mimic",
         "ascension",
         "orbital",
         "reaper",
         "crater",
         "tornado",
         "glacial_geyser",
         "amethyst_bloom",
         "grave_golem",
         "ragdoll",
         "ko",
         "blood_splash",
         "fallen_angel",
         "phoenix",
         "spirit_dragon",
         "butterflies",
         "heaven_gate",
         "constellation",
         "time_stop",
         "trex",
         "fire_dragon",
         "train",
         "gift"
      }
   );
   private static final Map<Integer, KillEffects.Hidden> HIDDEN = new HashMap();
   private final KillWatch watch = new KillWatch(this);
   private final Map<Integer, KillEffects.Shown> shown = new HashMap();
   private static final long SHOWN_FOR = 10000L;
   private static final long SAME_KILL = 1500L;
   private final Random random = new Random();
   private double flashStart = -100.0;
   private int flashColor = -1;

   public KillEffects() {
      super("kill_effects", Category.ENTITY, "ghost");
   }

   @Override
   public String suffix() {
      return this.effect.modeName(this.effect.get());
   }

   @Override
   public boolean previews(ModeSetting setting) {
      return setting == this.trigger;
   }

   @Override
   public void drawOption(DrawContext ctx, ModeSetting setting, String mode, float x, float y, float w, float h) {
      float t = (float)Math.max(0, setting.modes.indexOf(mode)) / (setting.modes.size() - 1);
      Ui.gradV(ctx, x, y, w, h, 7.0F, Colors.withAlpha(Theme.accent(t), 0.22F), Colors.withAlpha(922396, 0.95F));

      String icon = switch (mode) {
         case "confirmed" -> "shield";
         case "my_hit" -> "sword";
         case "kill_message" -> "chat";
         case "any_death" -> "ghost";
         default -> "star";
      };
      List<String> lines = Ui.wrap(Fonts.REGULAR, Lang.get("wifi.module.kill_effects.trigger." + mode), 5.5F, w - 16.0F);
      float line = 7.5F;
      float top = y + (h - 14.0F - 7.0F - lines.size() * line) / 2.0F;
      Ui.icon(ctx, icon, x + w / 2.0F - 7.0F, top, 14.0F, Colors.withAlpha(-1, 0.85F));

      for (int i = 0; i < lines.size(); i++) {
         Ui.textCenter(ctx, Fonts.REGULAR, (String)lines.get(i), x + w / 2.0F, top + 21.0F + (i + 0.5F) * line, 5.5F, Colors.withAlpha(-1, 0.8F));
      }
   }

   @Override
   public void onDisable() {
      this.watch.clear();
      this.shown.clear();
   }

   private boolean alreadyShown(Entity e) {
      KillEffects.Shown before = (KillEffects.Shown)this.shown.get(e.getId());
      if (before == null) {
         return false;
      }

      long since = System.currentTimeMillis() - before.at;
      return since < 1500L || since < 10000L && before.body == e && !before.back;
   }

   @Override
   public Play preview() {
      return Plays.kill(this::preview);
   }

   public void preview(LivingEntity e) {
      KillEffects.Victim v = new KillEffects.Victim();
      v.entity = e;
      remember(v, e);
      this.shown.remove(e.getId());
      this.kill(v, false);
   }

   public static boolean hides(Entity e) {
      if (HIDDEN.isEmpty()) {
         return false;
      }

      KillEffects.Hidden h = (KillEffects.Hidden)HIDDEN.get(e.getId());
      if (h != null && h.body == e) {
         double now = Scene.now();
         if (now > h.until) {
            HIDDEN.remove(e.getId());
            return false;
         } else {
            return !(e instanceof LivingEntity living && living.isAlive() && !(now < h.anyway));
         }
      } else {
         return false;
      }
   }

   private int col(float t) {
      return this.color.followsTheme() ? Theme.accent(t) : this.color.color();
   }

   boolean wanted(Entity e) {
      return e instanceof LivingEntity && e != mc.player ? this.targets.is("all") || e instanceof PlayerEntity : false;
   }

   static KillEffects active() {
      KillEffects k = Wifi.modules() == null ? null : Wifi.modules().get(KillEffects.class);
      return k != null && k.isEnabled() ? k : null;
   }

   public static void serverDeath(LivingEntity victim, DamageSource source) {
      KillWatch.serverDeath(victim, source);
   }

   public static void diedStatus(LivingEntity e) {
      KillEffects k = active();
      if (k != null) {
         k.watch.died(e);
      }
   }

   public static void hurt(LivingEntity e, DamageSource source) {
      KillEffects k = active();
      if (k != null && source != null && mc.isOnThread()) {
         k.watch.hurt(e, source);
      }
   }

   public static void onServerMessage(Text message) {
      KillEffects k = active();
      if (k != null) {
         k.watch.message(message);
      }
   }

   @Override
   public void onAttack(Entity target) {
      this.watch.hit(target);
   }

   @Override
   public void onTick() {
      this.watch.tick();
      long now = System.currentTimeMillis();
      Iterator<KillEffects.Shown> it = this.shown.values().iterator();

      while (it.hasNext()) {
         KillEffects.Shown s = (KillEffects.Shown)it.next();
         if (now - s.at > 10000L) {
            it.remove();
         } else if (now - s.at > 1500L && s.body instanceof LivingEntity living && living.isAlive()) {
            s.back = true;
         }
      }
   }

   void newWorld() {
      this.shown.clear();
      HIDDEN.clear();
   }

   private static void remember(KillEffects.Victim v, Entity e) {
      v.pos = new Vec3d(e.getX(), e.getY(), e.getZ());
      v.height = e.getHeight();
      v.width = e.getWidth();
      v.name = e instanceof PlayerEntity p ? p.getName().getString() : e.getDisplayName().getString();
   }

   void died(LivingEntity e, Vec3d at, boolean mine) {
      KillEffects.Victim v = new KillEffects.Victim();
      v.entity = e;
      remember(v, e);
      Vec3d now = v.pos;
      v.pos = at;
      boolean moved = now.squaredDistanceTo(at) > 0.01;
      if (moved) {
         e.setPos(at.x, at.y, at.z);
      }

      try {
         this.kill(v, mine);
      } finally {
         if (moved) {
            e.setPos(now.x, now.y, now.z);
         }
      }
   }

   private void kill(KillEffects.Victim v, boolean mine) {
      if (v.entity != null) {
         if (this.alreadyShown(v.entity)) {
            return;
         }

         this.shown.put(v.entity.getId(), new KillEffects.Shown(v.entity, System.currentTimeMillis()));
      }

      String fx = this.effect.is("random") ? EFFECTS[this.random.nextInt(EFFECTS.length)] : this.effect.get();
      String selectedSound = this.sound.availableChoice();
      boolean autoSound = selectedSound.equals("auto");
      float s = this.size.f();
      Vec3d p = v.pos;
      float h = Math.max(0.5F, v.height);
      float w = Math.max(0.3F, v.width);
      PlayerEntity me = Stage.self();
      Vec3d toPlayer = me != null ? me.getEyePos().subtract(p.add(0.0, h * 0.5, 0.0)).normalize() : new Vec3d(0.0, 0.0, 1.0);
      if (VOXEL.contains(fx)) {
         if (v.entity instanceof LivingEntity living) {
            boolean fullbright = fx.equals("dismember") || fx.equals("slash") || fx.equals("smite");
            Voxels.Body body = Voxels.capture(living, 1.0F, this.col(0.0F), fullbright);
            double hidden = fx.equals("meteor") ? 7.4F : 6.0;
            HIDDEN.put(living.getId(), new KillEffects.Hidden(living, Scene.now() + hidden, Scene.now() + 0.15));
            if (body.limbs != null) {
               w = Math.max(w, body.reach * 1.45F);
            }

            KillVoxels.Kill k = new KillVoxels.Kill(body, p, h, w, toPlayer, v.name, s, this.col(0.0F), this.col(0.5F), this.shake.f(), this.volume.f());

            KillExtras.note(k, fx);
            KillExtras.add(
               switch (fx) {
                  case "pixelate", "pixel_burst" -> new KillPixels(k, KillPlayerSkin.of(body, living), fx.equals("pixel_burst"));
                  case "midas" -> new KillGold(k, KillPlayerSkin.of(body, living));
                  case "anvil" -> new KillVoxels.Anvil(k);
                  case "crystal" -> new KillCrystal(k, KillPlayerSkin.of(body, living));
                  case "assassin" -> new KillShowcase.Assassin(k, KillPlayerSkin.of(body, living));
                  case "coffin" -> new KillCoffin(k, KillPlayerSkin.of(body, living));
                  case "dismember" -> new KillStrikes.Dismember(k);
                  case "smite" -> new KillSmite.Smite(k);
                  case "slash" -> new KillScenes.Cleave(k);
                  case "multi_lightning" -> new KillScenes.Barrage(
                     k, this.color.followsTheme() ? -9262337 : this.col(0.0F), autoSound ? this.volume.f() : 0.0F, KillPlayerSkin.of(body, living)
                  );
                  case "black_hole" -> new KillScenes.BlackHole(k, KillPlayerSkin.of(body, living));
                  case "soul" -> new KillSpirit.Soul(k, KillPlayerSkin.of(body, living), this.color.followsTheme() ? -8658716 : this.col(0.0F));
                  case "disintegrate" -> new KillSpirit.Disintegrate(k, KillPlayerSkin.of(body, living), this.col(0.0F));
                  case "meteor" -> new KillScenes.Meteor(k, KillPlayerSkin.of(body, living));
                  case "angel" -> new KillShowcase.Seraph(k);
                  case "angel_2" -> new KillAngel2(k, this.impact.on());
                  case "sakura" -> new KillSakura(k, KillPlayerSkin.of(body, living));
                  case "ice", "shatter", "frost" -> this.cold(fx, body.origin, body.height, w, s, new KillVictim(body, KillPlayerSkin.of(body, living)));
                  case "shark" -> new KillCreatures.Shark(k, KillPlayerSkin.of(body, living));
                  case "ufo" -> new KillCreatures.Ufo(k);
                  case "kraken" -> new KillCreatures.Kraken(k, KillPlayerSkin.of(body, living));
                  case "rocket" -> new KillCreatures.Rocket(k, KillPlayerSkin.of(body, living));
                  case "flytrap" -> new KillCreatures.Flytrap(k, KillPlayerSkin.of(body, living));
                  case "ninja_frog" -> new KillCreatures.NinjaFrog(k, KillPlayerSkin.of(body, living));
                  case "mimic" -> new KillCreatures.Mimic(k, KillPlayerSkin.of(body, living));
                  case "rune" -> {
                     int main = this.color.followsTheme() ? -15811 : this.col(0.0F);
                     int light = this.color.followsTheme() ? -3912 : Colors.mixWhite(this.col(0.5F), 0.6F);
                     yield new KillScenes.Rune(k, main, light, KillPlayerSkin.of(body, living));
                  }
                  case "ascension" -> new KillAscension(
                     k, body.skin != null ? body.skin : Mc.skinTexture(living), body.skin != null ? body.slim : Mc.slimSkin(living)
                  );
                  case "orbital" -> {
                     KillPlayerSkin skin = KillPlayerSkin.of(body, living);
                     yield this.color.followsTheme()
                        ? new KillFinales.Orbital(k, -11347457, -50630, skin)
                        : new KillFinales.Orbital(k, this.col(0.0F), Colors.mixWhite(this.col(0.5F), 0.3F), skin);
                  }
                  case "reaper" -> new KillFinales.Reaper(k, this.color.followsTheme() ? -9440257 : this.col(0.0F), KillPlayerSkin.of(body, living));
                  case "crater" -> new KillCrater(k, this.impact.on());
                  case "tornado" -> new KillStormTornado(k, KillPlayerSkin.of(body, living));
                  case "glacial_geyser", "amethyst_bloom", "grave_golem" -> {
                     KillRelics.Kind kind = relic(fx);
                     yield new KillRelics(k, KillPlayerSkin.of(body, living), kind, this.color.followsTheme() ? kind.accent : this.col(0.0F));
                  }
                  case "ragdoll", "ko", "blood_splash" -> {
                     KillFinishes.Kind kind = finish(fx);
                     yield new KillFinishes(k, KillPlayerSkin.of(body, living), kind, this.color.followsTheme() ? kind.accent : this.col(0.0F), autoSound);
                  }
                  case "fallen_angel" -> new KillFallenAngel(k, KillPlayerSkin.of(body, living));
                  case "phoenix" -> new KillPhoenix(k, KillPlayerSkin.of(body, living));
                  case "spirit_dragon" -> new KillSpiritDragon(k, KillPlayerSkin.of(body, living));
                  case "butterflies" -> new KillButterflies(k, KillPlayerSkin.of(body, living));
                  case "heaven_gate" -> new KillHeavenGate(k, KillPlayerSkin.of(body, living));
                  case "constellation" -> new KillConstellation(k, KillPlayerSkin.of(body, living));
                  case "time_stop" -> new KillTimeStop(k, KillPlayerSkin.of(body, living));
                  default -> new KillPixels(k, KillPlayerSkin.of(body, living), false);
               }
            );
         } else if (!fx.equals("ice") && !fx.equals("shatter") && !fx.equals("frost")) {
            fx = "disintegrate";
         }
      }
      float big = switch (fx) {
         case "lightning" -> this.lightning(p, h, s);
         case "mini_lightning" -> {
            Shapes.add(new KillStrikes.MiniStorm(p, h, s, this.shake.f(), autoSound ? this.volume.f() : 0.0F));
            yield 0.2F;
         }
         case "soul" -> v.entity instanceof LivingEntity ? 0.3F : this.soul(p, h, s);
         case "disintegrate" -> v.entity instanceof LivingEntity ? 0.3F : this.disintegrate(p, h, w, toPlayer, s);
         case "ice", "shatter", "frost" -> {
            if (!(v.entity instanceof LivingEntity)) {
               Shapes.add(this.cold(fx, p, h, w, s, null));
            }

            yield 0.0F;
         }
         case "pixelate" -> 0.3F;
         case "pixel_burst" -> 0.7F;
         case "midas" -> 0.35F;
         case "coffin" -> 0.15F;
         case "dismember" -> 0.2F;
         case "smite" -> 0.25F;
         case "angel" -> 0.2F;
         case "sakura" -> 0.15F;
         case "slash" -> 0.45F;
         case "anvil", "crystal", "assassin", "black_hole", "meteor", "rune", "multi_lightning", "shark", "ufo", "kraken", "rocket", "flytrap", "ninja_frog", "mimic", "ascension", "orbital", "reaper", "crater", "tornado", "angel_2", "glacial_geyser", "amethyst_bloom", "grave_golem", "ragdoll", "ko", "blood_splash", "fallen_angel", "phoenix", "spirit_dragon", "butterflies", "heaven_gate", "constellation", "time_stop" -> 0.0F;
         default -> 0.3F;
      };
      if (this.impact.on() && p != null && !fx.equals("crater") && !fx.equals("angel_2")) {
         KillShowcase.impact(p, h, s, this.col(0.0F), fx.equals("angel"));
      }

      this.playSound(fx, selectedSound, this.volume.f(), Shapes::later, false);
      boolean preview = Stage.previewing();
      if (mine || preview) {
         if (this.shake.f() > 0.0F && big > 0.3F) {
            CameraFx.shake(big * this.shake.f());
         }

         if (!preview) {
            this.flashStart = Frame.time();
            this.flashColor = fx.equals("angel_2") && this.color.followsTheme() ? -2756865 : this.col(0.0F);
         }
      }
   }

   private static KillRelics.Kind relic(String mode) {
      return switch (mode) {
         case "glacial_geyser" -> KillRelics.Kind.GEYSER;
         case "amethyst_bloom" -> KillRelics.Kind.BLOOM;
         case "grave_golem" -> KillRelics.Kind.GOLEM;
         default -> throw new IllegalArgumentException("Unknown relic effect: " + mode);
      };
   }

   private static KillFinishes.Kind finish(String mode) {
      return switch (mode) {
         case "ragdoll" -> KillFinishes.Kind.RAGDOLL;
         case "ko" -> KillFinishes.Kind.KO;
         case "blood_splash" -> KillFinishes.Kind.CRIMSON;
         default -> throw new IllegalArgumentException("Unknown finish: " + mode);
      };
   }

   public void previewSound(String choice, BiConsumer<Float, Runnable> later) {
      String fx = this.effect.is("random") ? EFFECTS[this.random.nextInt(EFFECTS.length)] : this.effect.get();
      this.playSound(fx, choice, this.volume.f() * 0.6F, later, true);
   }

   private void playSound(String fx, String choice, float vol, BiConsumer<Float, Runnable> later, boolean sample) {
      choice = KillExtras.sound(choice, fx);
      if (!choice.equals("none") && !(vol <= 0.0F)) {
         String file = KillSoundSetting.fileName(choice);
         if (file != null) {
            if (CustomSounds.play(file, 1.0F, vol)) {
               return;
            }
         } else if (!choice.equals("auto")) {
            Sounds.playLoud("kill." + choice, 1.0F, vol);
            return;
         }

         switch (fx) {
            case "glacial_geyser":
            case "amethyst_bloom":
            case "grave_golem":
               relic(fx).play(vol, later);
               break;
            case "fallen_angel":
               KillFallenAngel.sounds(vol, later);
               break;
            case "phoenix":
               KillPhoenix.sounds(vol, later);
               break;
            case "spirit_dragon":
               KillSpiritDragon.sounds(vol, later);
               break;
            case "butterflies":
               KillButterflies.sounds(vol, later);
               break;
            case "heaven_gate":
               KillHeavenGate.sounds(vol, later);
               break;
            case "constellation":
               KillConstellation.sounds(vol, later);
               break;
            case "time_stop":
               KillTimeStop.sounds(vol, later);
               break;
            case "crater":
               Sounds.play(Sounds.vanilla("block.deepslate.break"), 0.8F, vol * 0.75F);
               later.accept(0.34F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.generic.explode"), 0.7F, vol);
                  Sounds.play(Sounds.vanilla("block.basalt.break"), 0.65F, vol);
               });
               later.accept(1.17F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.generic.big_fall"), 0.65F, vol * 0.85F);
                  Sounds.play(Sounds.vanilla("block.lava.extinguish"), 0.8F, vol * 0.75F);
               });
               break;
            case "ascension":
               later.accept(0.31F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.generic.big_fall"), 0.76F, vol * 0.72F));
               later.accept(0.34F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("particle.soul_escape"), 0.82F, vol * 0.75F);
                  Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 0.78F, vol * 0.6F);
               });
               later.accept(0.62F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.6F, vol * 0.38F);
                  Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.2F, vol * 0.59F);
               });
               later.accept(1.51F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.39F, vol * 0.59F);
                  Sounds.playLoud("kill.shine", 1.11F, vol * 0.57F);
               });
               break;
            case "orbital":
               float[] beeps = new float[]{0.0F, 0.3F, 0.52F, 0.68F, 0.8F, 0.88F, 0.94F};

               for (int q = 0; q < beeps.length; q++) {
                  float pitch = 1.5F + q * 0.08F;
                  later.accept(beeps[q], (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.bit"), pitch, vol * 0.55F));
               }

               later.accept(0.1F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.respawn_anchor.charge"), 1.3F, vol * 0.6F));
               later.accept(0.45F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.activate"), 2.0F, vol * 0.6F));
               float strike = 1.0F;
               float hold = 1.3F;
               later.accept(strike - 0.02F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.warden.sonic_boom"), 0.8F, vol);
                  Sounds.playLoud("kill.laser", 0.7F, vol * 0.8F);
                  Sounds.playLoud("kill.boom", 0.85F, vol);
                  Sounds.play(Sounds.vanilla("entity.generic.explode"), 0.7F, vol * 0.8F);
               });
               later.accept(strike + 0.25F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.ambient"), 1.6F, vol));
               later.accept(2.1F, (Runnable)() -> Sounds.playLoud("kill.glitch", 1.55F, vol * 0.72F));
               later.accept(strike + hold, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.deactivate"), 1.4F, vol * 0.8F));
               later.accept(strike + hold + 0.3F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.fire.extinguish"), 0.7F, vol * 0.7F));
               break;
            case "reaper":
               Sounds.play(Sounds.vanilla("entity.warden.emerge"), 1.25F, vol * 0.8F);
               Sounds.play(Sounds.vanilla("particle.soul_escape"), 0.7F, vol);
               later.accept(0.75F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.evoker.prepare_summon"), 0.8F, vol * 0.8F));
               later.accept(1.5F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.player.attack.sweep"), 0.6F, vol));
               later.accept(1.63F, (Runnable)() -> {
                  Sounds.playLoud("kill.slash", 0.8F, vol);
                  Sounds.playLoud("hit.blade", 0.7F, vol * 0.8F);
               });
               later.accept(2.0F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("particle.soul_escape"), 1.2F, vol);
                  Sounds.play(Sounds.vanilla("entity.vex.charge"), 0.6F, vol * 0.7F);
               });
               later.accept(3.4F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.evoker.celebrate"), 0.65F, vol));
               later.accept(3.95F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.warden.dig"), 1.2F, vol * 0.8F));
               break;
            case "tornado":
               Sounds.play(Sounds.vanilla("entity.breeze.idle_air"), 0.91F, vol * 0.68F);
               later.accept(0.43F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.breeze.whirl"), 0.82F, vol);
                  Sounds.play(Sounds.vanilla("block.gravel.break"), 0.96F, vol * 0.34F);
               });
               later.accept(2.04F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.wind_charge.wind_burst"), 1.05F, vol);
                  Sounds.play(Sounds.vanilla("item.trident.riptide_1"), 1.17F, vol * 0.61F);
               });
               break;
            case "mini_lightning":
            case "multi_lightning":
               if (sample) {
                  int count = fx.equals("mini_lightning") ? 5 : 6;

                  for (int i = 0; i < count; i++) {
                     float pitch = 1.42F - i * 0.11F;
                     float gain = 0.53F + i * 0.085F;
                     later.accept(0.1F + i * 0.2F, (Runnable)() -> Sounds.playLoud("kill.thunder", pitch, vol * gain));
                  }
               }
               break;
            case "smite":
               Sounds.playLoud("kill.smite", 1.0F, vol);
               break;
            case "lightning":
               Sounds.playLoud("hit.zap", 0.6F, vol * 0.35F);
               later.accept(0.16000001F, (Runnable)() -> Sounds.playLoud("kill.thunder", 0.86F, vol));
               later.accept(0.46F, (Runnable)() -> Sounds.playLoud("kill.thunder", 0.73F, vol * 0.57F));
               later.accept(0.93F, (Runnable)() -> Sounds.playLoud("hit.zap", 0.82F, vol * 0.65F));
               break;
            case "soul":
               Sounds.playLoud("kill.ascend", 1.0F, vol);
               break;
            case "angel":
               Sounds.playLoud("kill.seraph", 1.0F, vol);
               break;
            case "angel_2":
               Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 0.82F, vol * 0.82F);
               later.accept(0.64F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.48F, vol * 0.48F);
                  Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.34F, vol * 0.68F);
               });
               later.accept(1.84F, (Runnable)() -> Sounds.play(Sounds.vanilla("item.trident.riptide_3"), 1.36F, vol * 0.72F));
               later.accept(2.22F, (Runnable)() -> {
                  Sounds.playLoud("kill.shine", 1.24F, vol * 0.62F);
                  Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.64F, vol * 0.7F);
               });
               break;
            case "crystal":
               Sounds.playLoud("kill.crystal", 1.0F, vol);
               later.accept(1.36F, (Runnable)() -> Sounds.playLoud("kill.shatter", 1.13F, vol * 0.83F));
               break;
            case "ice":
               later.accept(0.46F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.glass.place"), 0.68F, vol));
               break;
            case "ragdoll":
               later.accept(KillFinishes.Kind.RAGDOLL.strike, (Runnable)() -> Sounds.playLoud("hit.punch", 0.87F, vol * 0.74F));
               if (sample) {
                  later.accept(0.62F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.generic.big_fall"), 0.82F, vol));
               }
               break;
            case "ko":
               later.accept(KillFinishes.Kind.KO.strike, (Runnable)() -> Sounds.playLoud("kill.ko", 1.0F, vol));
               break;
            case "blood_splash":
               later.accept(KillFinishes.Kind.CRIMSON.strike, (Runnable)() -> {
                  Sounds.playLoud("kill.slash", 0.91F, vol);
                  Sounds.play(Sounds.vanilla("block.slime_block.break"), 0.63F, vol * 0.71F);
               });
               break;
            case "assassin":
               Sounds.playLoud("kill.assassin", 1.0F, vol);
               break;
            case "black_hole":
               Sounds.playLoud("kill.void", 1.0F, vol);
               later.accept(2.72F, (Runnable)() -> Sounds.playLoud("kill.bassdrop", 1.0F, vol));
               break;
            case "disintegrate":
               Sounds.playLoud("kill.void", 1.25F, vol);
               break;
            case "shatter":
               Sounds.play(Sounds.vanilla("block.glass.place"), 0.64F, vol * 0.64F);
               later.accept(1.53F, (Runnable)() -> Sounds.playLoud("kill.shatter", 0.86F, vol));
               break;
            case "meteor":
               Sounds.play(Sounds.vanilla("entity.blaze.shoot"), 0.55F, vol * 0.7F);
               later.accept(0.94F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("block.deepslate.break"), 0.62F, vol);
                  Sounds.play(Sounds.vanilla("block.anvil.land"), 0.59F, vol * 0.43F);
               });
               break;
            case "slash":
               Sounds.playLoud("kill.slash", 1.0F, vol);
               later.accept(0.33F, (Runnable)() -> Sounds.playLoud("kill.crit", 1.0F, vol * 0.85F));
               later.accept(1.51F, (Runnable)() -> Sounds.playLoud("hit.punch", 0.7F, vol * 0.5F));
               break;
            case "sakura":
               later.accept(0.62F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.43F, vol * 0.61F));
               later.accept(1.32F, (Runnable)() -> Sounds.playLoud("kill.magic", 1.12F, vol * 0.72F));
               break;
            case "frost":
               later.accept(0.29F, (Runnable)() -> Sounds.playLoud("kill.thunder", 1.36F, vol * 0.7F));
               later.accept(0.48F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.glass.break"), 1.45F, vol * 0.83F));
               break;
            case "rune":
               Sounds.playLoud("kill.shine", 0.9F, vol * 0.8F);
               later.accept(2.2F, (Runnable)() -> Sounds.playLoud("kill.gong", 1.0F, vol));
               break;
            case "pixelate":
               Sounds.playLoud("kill.magic", 1.3F, vol);
               Sounds.playLoud("kill.glitch", 1.4F, vol * 0.45F);
               break;
            case "pixel_burst":
               later.accept(0.26F, (Runnable)() -> Sounds.playLoud("kill.shatter", 1.35F, vol));
               later.accept(0.26F, (Runnable)() -> Sounds.playLoud("hit.boom", 1.1F, vol * 0.7F));
               break;
            case "midas":
               Sounds.playLoud("kill.magic", 1.5F, vol);
               later.accept(1.82F, (Runnable)() -> Sounds.playLoud("kill.shatter", 0.91F, vol * 0.86F));
               break;
            case "anvil":
               later.accept(0.55F, (Runnable)() -> Sounds.playLoud("kill.anvil", 1.0F, vol));
               break;
            case "dismember":
               float[] cuts = KillStrikes.Dismember.CUT_AT;
               later.accept(cuts[0], (Runnable)() -> Sounds.playLoud("kill.slash", 1.1F, vol));
               later.accept(cuts[1], (Runnable)() -> Sounds.playLoud("kill.slash", 1.3F, vol * 0.85F));
               later.accept(cuts[2], (Runnable)() -> Sounds.playLoud("hit.blade", 1.0F, vol * 0.9F));
               later.accept(0.82F, (Runnable)() -> {
                  Sounds.playLoud("hit.boom", 1.5F, vol * 0.55F);
                  Sounds.playLoud("hit.slice", 0.8F, vol * 0.8F);
               });
               break;
            case "coffin":
               Sounds.playLoud("kill.bell", 0.7F, vol);
               later.accept(1.82F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.chest.close"), 0.6F, vol));
               break;
            case "shark":
               Sounds.play(Sounds.vanilla("entity.generic.splash"), 0.7F, vol * 0.6F);
               later.accept(0.8F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.player.splash.high_speed"), 0.8F, vol));
               later.accept(1.12F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.evoker_fangs.attack"), 0.7F, vol);
                  Sounds.playLoud("kill.crit", 0.75F, vol * 0.8F);
               });
               later.accept(1.52F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.player.splash.high_speed"), 0.65F, vol));
               break;
            case "ufo":
               Sounds.play(Sounds.vanilla("block.beacon.activate"), 1.6F, vol * 0.8F);
               later.accept(0.9F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.power_select"), 1.4F, vol));
               later.accept(1.1F, (Runnable)() -> Sounds.playLoud("kill.ascend", 1.3F, vol * 0.7F));
               later.accept(2.7F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.enderman.teleport"), 0.6F, vol));
               break;
            case "kraken":
               Sounds.play(Sounds.vanilla("entity.generic.splash"), 0.6F, vol * 0.7F);
               later.accept(0.8F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.squid.squirt"), 0.6F, vol));
               later.accept(1.45F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.player.splash.high_speed"), 0.55F, vol);
                  Sounds.playLoud("kill.void", 0.8F, vol * 0.7F);
               });
               later.accept(2.5F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.bubble_column.whirlpool_inside"), 0.8F, vol));
               break;
            case "rocket":
               Sounds.play(Sounds.vanilla("block.piston.extend"), 0.7F, vol);
               later.accept(0.5F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.tnt.primed"), 1.2F, vol));
               later.accept(1.2F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.firework_rocket.launch"), 0.6F, vol);
                  Sounds.playLoud("hit.boom", 0.7F, vol * 0.6F);
               });
               later.accept(2.75F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.large_blast"), 1.0F, vol));
               later.accept(3.05F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.twinkle"), 1.0F, vol));
               break;
            case "flytrap":
               Sounds.play(Sounds.vanilla("block.big_dripleaf.place"), 0.7F, vol);
               later.accept(0.45F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.big_dripleaf.tilt_up"), 0.8F, vol));
               later.accept(1.02F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.evoker_fangs.attack"), 1.1F, vol);
                  Sounds.playLoud("kill.crit", 1.1F, vol * 0.7F);
               });

               for (float at : new float[]{1.3F, 1.6F, 1.9F}) {
                  later.accept(at, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.generic.eat"), 0.7F, vol));
               }

               later.accept(2.4F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.player.burp"), 0.8F, vol));
               later.accept(2.85F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.grass.break"), 0.6F, vol));
               break;
            case "ninja_frog":
               Sounds.play(Sounds.vanilla("entity.illusioner.mirror_move"), 1.3F, vol * 0.8F);
               later.accept(0.55F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.frog.tongue"), 0.9F, vol));
               later.accept(0.7F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.slime_block.place"), 1.0F, vol));
               later.accept(1.0F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.frog.eat"), 0.85F, vol);
                  Sounds.playLoud("kill.crit", 1.2F, vol * 0.6F);
               });
               later.accept(1.42F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.player.burp"), 1.25F, vol));
               later.accept(1.85F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.illusioner.mirror_move"), 1.05F, vol));
               break;
            case "mimic":
               Sounds.play(Sounds.vanilla("block.rooted_dirt.break"), 0.8F, vol);
               later.accept(0.33F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.chest.open"), 1.5F, vol * 0.6F));
               later.accept(0.6F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.chest.close"), 1.6F, vol * 0.5F));
               later.accept(0.82F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.chest.close"), 1.45F, vol * 0.55F));
               later.accept(0.95F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.chest.open"), 0.7F, vol));
               later.accept(1.2F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("block.chest.close"), 0.6F, vol);
                  Sounds.play(Sounds.vanilla("entity.evoker_fangs.attack"), 0.8F, vol);
                  Sounds.playLoud("kill.crit", 0.8F, vol * 0.8F);
               });
               later.accept(1.45F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.generic.eat"), 0.8F, vol));
               later.accept(1.7F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.generic.eat"), 0.7F, vol));
               later.accept(1.95F, (Runnable)() -> {
                  Sounds.play(Sounds.vanilla("entity.player.burp"), 0.8F, vol);
                  Sounds.playLoud("kill.coins", 1.0F, vol * 0.8F);
               });
               later.accept(2.35F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.rooted_dirt.break"), 0.7F, vol));
               break;
            default:
               Sounds.playLoud("hit.punch", 0.8F, vol);
               Sounds.playLoud("hit.boom", 0.9F, vol * 0.8F);
         }
      }
   }

   private float lightning(Vec3d p, float h, float s) {
      int c = this.color.followsTheme() ? -4797697 : this.col(0.0F);
      int glow = this.color.followsTheme() ? -8738561 : this.col(0.5F);
      Shapes.add(new KillStrikes.Lightning(p, h, s, c, glow, this.shake.f()));
      return 0.3F;
   }

   private float soul(Vec3d p, float h, float s) {
      int c = this.col(0.0F);
      int c2 = this.col(0.5F);
      double y0 = p.y + h * 0.55;
      Shapes.add(
         new Shapes.Emitter(
            2.8F,
            (ctx, age, k, dt) -> {
               double y = y0 + 3.2 * Easing.outCubic(Math.min(1.0F, age / 2.6F));
               float a = k > 0.8F ? 1.0F - (k - 0.8F) / 0.2F : 1.0F;
               ctx.sprite(Sprite.CORE, p.x, y, p.z, 0.22F * s, 0.0F, Colors.fade(-1, a));
               ctx.sprite(Sprite.GLOW, p.x, y, p.z, 0.7F * s, 0.0F, Colors.fade(Colors.withAlpha(c, 0.7F), a));

               for (int i = 0; i < 2; i++) {
                  double ang = age * 6.0 + i * Math.PI;
                  double r = 0.45 * s;
                  if (this.random.nextFloat() < 0.8F) {
                     Fx.spawn()
                        .at(p.x + Math.cos(ang) * r, y - 0.1, p.z + Math.sin(ang) * r)
                        .vel(0.0, -0.2, 0.0)
                        .drag(0.95F)
                        .sprite(Sprite.DOT)
                        .size(0.05F * s, 0.0F)
                        .life(0.6F)
                        .color(i == 0 ? c : c2);
                  }
               }

               if (age > 1.2F) {
                  float hk = Math.min(1.0F, (age - 1.2F) / 0.4F) * a;
                  circle(ctx, new Vec3d(p.x, y + 0.42 * s, p.z), 0.26F * s, 0.035F, Colors.fade(-8054, hk));
               }
            }
         )
      );
      return 0.3F;
   }

   private float disintegrate(Vec3d p, float h, float w, Vec3d toPlayer, float s) {
      Vec3d away = new Vec3d(-toPlayer.x, 0.0, -toPlayer.z).normalize();
      int c = this.col(0.0F);
      Shapes.add(
         new Shapes.Emitter(
            1.3F,
            (ctx, age, k, dt) -> {
               double band = p.y + h * (1.0 - Math.min(1.0F, age / 1.15F));
               int n = (int)Math.ceil(dt * 260.0F);

               for (int i = 0; i < n; i++) {
                  double x = p.x + (this.random.nextDouble() - 0.5) * w * 1.1;
                  double y = band + (this.random.nextDouble() - 0.5) * 0.25;
                  double z = p.z + (this.random.nextDouble() - 0.5) * w * 1.1;
                  Vec3d v = away.multiply(0.6 + this.random.nextDouble() * 1.2)
                     .add((this.random.nextDouble() - 0.5) * 0.5, 0.25 + this.random.nextDouble() * 0.4, (this.random.nextDouble() - 0.5) * 0.5);
                  int cc = this.random.nextInt(4) == 0 ? c : Colors.lerp(-12962512, -6517120, this.random.nextFloat());
                  Fx.spawn()
                     .at(x, y, z)
                     .vel(v.x, v.y, v.z)
                     .drag(0.97F)
                     .gravity(-0.15F)
                     .sprite(Sprite.SQUARE)
                     .additive(false)
                     .size((0.025F + this.random.nextFloat() * 0.03F) * s, 0.0F)
                     .spin(this.random.nextFloat() * 6.0F, (this.random.nextFloat() - 0.5F) * 4.0F)
                     .life(1.6F + this.random.nextFloat() * 0.9F)
                     .color(cc)
                     .fade(0.0F, 0.6F);
               }
            }
         )
      );
      return 0.3F;
   }

   private Shapes.Shape cold(String mode, Vec3d pos, float height, float width, float size, KillVictim victim) {
      int ice = this.color.followsTheme() ? -8991750 : this.col(0.0F);
      int white = this.color.followsTheme() ? -918529 : Colors.mixWhite(this.col(0.5F), 0.72F);
      return mode.equals("frost")
         ? new KillCold(pos, height, width, size, this.shake.f(), ice, white, victim)
         : new KillIce(pos, height, width, size, this.shake.f(), ice, mode.equals("shatter"), victim);
   }

   private static void circle(Shapes.Ctx ctx, Vec3d c, float r, float w, int color) {
      int n = 28;
      Vec3d prev = null;

      for (int i = 0; i <= n; i++) {
         double a = i * Math.PI * 2.0 / n;
         Vec3d q = c.add(Math.cos(a) * r, 0.0, Math.sin(a) * r);
         if (prev != null) {
            ctx.ribbon(prev, q, w * 3.0F, w * 3.0F, Colors.fade(color, 0.3F), Colors.fade(color, 0.3F));
            ctx.ribbon(prev, q, w, w, color, color);
         }

         prev = q;
      }
   }

   private Vec3d randomDir() {
      double u = this.random.nextDouble() * 2.0 - 1.0;
      double th = this.random.nextDouble() * Math.PI * 2.0;
      double s = Math.sqrt(1.0 - u * u);
      return new Vec3d(s * Math.cos(th), u, s * Math.sin(th));
   }

   public static void renderOverlay(DrawContext ctx) {
      KillEffects k = Wifi.modules() == null ? null : Wifi.modules().get(KillEffects.class);
      if (k != null && k.isEnabled() && k.flash.on()) {
         float age = (float)(Frame.time() - k.flashStart);
         if (!(age < 0.0F) && !(age >= 0.3F)) {
            float sw = ctx.getScaledWindowWidth();
            float sh = ctx.getScaledWindowHeight();
            float a = 0.32F * (1.0F - age / 0.3F);
            Ui.rect(ctx, 0.0F, 0.0F, sw, sh, 0.0F, Colors.withAlpha(Colors.mixWhite(k.flashColor, 0.65F), a));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Hidden(Entity body, double until, double anyway) {
   }

   @Environment(EnvType.CLIENT)
   private static final class Shown {
      final Entity body;
      final long at;
      boolean back;

      Shown(Entity body, long at) {
         this.body = body;
         this.at = at;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Victim {
      Entity entity;
      Vec3d pos;
      float height;
      float width;
      String name;
   }
}
