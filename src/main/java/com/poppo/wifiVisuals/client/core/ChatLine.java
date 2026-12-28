package com.poppo.wifiVisuals.client.core;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Formatting;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;

@Environment(EnvType.CLIENT)
final class ChatLine {
   private static final String NAME = "MoveVisuals";
   static final int MESSAGE = 13225688;
   static final int HIGHLIGHT = 16777215;

   private ChatLine() {
   }

   static void say(MinecraftClient client, Text message) {
      client.inGameHud.getChatHud().addMessage(tag().append(message));
   }

   static MutableText tag() {
      MutableText tag = Text.empty();

      for (int i = 0; i < "MoveVisuals".length(); i++) {
         int color = Theme.mix((float)i / ("MoveVisuals".length() - 1)) & 16777215;
         tag.append(Text.literal(String.valueOf("MoveVisuals".charAt(i))).styled(style -> style.withColor(color).withBold(true)));
      }

      return tag.append(Text.literal(" » ").formatted(Formatting.field_1063));
   }

   static MutableText text(String text) {
      return Text.literal(text).styled(style -> style.withColor(13225688));
   }

   static MutableText strong(String text) {
      int color = Theme.mix(0.35F) & 16777215;
      return Text.literal(text).styled(style -> style.withColor(color).withBold(true));
   }

   static MutableText link(String label, String url, String tip) {
      int color = Theme.mix(0.0F) & 16777215;
      return Text.literal("[ " + label + " ]")
         .styled(style -> style.withColor(color).withBold(true).withClickEvent(Mc.openUrl(url)).withHoverEvent(Mc.showText(text(tip))));
   }

   static MutableText format(String key, Text... args) {
      String[] parts = Lang.get(key, "%s", "%s", "%s").split("%s", -1);
      MutableText out = Text.empty();

      for (int i = 0; i < parts.length; i++) {
         if (!parts[i].isEmpty()) {
            out.append(text(parts[i]));
         }

         if (i < parts.length - 1 && i < args.length) {
            out.append(args[i]);
         }
      }

      return out;
   }
}
