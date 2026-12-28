package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.cosmetics.OldWardrobe;
import com.poppo.wifiVisuals.client.cosmetics.WingDesigns;
import com.poppo.wifiVisuals.client.cosmetics.WingRig;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.wardrobe.Wardrobe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
public class Wings extends Module {
   public final ModeSetting style = this.add(new ModeSetting("style", "wing_solar_seraph", OldWardrobe.wingStyles()).section("wifi.section.content"));
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final ColorSetting color2 = this.add(new ColorSetting("color2", -1, false));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 1.8, 0.05));
   public final NumberSetting opacity = this.add(new NumberSetting("opacity", 1.0, 0.2, 1.0, 0.05));
   public final NumberSetting glow = this.add(new NumberSetting("glow", 1.0, 0.0, 2.0, 0.05));
   public final NumberSetting flapSpeed = this.add(new NumberSetting("flap_speed", 1.0, 0.3, 2.5, 0.05).section("wifi.section.behavior"));
   public final NumberSetting flapStrength = this.add(new NumberSetting("flap_strength", 1.0, 0.0, 2.0, 0.05));
   public final BoolSetting react = this.add(new BoolSetting("react", true));
   public final BoolSetting particles = this.add(new BoolSetting("particles", true));
   public final BoolSetting firstPerson = this.add(new BoolSetting("first_person", false));
   private final WingRig rig = new WingRig();
   private final WingRig.Params params = new WingRig.Params();
   private static WorldDraw.Batch solids;
   private static WorldDraw.Batch sprites;

   public Wings() {
      super("wings", Category.ENTITY, "sparkle");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public void onDisable() {
      this.rig.clear();
   }

   @Override
   public Play preview() {
      return new Play() {
         @Override
         public void start(Stage s) {
            s.foe().visible = false;
            s.foe().at(0.0, -40.0, 0.0);
            s.hero().at(0.0, 0.0, 0.0).face(180.0F);
            s.focus(0.0, 1.08, 0.0, Wings.this.style.index() < 6 ? 4.8F : 3.65F);
         }

         @Override
         public void tick(Stage s, int t) {
            s.hero().yaw = 180.0F + 32.0F * (float)Math.sin(t * 0.045);
         }

         @Override
         public void frame(Stage s, float delta) {
            Wings.this.renderWorld(delta);
         }
      };
   }

   public int bodyColor(boolean stable) {
      int mine = stable && this.color.followsTheme() ? Theme.a() : this.color.color();
      if (this.style.index() >= 6) {
         return this.color.followsTheme() ? -1 : mine | 0xFF000000;
      }

      int own = WingDesigns.PALETTES[this.style.index()][1];
      return Colors.lerp(own, mine | 0xFF000000, this.color.followsTheme() ? 0.2F : 0.75F) | 0xFF000000;
   }

   public int accentColor() {
      if (this.style.index() >= 6) {
         return this.color2.color() | 0xFF000000;
      }

      int own = WingDesigns.PALETTES[this.style.index()][2];
      return Colors.lerp(own, this.color2.color() | 0xFF000000, 0.29F) | 0xFF000000;
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (me != null && mc.world != null) {
         if (Stage.previewing() || !Wardrobe.wears("skrzydla") && !Wardrobe.wears("bron")) {
            if (Stage.firstPerson() && !this.firstPerson.on()) {
               this.rig.clear();
            } else {
               WorldDraw.beginFrame();
               Vec3d cam = WorldDraw.camera();
               if (solids == null) {
                  solids = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
                  sprites = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 8192);
               }

               this.params.style = OldWardrobe.wingNumber(this.style.get(), this.style.index());
               this.params.body = this.bodyColor(false);
               this.params.accent = this.accentColor();
               this.params.size = this.size.f();
               this.params.alpha = this.opacity.f();
               this.params.glow = this.glow.f();
               this.params.flapSpeed = this.flapSpeed.f();
               this.params.flapStrength = this.flapStrength.f();
               this.params.react = this.react.on();
               this.params.particles = this.particles.on();
               float dt = Scene.paused() ? 0.0F : Math.min(0.05F, Frame.delta());
               this.rig.begin();
               this.rig.draw(me, this.params, tickDelta, dt, Scene.now(), cam, solids.begin(), sprites.begin());
               this.rig.end();
               solids.draw();
               sprites.draw();
            }
         }
      }
   }
}
