package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.hud.NotificationsModule;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Notifications {
   private static final List<Notifications.Toast> TOASTS = new ArrayList();

   private Notifications() {
   }

   public static void push(String title, String subtitle, String icon, boolean positive) {
      NotificationsModule module = Wifi.modules() == null ? null : Wifi.modules().get(NotificationsModule.class);
      if (module != null && module.isEnabled()) {
         TOASTS.removeIf(t -> t.title.equals(title) && !t.removing);
         TOASTS.add(new Notifications.Toast(title, subtitle, icon, positive));

         while (TOASTS.size() > 6) {
            TOASTS.remove(0);
         }
      }
   }

   public static void moduleToggled(Module module) {
      if (!(module instanceof NotificationsModule)) {
         NotificationsModule n = Wifi.modules() == null ? null : Wifi.modules().get(NotificationsModule.class);
         if (n != null && n.toggles.on()) {
            push(module.displayName(), Lang.get(module.isEnabled() ? "wifi.ui.enabled" : "wifi.ui.disabled"), module.icon, module.isEnabled());
         }
      }
   }

   public static List<Notifications.Toast> list() {
      return TOASTS;
   }

   @Environment(EnvType.CLIENT)
   public static final class Toast {
      public final String title;
      public final String subtitle;
      public final String icon;
      public final boolean positive;
      public final long created = System.currentTimeMillis();
      public float anim;
      public float y = Float.NaN;
      public boolean removing;

      Toast(String title, String subtitle, String icon, boolean positive) {
         this.title = title;
         this.subtitle = subtitle;
         this.icon = icon;
         this.positive = positive;
      }
   }
}
