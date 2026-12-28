package com.poppo.wifiVisuals.client.gui.preview.stage;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public interface Play {
   default void start(Stage s) {
   }

   default boolean targetsOpponent() {
      return false;
   }

   void tick(Stage var1, int var2);

   default void after(Stage s, int t) {
   }

   default void update(Stage s, float partial) {
   }

   default void frame(Stage s, float partial) {
   }

   default void sky(Stage s) {
   }

   default void aroundActors(Stage s, boolean before) {
   }

   default Play.InHand inHand(Stage s, float partial) {
      return null;
   }

   default void overlay(Stage s, DrawContext ctx, float x, float y, float w, float h) {
   }

   default boolean restartOnChange() {
      return false;
   }

   @Environment(EnvType.CLIENT)
   record InHand(ItemStack stack, Matrix4f item, Matrix4f arm) {
   }
}
