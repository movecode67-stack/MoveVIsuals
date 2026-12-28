package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class WorldText {
   private WorldText() {
   }

   public static void draw(VertexConsumer vc, SdfFont font, String s, float x, float y, float z, float size, Vector3f right, Vector3f up, int color) {
      float w = font.width(s, size);
      float cap = font.cap() * size;
      float pen = -w / 2.0F;
      char prev = 0;

      for (int i = 0; i < s.length(); i++) {
         char ch = s.charAt(i);
         if (prev != 0) {
            pen += font.kern(prev, ch) * size;
         }

         SdfFont.Glyph g = font.glyph(ch);
         if (g.visible()) {
            float gx0 = pen + g.pl() * size;
            float gx1 = gx0 + g.pw() * size;
            float gy1 = g.pt() * size - cap / 2.0F;
            float gy0 = gy1 - g.ph() * size;
            corner(vc, x, y, z, right, up, gx0, gy0, g.u0(), g.v1(), color);
            corner(vc, x, y, z, right, up, gx0, gy1, g.u0(), g.v0(), color);
            corner(vc, x, y, z, right, up, gx1, gy1, g.u1(), g.v0(), color);
            corner(vc, x, y, z, right, up, gx1, gy0, g.u1(), g.v1(), color);
         }

         pen += g.adv() * size;
         prev = ch;
      }
   }

   private static void corner(VertexConsumer vc, float x, float y, float z, Vector3f right, Vector3f up, float lx, float ly, float u, float v, int color) {
      vc.vertex(x + right.x * lx + up.x * ly, y + right.y * lx + up.y * ly, z + right.z * lx + up.z * ly).texture(u, v).color(color);
   }
}
