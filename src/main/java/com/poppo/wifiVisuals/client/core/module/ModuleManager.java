package com.poppo.wifiVisuals.client.core.module;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.modules.ambience.Ambience;
import com.poppo.wifiVisuals.client.modules.ambience.AmbientParticles;
import com.poppo.wifiVisuals.client.modules.ambience.Atmosphere;
import com.poppo.wifiVisuals.client.modules.ambience.Aurora;
import com.poppo.wifiVisuals.client.modules.ambience.BetterRain;
import com.poppo.wifiVisuals.client.modules.ambience.CustomSky;
import com.poppo.wifiVisuals.client.modules.ambience.Fog;
import com.poppo.wifiVisuals.client.modules.ambience.Fullbright;
import com.poppo.wifiVisuals.client.modules.ambience.Lyrics3D;
import com.poppo.wifiVisuals.client.modules.ambience.WetFloor;
import com.poppo.wifiVisuals.client.modules.camera.AutoSprint;
import com.poppo.wifiVisuals.client.modules.camera.CameraTweaks;
import com.poppo.wifiVisuals.client.modules.camera.HandShader;
import com.poppo.wifiVisuals.client.modules.camera.MotionBlur;
import com.poppo.wifiVisuals.client.modules.camera.SwingAnimations;
import com.poppo.wifiVisuals.client.modules.camera.ViewModel;
import com.poppo.wifiVisuals.client.modules.camera.ViewRatio;
import com.poppo.wifiVisuals.client.modules.camera.Zoom;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.client.Cosmetics;
import com.poppo.wifiVisuals.client.modules.client.EmotesModule;
import com.poppo.wifiVisuals.client.modules.client.MenuBackground;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.modules.entity.BigPearls;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.modules.entity.ChinaHat;
import com.poppo.wifiVisuals.client.modules.entity.Companion;
import com.poppo.wifiVisuals.client.modules.entity.CustomCapes;
import com.poppo.wifiVisuals.client.modules.entity.DamageNumbers;
import com.poppo.wifiVisuals.client.modules.entity.EatSounds;
import com.poppo.wifiVisuals.client.modules.entity.EntityGlow;
import com.poppo.wifiVisuals.client.modules.entity.GlassOutline;
import com.poppo.wifiVisuals.client.modules.entity.Halo;
import com.poppo.wifiVisuals.client.modules.entity.HitEffects;
import com.poppo.wifiVisuals.client.modules.entity.HitParticles;
import com.poppo.wifiVisuals.client.modules.entity.HitSounds;
import com.poppo.wifiVisuals.client.modules.entity.HitWave;
import com.poppo.wifiVisuals.client.modules.entity.Hitboxes;
import com.poppo.wifiVisuals.client.modules.entity.JumpCircles;
import com.poppo.wifiVisuals.client.modules.entity.KillEffects;
import com.poppo.wifiVisuals.client.modules.entity.PlayerAnimations;
import com.poppo.wifiVisuals.client.modules.entity.PlayerAura;
import com.poppo.wifiVisuals.client.modules.entity.PlayerEsp;
import com.poppo.wifiVisuals.client.modules.entity.SeeThrough;
import com.poppo.wifiVisuals.client.modules.entity.TargetEsp;
import com.poppo.wifiVisuals.client.modules.entity.Trails;
import com.poppo.wifiVisuals.client.modules.entity.Wings;
import com.poppo.wifiVisuals.client.modules.hud.ArmorHud;
import com.poppo.wifiVisuals.client.modules.hud.ComboHud;
import com.poppo.wifiVisuals.client.modules.hud.CompassHud;
import com.poppo.wifiVisuals.client.modules.hud.CooldownsHud;
import com.poppo.wifiVisuals.client.modules.hud.FloatingHud;
import com.poppo.wifiVisuals.client.modules.hud.HealthHud;
import com.poppo.wifiVisuals.client.modules.hud.HotbarCustomizer;
import com.poppo.wifiVisuals.client.modules.hud.HudReadout;
import com.poppo.wifiVisuals.client.modules.hud.InfoHud;
import com.poppo.wifiVisuals.client.modules.hud.Keystrokes;
import com.poppo.wifiVisuals.client.modules.hud.MediaCard;
import com.poppo.wifiVisuals.client.modules.hud.ModuleListHud;
import com.poppo.wifiVisuals.client.modules.hud.NotificationsModule;
import com.poppo.wifiVisuals.client.modules.hud.PotionHud;
import com.poppo.wifiVisuals.client.modules.hud.SmoothHotbar;
import com.poppo.wifiVisuals.client.modules.hud.TargetHealthHud;
import com.poppo.wifiVisuals.client.modules.hud.TargetHud;
import com.poppo.wifiVisuals.client.modules.hud.Watermark;
import com.poppo.wifiVisuals.client.modules.world.BlockOutline;
import com.poppo.wifiVisuals.client.modules.world.BlockShockwave;
import com.poppo.wifiVisuals.client.modules.world.CleanView;
import com.poppo.wifiVisuals.client.modules.world.ColorGrading;
import com.poppo.wifiVisuals.client.modules.world.Crosshair;
import com.poppo.wifiVisuals.client.modules.world.EdgeGlow;
import com.poppo.wifiVisuals.client.modules.world.HitColor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;

