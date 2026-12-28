package com.poppo.wifiVisuals.client.render.world.fx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public final class MobMesh {
   final List<MobMesh.Quad> quads = new ArrayList();
   int boxes;
   private final Map<String, VertexConsumer> layers = new HashMap();
   private static final Pattern TEXTURE = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]*textures/[a-z0-9_./-]+");

   public VertexConsumer of(Object layer) {
      return (VertexConsumer)this.layers.computeIfAbsent(String.valueOf(layer), name -> new MobMesh.Faces(texture(name)));
   }

   public VertexConsumer texture(Identifier texture) {
      return new MobMesh.Faces(texture);
   }

   private static Identifier texture(String layer) {
      if (!layer.contains("glint") && !layer.contains("energy_swirl") && !layer.contains("shadow") && (!layer.contains("text") || !layer.contains("font"))) {
         Matcher m = TEXTURE.matcher(layer);
         return m.find() && !m.group().contains(":textures/atlas/") ? Identifier.tryParse(m.group()) : null;
      } else {
         return null;
      }
   }

   @Environment(EnvType.CLIENT)
   private final class Faces implements VertexConsumer {
      private final Identifier texture;
      private float[] at = new float[12];
      private float[] uv = new float[8];
      private int corner = -1;
      private int tint = -1;
      private float nx;
      private float ny;
      private float nz;
      private final List<float[]> corners = new ArrayList();

      Faces(Identifier texture) {
         this.texture = texture;
      }

      public VertexConsumer vertex(float x, float y, float z) {
         this.corner++;
         this.at[this.corner * 3] = -x;
         this.at[this.corner * 3 + 1] = y;
         this.at[this.corner * 3 + 2] = z;
         return this;
      }

      public VertexConsumer color(int r, int g, int b, int a) {
         this.tint = a << 24 | r << 16 | g << 8 | b;
         return this;
      }

      public VertexConsumer color(int argb) {
         this.tint = argb;
         return this;
      }

      public VertexConsumer texture(float u, float v) {
         this.uv[this.corner * 2] = u;
         this.uv[this.corner * 2 + 1] = v;
         return this;
      }

      public VertexConsumer overlay(int u, int v) {
         return this;
      }

      public VertexConsumer light(int u, int v) {
         return this;
      }

      public VertexConsumer normal(float x, float y, float z) {
         this.nx = -x;
         this.ny = y;
         this.nz = z;
         if (this.corner == 3) {
            if (this.texture != null) {
               MobMesh.this.quads.add(new MobMesh.Quad(this.texture, this.at, this.uv, this.nx, this.ny, this.nz, this.tint, this.box()));
            }

            this.at = new float[12];
            this.uv = new float[8];
            this.corner = -1;
         }

         return this;
      }

      private int box() {
         int shared = 0;

         for (int i = 0; i < 4; i++) {
            if (this.known(i)) {
               shared++;
            }
         }

         if (shared < 2) {
            this.corners.clear();
            MobMesh.this.boxes++;
         }

         for (int i = 0; i < 4; i++) {
            if (!this.known(i)) {
               this.corners.add(new float[]{this.at[i * 3], this.at[i * 3 + 1], this.at[i * 3 + 2]});
            }
         }

         return MobMesh.this.boxes - 1;
      }

      private boolean known(int i) {
         for (float[] c : this.corners) {
            if (Math.abs(c[0] - this.at[i * 3]) + Math.abs(c[1] - this.at[i * 3 + 1]) + Math.abs(c[2] - this.at[i * 3 + 2]) < 1.0E-4F) {
               return true;
            }
         }

         return false;
      }

      public VertexConsumer lineWidth(float width) {
         return this;
      }
   }

   @Environment(EnvType.CLIENT)
   record Quad(Identifier texture, float[] at, float[] uv, float nr, float nu, float nf, int tint, int box) {
   }
}
