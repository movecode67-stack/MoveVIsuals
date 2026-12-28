package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.gui.ClickGuiScreen;
import com.poppo.wifiVisuals.client.gui.DeckScreen;
import com.poppo.wifiVisuals.client.license.License;
import com.poppo.wifiVisuals.client.modules.client.ClickGuiModule;
import com.poppo.wifiVisuals.client.modules.hud.Keystrokes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;

@Environment(EnvType.CLIENT)
public final class Input {
   private Input() {
   }

   public static boolean keyPressed0(int key, int scancode) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.player == null || Wifi.modules() == null) {
         return false;
      }

      if (ClickGuiModule.matchesKey(key, scancode)) {
         return openMenu(mc);
      }

      Wifi.modules().keyPressed(key);
      return false;
   }

   public static boolean mouseButton(int button, boolean pressed) {
      if (pressed) {
         Keystrokes.registerClick(button);
      }

      MinecraftClient mc = MinecraftClient.getInstance();
      return pressed && mc.player != null && Wifi.modules() != null && ClickGuiModule.matchesMouse(button) && openMenu(mc);
   }

   public static Screen menuScreen() {
      ClickGuiModule gui = Wifi.modules().get(ClickGuiModule.class);
      return gui.style.is("deck") ? new DeckScreen() : new ClickGuiScreen();
   }

   private static boolean openMenu(MinecraftClient var0) {
      return License.openMenu(var0);
   }

   public static boolean keyPressed(int var0, int var1) {
      return License.keyPressed(var0, var1);
   }
}
