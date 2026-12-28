package com.poppo.wifiVisuals.client.modules.client;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.gui.ConnectCodeScreen;
import com.poppo.wifiVisuals.client.modules.entity.Capes;
import com.poppo.wifiVisuals.client.modules.entity.CustomCapes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class WebsiteLink extends Module {
   public static final String ID = "website";

   public WebsiteLink() {
      super("website", Category.CLIENT, "wifi");
      this.add(new ActionSetting("connect_code", WebsiteLink::open));
      this.alwaysOn();
   }

   public static void open() {
      Capes capes = Wifi.modules().get(Capes.class);
      CustomCapes custom = Wifi.modules().get(CustomCapes.class);
      Module owner = custom != null && custom.isEnabled() && !capes.isEnabled() ? custom : capes;
      ConnectCodeScreen.open(capes, owner);
   }
}
