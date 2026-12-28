package com.poppo.wifiVisuals.client.render.world;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.WorldText;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.modules.ambience.Atmosphere;
import com.poppo.wifiVisuals.client.modules.ambience.Fog;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.OrderedText;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class HologramText {
   public static final int NONE = 0;
   public static final int LABELS = 1;
   public static final int TEXTS = 2;
   private static final int MAX_LINES = 2048;
   private static final List<HologramText.Line> LINES = new ArrayList();
   private static int window = 0;
   private static boolean active;

   private HologramText() {
   }

   public static void beginFrame() {
      LINES.clear();
      active = screenFog();
   }

   public static boolean screenFog() {
      if (Wifi.modules() == null) {
         return false;
      }

      Atmosphere atmo = Wifi.modules().get(Atmosphere.class);
      Fog fog = Wifi.modules().get(Fog.class);
      return atmo != null && atmo.shouldRender() || fog != null && fog.shouldRender();
   }

   public static RenderLayer background(RenderLayer vanilla) {
      return active ? WorldPipelines.TEXT_BACKGROUND_NO_DEPTH_LAYER : vanilla;
   }

   public static void window(int w) {
      window = w;
   }

   public static int window() {
      return active ? window : 0;
   }

   public static void noteLabel(Text text, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType layer, int light) {
      if (active && window == 1 && text != null && matrix != null && !seeThrough(layer) && LINES.size() < 2048) {
         LINES.add(new HologramText.Line(text, null, x, y, color, shadow, new Matrix4f(matrix), layer, light));
      }
   }

   public static void noteText(OrderedText text, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType layer, int light) {
      if (active && window == 2 && text != null && matrix != null && LINES.size() < 2048) {
         LINES.add(new HologramText.Line(null, text, x, y, color, shadow, new Matrix4f(matrix), layer, light));
      }
   }

   private static boolean seeThrough(TextLayerType layer) {
      return layer == TextLayerType.field_33994;
   }

   public static void redraw() {
      if (!LINES.isEmpty()) {
         try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (veiled(mc)) {
               drawLines();
            } else {
               Mc.withoutFog(HologramText::drawLines);
            }
         } finally {
            LINES.clear();
         }
      }
   }

   private static void drawLines() {
      for (HologramText.Line l : LINES) {
         WorldText.add(l.text() != null ? l.text().asOrderedText() : l.ordered(), l.x(), l.y(), l.color(), l.shadow(), l.matrix(), l.layer(), 0, l.light());
      }

      WorldText.draw();
   }

   private static boolean veiled(MinecraftClient mc) {
      return mc.player != null && (mc.player.hasStatusEffect(StatusEffects.field_5919) || mc.player.hasStatusEffect(StatusEffects.field_38092));
   }

   @Environment(EnvType.CLIENT)
   private record Line(Text text, OrderedText ordered, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType layer, int light) {
   }
}
