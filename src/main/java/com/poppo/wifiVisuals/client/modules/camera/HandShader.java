package com.poppo.wifiVisuals.client.modules.camera;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class HandShader extends Module {
   private static final Map<String, String> LEGACY = Map.of(
      "hand_bloom", "hand_glow", "hand_rim", "hand_glow", "hand_plasma", "hand_hologram", "hand_prism", "hand_galaxy"
   );
   public final ModeSetting style = this.add(
      (new ModeSetting("style", "hand_glow", "hand_glow", "hand_glass", "hand_hologram", "hand_galaxy", "hand_fire", "hand_rainbow") {
         @Override
         protected String sanitize(String v) {
            return super.sanitize((String)HandShader.LEGACY.getOrDefault(v, v));
         }
      }).section("wifi.section.style")
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -8399617).section("wifi.section.colors"))
      .visibleIf(() -> !this.style.is("hand_fire") && !this.style.is("hand_rainbow"));
   public final NumberSetting intensity = this.add(new NumberSetting("intensity", 1.0, 0.2, 2.0, 0.05));
   public final NumberSetting radius = this.add(new NumberSetting("radius", 7.0, 2.0, 16.0, 0.5).unit("px"));
   public final NumberSetting clarity = this.add(new NumberSetting("clarity", 0.7, 0.0, 1.0, 0.01))
      .visibleIf(() -> this.style.is("hand_glass") || this.style.is("hand_hologram"));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.0, 3.0, 0.05)).visibleIf(() -> !this.style.is("hand_glow"));

   public HandShader() {
      super("hand_shader", Category.CAMERA, "hand");
   }

   @Override
   public void onEnable() {
      PostFx.retry();
   }

   public boolean active() {
      return this.isEnabled()
         && mc.player != null
         && mc.world != null
         && !mc.player.isSpectator()
         && !mc.player.isSleeping()
         && mc.options.getPerspective().isFirstPerson()
         && mc.getCameraEntity() == mc.player
         && !Zoom.hidesHand()
         && !mc.options.hudHidden;
   }

   public boolean needsBackdrop() {
      return this.style.is("hand_glass") || this.style.is("hand_hologram");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }
}
