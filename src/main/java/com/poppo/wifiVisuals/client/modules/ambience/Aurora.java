package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class Aurora extends Module {
   public final ModeSetting style = this.add(
      new ModeSetting("style", "classic", "classic", "arctic", "crimson", "violet", "pastel", "rainbow", "fire", "custom")
   );
   public final ModeSetting when = this.add(new ModeSetting("when", "night", "always", "night"));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.0, 0.2, 2.0, 0.05));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.2, 3.0, 0.05));
   public final NumberSetting coverage = this.add(new NumberSetting("coverage", 0.5, 0.0, 1.0, 0.05));
   public final ColorSetting tint = this.add(new ColorSetting("tint", -8519740)).visibleIf(() -> this.isCustom());

   public Aurora() {
      super("aurora", Category.AMBIENCE, "aurora");
   }

   private boolean isCustom() {
      return this.style.is("custom");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return new Plays.Over(Plays.sky(this)) {
         @Override
         public void sky(Stage s) {
            Aurora.this.draw(Math.min(1.0F, Aurora.this.intensity.f()));
         }
      };
   }

   private void draw(float blend) {
      int t = this.isCustom() ? this.tint.color() : -1;
      int color = Colors.argb(Math.min(1.0F, blend), Colors.red(t) / 255.0F, Colors.green(t) / 255.0F, Colors.blue(t) / 255.0F);
      CustomSky.drawOverlay(99, color, Math.max(0, this.style.index()) / 8.0F, this.speed.f() / 4.0F, this.coverage.f());
   }

   public static void renderOverlay() {
      Aurora a = Wifi.modules() == null ? null : Wifi.modules().get(Aurora.class);
      if (a != null && a.isEnabled() && SkyState.overworldSky) {
         float blend = a.when.is("always") ? 1.0F : SkyState.night();
         blend *= 1.0F - SkyState.rainGradient * 0.8F;
         blend *= a.intensity.f();
         if (!(blend <= 0.01F)) {
            a.draw(blend);
         }
      }
   }
}
