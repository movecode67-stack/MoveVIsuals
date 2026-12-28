package com.poppo.wifiVisuals.client;

import com.poppo.wifiVisuals.client.compat.CosmeticFeature;
import com.poppo.wifiVisuals.client.compat.StageView;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.license.License;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public class WifiVisualsClient implements ClientModInitializer {
   public static final String MOD_ID = "move-visuals";
   public static final Logger LOGGER = LoggerFactory.getLogger("move-visuals");

   public void onInitializeClient() {
      License.init();
      Wifi.init();

      try {
         StageView.init();
      } catch (RuntimeException | LinkageError e) {
         LOGGER.warn("The menu previews could not be set up", e);
      }

      CosmeticFeature.register();
      LOGGER.info("MoveVisuals initialised with {} modules", Wifi.modules().all().size());
   }

   public static Identifier id(String path) {
      return Identifier.of("move-visuals", path);
   }
}
