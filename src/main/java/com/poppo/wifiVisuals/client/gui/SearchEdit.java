package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class SearchEdit {
   private final int limit;
   private boolean selected;

   SearchEdit() {
      this(32);
   }

   SearchEdit(int limit) {
      this.limit = limit;
   }

   boolean selected() {
      return this.selected;
   }

   void deselect() {
      this.selected = false;
   }

   boolean handle(int key, boolean control, String value, Consumer<String> change) {
      if (control && key == 65) {
         this.selected = !value.isEmpty();
         return true;
      }

      if (control && key == 86) {
         this.insert(value, MinecraftClient.getInstance().keyboard.getClipboard(), change);
         return true;
      }

      if (key != 259 && key != 261) {
         if (key == 263 || key == 262) {
            this.deselect();
         }

         return false;
      } else {
         if (!this.selected && (!control || key != 259)) {
            if (key == 259 && !value.isEmpty()) {
               change.accept(value.substring(0, value.offsetByCodePoints(value.length(), -1)));
            }
         } else {
            change.accept("");
         }

         this.deselect();
         return true;
      }
   }

   void insert(String value, String text, Consumer<String> change) {
      String base = this.selected ? "" : value;
      int room = this.limit - base.codePointCount(0, base.length());
      String inserted = ((StringBuilder)text.codePoints()
            .filter(c -> !Character.isISOControl(c) && c != 167)
            .limit(Math.max(0, room))
            .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append))
         .toString();
      if (!inserted.isEmpty()) {
         this.deselect();
         change.accept(base + inserted);
      }
   }

   void highlight(DrawContext ctx, String visible, float x, float centerY, float size) {
      if (this.selected && !visible.isEmpty()) {
         Ui.rect(
            ctx,
            x - 1.0F,
            centerY - size / 2.0F - 1.0F,
            Ui.width(Fonts.REGULAR, visible, size) + 2.0F,
            size + 2.0F,
            2.0F,
            Colors.withAlpha(Theme.accent(0.0F), 0.38F)
         );
      }
   }
}