@Environment(EnvType.CLIENT)
public final class ModuleManager {
   private final List<Module> modules = new ArrayList();
   private final Map<String, Module> byId = new HashMap();
   private final Map<Class<?>, Module> byClass = new HashMap();

   public void registerAll() {
      this.register(new Theme());
      this.register(new ClickGuiModule());
      this.register(new MenuBackground());
      this.register(new Cosmetics());
      this.register(new EmotesModule());
      this.register(new CustomSky());
      this.register(new Fog());
      this.register(new Atmosphere());
      this.register(new AmbientParticles());
      this.register(new Lyrics3D());
      this.register(new WetFloor());
      this.register(new BetterRain());
      this.register(new Aurora());
      this.register(new Ambience());
      this.register(new Fullbright());
      this.register(new BlockShockwave());
      this.register(new EdgeGlow());
      this.register(new ColorGrading());
      this.register(new BlockOutline());
      this.register(new Crosshair());
      this.register(new CleanView());
      this.register(new HitColor());
      this.register(new TargetEsp());
      this.register(new PlayerEsp());
      this.register(new KillEffects());
      this.register(new Hitboxes());
      this.register(new HitEffects());
      this.register(new HitParticles());
      this.register(new HitSounds());
      this.register(new EatSounds());
      this.register(new BigPearls());
      this.register(new DamageNumbers());
      this.register(new JumpCircles());
      this.register(new Trails());
      this.register(new ChinaHat());
      this.register(new Halo());
      this.register(new Wings());
      this.register(new Capes());
      this.register(new CustomCapes());
      this.register(new PlayerAura());
      this.register(new EntityGlow());
      this.register(new GlassOutline());
      this.register(new HitWave());
      this.register(new Companion());
      this.register(new PlayerAnimations());
      this.register(new SeeThrough());
      this.register(new Zoom());
      this.register(new ViewRatio());
      this.register(new MotionBlur());
      this.register(new AutoSprint());
      this.register(new ViewModel());
      this.register(new HandShader());
      this.register(new SwingAnimations());
      this.register(new CameraTweaks());
      this.register(new Watermark());
      this.register(new ModuleListHud());
      this.register(new TargetHud());
      this.register(new ComboHud());
      this.register(new HealthHud());
      this.register(new TargetHealthHud());
      this.register(new NotificationsModule());
      this.register(new Keystrokes());
      this.register(new PotionHud());
      this.register(new CooldownsHud());
      this.register(new MediaCard());
      this.register(new FloatingHud());
      this.register(new ArmorHud());
      this.register(new InfoHud());

      for (HudReadout.Kind kind : HudReadout.Kind.values()) {
         this.register(new HudReadout(kind));
      }

      this.register(new CompassHud());
      this.register(new SmoothHotbar());
      this.register(new HotbarCustomizer());
   }

   private void register(Module module) {
      if (this.byId.put(module.id, module) != null) {
         throw new IllegalStateException("Duplicate module id " + module.id);
      }

      this.modules.add(module);
      this.byClass.put(module.getClass(), module);
   }

   public List<Module> all() {
      return Collections.unmodifiableList(this.modules);
   }

   public List<Module> in(Category category) {
      List<Module> out = new ArrayList();

      for (Module m : this.modules) {
         if (m.category == category) {
            out.add(m);
         }
      }

      return out;
   }

   public Module byId(String id) {
      return (Module)this.byId.get(id);
   }

   public <T extends Module> T get(Class<T> type) {
      return (T)this.byClass.get(type);
   }

   public int enabledCount() {
      int n = 0;

      for (Module m : this.modules) {
         if (m.isEnabled() && !m.isAlwaysOn()) {
            n++;
         }
      }

      return n;
   }

   public int toggleableCount() {
      int n = 0;

      for (Module m : this.modules) {
         if (!m.isAlwaysOn()) {
            n++;
         }
      }

      return n;
   }

   private void forEnabled(Consumer<Module> action) {
      for (Module m : this.modules) {
         if (m.isEnabled()) {
            try {
               action.accept(m);
            } catch (RuntimeException e) {
               WifiVisualsClient.LOGGER.error("Module {} crashed, disabling it", m.id, e);
               m.setEnabled(false, false);
            }
         }
      }
   }

   public void tick() {
      this.forEnabled(Module::onTick);
   }

   public void renderBeforeTranslucent(float tickDelta) {
      this.forEnabled(m -> m.renderBeforeTranslucent(tickDelta));
   }

   public void renderWorld(float tickDelta) {
      this.forEnabled(m -> m.renderWorld(tickDelta));
   }

   public void renderAfterPost(float tickDelta) {
      this.forEnabled(m -> m.renderAfterPost(tickDelta));
   }

   public void attack(Entity target) {
      this.forEnabled(m -> m.onAttack(target));
   }

   public void keyPressed(int key) {
      for (Module m : this.modules) {
         if (m.key() == key && key > 0 && !m.isAlwaysOn()) {
            m.toggle();
         }
      }
   }
}
