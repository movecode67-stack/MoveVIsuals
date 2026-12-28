package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.CapeSync;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ActionSetting;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.gui.CapeGalleryScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;

@Environment(EnvType.CLIENT)
public class CustomCapes extends Module {
   private static boolean original;
   public final BoolSetting others;

   public CustomCapes() {
      super("custom_capes", Category.ENTITY, "layers");
      this.add(new ActionSetting("preview_capes", () -> CapeGalleryScreen.open(capes(), this)));
      this.others = this.add(new BoolSetting("others", true));
   }

   private static Capes capes() {
      return Wifi.modules().get(Capes.class);
   }

   public static Identifier capeFor(AbstractClientPlayerEntity player) {
      if (!original && Wifi.modules() != null) {
         CustomCapes self = Wifi.modules().get(CustomCapes.class);
         if (self != null && self.isEnabled()) {
            Capes capes = capes();
            ClientPlayerEntity me = MinecraftClient.getInstance().player;
            String id;
            if (me == null || player != me && !player.getUuid().equals(me.getUuid())) {
               if (!self.others.on()) {
                  return null;
               }

               id = CapeSync.capeOf(player);
            } else {
               id = capes.texture.get();
            }

            return id != null && !id.equals("wifi_cape_vanilla") ? capes.library.texture(id) : null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Identifier originalCape(PlayerEntity player) {
      original = true;

      try {
         return Mc.capeTexture(player);
      } finally {
         original = false;
      }
   }
}
