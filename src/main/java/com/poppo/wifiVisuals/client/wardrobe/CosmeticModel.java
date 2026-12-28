package com.poppo.wifiVisuals.client.wardrobe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.MeshGpu;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class CosmeticModel {
   private static final Map<String, CosmeticModel> LOADED = new HashMap();
   private static final int STRIDE = 8;
   public final String type;
   private final Identifier texture;
   private final Map<String, List<CosmeticModel.Node>> parts = new HashMap();
   private final List<CosmeticModel.Node> bones = new ArrayList();
   private MeshGpu.Mesh mesh;
   private boolean noMesh;
   static final String[] PARTS = new String[]{"", "ARM_L", "ARM_R", "LEG_L", "LEG_R", "WING_L", "WING_R"};
   private List<CosmeticModel.Node>[] byPart;

   public static CosmeticModel of(String id) {
      if (id == null) {
         return null;
      }

      CosmeticModel ready = (CosmeticModel)LOADED.get(id);
      if (ready != null) {
         return ready;
      }

      if (!LOADED.containsKey(id)) {
         CosmeticModel m = null;
         if (Wardrobe.item(id) != null) {
            try {
               m = new CosmeticModel(id);
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.error("Could not load the cosmetic {}", id, e);
            }
         }

         LOADED.put(id, m);
      }

      return (CosmeticModel)LOADED.get(id);
   }

   private CosmeticModel(String id) throws IOException {
      this.texture = WifiVisualsClient.id("textures/kosmetyki/" + id + ".png");
      InputStream in = CosmeticModel.class.getResourceAsStream("/assets/move-visuals/kosmetyki/" + id + ".json");

      try {
         if (in == null) {
            throw new IOException("Missing model");
         }

         JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
         this.type = o.get("typ").getAsString();
         float[] off = floats(o.getAsJsonArray("off"));
         float[] res = floats(o.getAsJsonArray("res"));

         for (JsonElement e : o.getAsJsonArray("tree")) {
            JsonObject g = e.getAsJsonObject();
            CosmeticModel.Node n = new CosmeticModel.Node(g, new float[3], res);
            n.x = n.x + off[0];
            n.y = n.y + off[1];
            n.z = n.z + off[2];
            n.settle();
            ((List)this.parts.computeIfAbsent(g.has("p") ? g.get("p").getAsString() : "", k -> new ArrayList())).add(n);
            n.number(this.bones);
         }
      } catch (Throwable var11) {
         if (in != null) {
            try {
               in.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }
         }

         throw var11;
      }

      if (in != null) {
         in.close();
      }
   }

   boolean has(int part) {
      if (this.byPart == null) {
         this.byPart = new List[PARTS.length];

         for (int i = 0; i < PARTS.length; i++) {
            this.byPart[i] = (List<CosmeticModel.Node>)this.parts.get(PARTS[i]);
         }
      }

      return this.byPart[part] != null;
   }

   void pose(float[] out, int part, Matrix4f base, float time) {
      if (this.has(part)) {
         List<CosmeticModel.Node> list = this.byPart[part];

         for (int i = 0; i < list.size(); i++) {
            ((CosmeticModel.Node)list.get(i)).pose(out, base, time);
         }
      }
   }

   int bones() {
      return this.bones.size();
   }

   MeshGpu.Mesh mesh() {
      if (this.mesh == null && !this.noMesh) {
         try {
            int size = 0;

            for (CosmeticModel.Node n : this.bones) {
               size += n.size / 8;
            }

            if (this.bones.size() <= 64 && size != 0) {
               float[] v = new float[size * 9];
               int o = 0;

               for (CosmeticModel.Node n : this.bones) {
                  for (int i = 0; i < n.size; i += 8) {
                     System.arraycopy(n.v, i, v, o, 8);
                     v[o + 8] = n.bone;
                     o += 9;
                  }
               }

               this.mesh = MeshGpu.upload(this.texture, v, size, this.bones.size());
            } else {
               this.noMesh = true;
            }
         } catch (RuntimeException | LinkageError e) {
            this.noMesh = true;
            MeshQueue.fail(e);
         }
      }

      return this.mesh;
   }

   void pose(float[] out, String part, Matrix4f base, float time) {
      List<CosmeticModel.Node> list = (List<CosmeticModel.Node>)this.parts.get(part);
      if (list != null) {
         for (CosmeticModel.Node n : list) {
            n.pose(out, base, time);
         }
      }
   }

   public RenderLayer layer() {
      return Mc.capeLayer(this.texture);
   }

   public boolean has(String part) {
      return this.parts.containsKey(part);
   }

   public void draw(VertexConsumer vc, String part, Matrix4f base, float time, int light) {
      List<CosmeticModel.Node> list = (List<CosmeticModel.Node>)this.parts.get(part);
      if (list != null) {
         for (CosmeticModel.Node n : list) {
            n.draw(vc, base, time, light);
         }
      }
   }

   private static float[] floats(JsonArray a) {
      float[] f = new float[a.size()];

      for (int i = 0; i < f.length; i++) {
         f[i] = a.get(i).getAsFloat();
      }

      return f;
   }

   private static float[][] keys(JsonObject a, String name) {
      if (!a.has(name)) {
         return null;
      }

      JsonArray list = a.getAsJsonArray(name);
      float[][] out = new float[list.size()][];

      for (int i = 0; i < out.length; i++) {
         out[i] = floats(list.get(i).getAsJsonArray());
      }

      return out;
   }

   private static void sample(float[][] keys, float t, Vector3f out) {
      float[] a = keys[0];
      float[] b = keys[keys.length - 1];

      for (float[] k : keys) {
         if (k[0] <= t) {
            a = k;
         }

         if (k[0] >= t) {
            b = k;
            break;
         }
      }

      float f = b[0] > a[0] ? (t - a[0]) / (b[0] - a[0]) : 0.0F;
      out.set(a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f, a[3] + (b[3] - a[3]) * f);
   }

   @Environment(EnvType.CLIENT)
   private static final class Move {
      final float length;
      final float[][] position;
      final float[][] rotation;
      final float[][] scale;

      Move(JsonObject a) {
         this.length = Math.max(0.05F, a.get("l").getAsFloat());
         this.position = CosmeticModel.keys(a, "p");
         this.rotation = CosmeticModel.keys(a, "r");
         this.scale = CosmeticModel.keys(a, "s");
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Node {
      float x;
      float y;
      float z;
      float rx;
      float ry;
      float rz;
      float[] v = new float[0];
      int size;
      int bone;
      List<CosmeticModel.Node> children = new ArrayList();
      final List<CosmeticModel.Move> moves = new ArrayList();
      private final Matrix4f at = new Matrix4f();
      private final Matrix4f local = new Matrix4f();
      private long localAt = -1L;

      Node(JsonObject g, float[] parent, float[] res) {
         float[] o = CosmeticModel.floats(g.getAsJsonArray("o"));
         this.x = o[0] - parent[0];
         this.y = o[1] - parent[1];
         this.z = o[2] - parent[2];
         if (g.has("r")) {
            float[] r = CosmeticModel.floats(g.getAsJsonArray("r"));
            this.rx = (float)Math.toRadians(r[0]);
            this.ry = (float)Math.toRadians(r[1]);
            this.rz = (float)Math.toRadians(r[2]);
         }

         if (g.has("a")) {
            for (JsonElement a : g.getAsJsonArray("a")) {
               this.moves.add(new CosmeticModel.Move(a.getAsJsonObject()));
            }
         }

         for (JsonElement e : g.getAsJsonArray("e")) {
            this.box(e.getAsJsonArray(), o, res);
         }

         for (JsonElement c : g.getAsJsonArray("c")) {
            this.children.add(new CosmeticModel.Node(c.getAsJsonObject(), o, res));
         }
      }

      Matrix4f rest(Matrix4f m) {
         return m.translate(this.x, this.y, this.z).rotateZYX(this.rz, this.ry, this.rx);
      }

      void settle() {
         List<CosmeticModel.Node> moving = new ArrayList();

         for (CosmeticModel.Node c : this.children) {
            c.settle();
            if (c.moves.isEmpty() && c.children.isEmpty()) {
               Matrix4f m = c.rest(new Matrix4f());
               Vector3f p = new Vector3f();
               this.grow(c.size);

               for (int i = 0; i < c.size; i += 8) {
                  m.transformPosition(p.set(c.v[i], c.v[i + 1], c.v[i + 2]));
                  this.v[this.size] = p.x;
                  this.v[this.size + 1] = p.y;
                  this.v[this.size + 2] = p.z;
                  m.transformDirection(p.set(c.v[i + 3], c.v[i + 4], c.v[i + 5]));
                  this.v[this.size + 3] = p.x;
                  this.v[this.size + 4] = p.y;
                  this.v[this.size + 5] = p.z;
                  this.v[this.size + 6] = c.v[i + 6];
                  this.v[this.size + 7] = c.v[i + 7];
                  this.size += 8;
               }
            } else {
               moving.add(c);
            }
         }

         this.children = moving;
         this.v = Arrays.copyOf(this.v, this.size);
      }

      void number(List<CosmeticModel.Node> all) {
         this.bone = all.size();
         all.add(this);

         for (CosmeticModel.Node c : this.children) {
            c.number(all);
         }
      }

      void pose(float[] out, Matrix4f base, float time) {
         this.place(base, time);
         if (this.size > 0) {
            MeshQueue.row(out, this.bone, this.at);
         }

         for (int i = 0; i < this.children.size(); i++) {
            ((CosmeticModel.Node)this.children.get(i)).pose(out, this.at, time);
         }
      }

      private void grow(int more) {
         if (this.size + more > this.v.length) {
            this.v = Arrays.copyOf(this.v, Math.max(this.size + more, this.v.length * 2));
         }
      }

      private void box(JsonArray b, float[] o, float[] res) {
         float[] f = new float[13];

         for (int i = 0; i < 13; i++) {
            f[i] = b.get(i).getAsFloat();
         }

         float g = f[12];
         float[] lo = new float[3];
         float[] hi = new float[3];

         for (int i = 0; i < 3; i++) {
            float s = f[i + 3] - f[i] + 2.0F * g;
            float mid = (f[i] + f[i + 3]) / 2.0F - f[i + 6];
            if (s == 0.0F) {
               s = 0.001F;
            }

            lo[i] = mid - s / 2.0F;
            hi[i] = mid + s / 2.0F;
         }

         Matrix4f m = new Matrix4f()
            .translate(f[6] - o[0], f[7] - o[1], f[8] - o[2])
            .rotateZYX((float)Math.toRadians(f[11]), (float)Math.toRadians(f[10]), (float)Math.toRadians(f[9]));
         float x0 = lo[0];
         float y0 = lo[1];
         float z0 = lo[2];
         float x1 = hi[0];
         float y1 = hi[1];
         float z1 = hi[2];
         float[][] sides = new float[][]{
            {x1, y1, z1, x1, y1, z0, x1, y0, z1, x1, y0, z0},
            {x0, y1, z0, x0, y1, z1, x0, y0, z0, x0, y0, z1},
            {x0, y1, z0, x1, y1, z0, x0, y1, z1, x1, y1, z1},
            {x0, y0, z1, x1, y0, z1, x0, y0, z0, x1, y0, z0},
            {x0, y1, z1, x1, y1, z1, x0, y0, z1, x1, y0, z1},
            {x1, y1, z0, x0, y1, z0, x1, y0, z0, x0, y0, z0}
         };
         float[][] normals = new float[][]{
            {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}
         };
         JsonArray uvs = b.get(13).getAsJsonArray();
         Vector3f p = new Vector3f();

         for (int s = 0; s < 6; s++) {
            if (uvs.get(s).isJsonArray()) {
               float[] q = CosmeticModel.floats(uvs.get(s).getAsJsonArray());
               float[][] uv = new float[][]{{q[0], q[1]}, {q[2], q[1]}, {q[0], q[3]}, {q[2], q[3]}};

               for (int r = Math.round(q[4]); r > 0; r -= 90) {
                  uv = new float[][]{uv[2], uv[0], uv[3], uv[1]};
               }

               this.grow(32);

               for (int c : new int[]{0, 2, 3, 1}) {
                  m.transformPosition(p.set(sides[s][c * 3], sides[s][c * 3 + 1], sides[s][c * 3 + 2]));
                  this.v[this.size++] = p.x;
                  this.v[this.size++] = p.y;
                  this.v[this.size++] = p.z;
                  m.transformDirection(p.set(normals[s]));
                  this.v[this.size++] = p.x;
                  this.v[this.size++] = p.y;
                  this.v[this.size++] = p.z;
                  this.v[this.size++] = uv[c][0] / res[0];
                  this.v[this.size++] = uv[c][1] / res[1];
               }
            }
         }
      }

      private void place(Matrix4f base, float time) {
         long now = this.moves.isEmpty() ? 0L : (long)(time * 240.0F);
         if (now != this.localAt) {
            this.localAt = now;
            this.move(this.local.identity(), time);
         }

         base.mulAffine(this.local, this.at);
      }

      private void move(Matrix4f at, float time) {
         if (this.moves.isEmpty()) {
            this.rest(at);
         } else {
            float px = this.x;
            float py = this.y;
            float pz = this.z;
            float ax = this.rx;
            float ay = this.ry;
            float az = this.rz;
            float sx = 1.0F;
            float sy = 1.0F;
            float sz = 1.0F;
            Vector3f k = new Vector3f();

            for (CosmeticModel.Move m : this.moves) {
               float t = time % m.length;
               if (m.position != null) {
                  CosmeticModel.sample(m.position, t, k);
                  px -= k.x;
                  py += k.y;
                  pz += k.z;
               }

               if (m.rotation != null) {
                  CosmeticModel.sample(m.rotation, t, k);
                  ax -= (float)Math.toRadians(k.x);
                  ay -= (float)Math.toRadians(k.y);
                  az += (float)Math.toRadians(k.z);
               }

               if (m.scale != null) {
                  CosmeticModel.sample(m.scale, t, k);
                  sx = Math.max(k.x, 1.0E-4F);
                  sy = Math.max(k.y, 1.0E-4F);
                  sz = Math.max(k.z, 1.0E-4F);
               }
            }

            at.translate(px, py, pz).rotateZYX(az, ay, ax).scale(sx, sy, sz);
         }
      }

      void draw(VertexConsumer vc, Matrix4f base, float time, int light) {
         this.place(base, time);
         float m00 = this.at.m00();
         float m01 = this.at.m01();
         float m02 = this.at.m02();
         float m10 = this.at.m10();
         float m11 = this.at.m11();
         float m12 = this.at.m12();
         float m20 = this.at.m20();
         float m21 = this.at.m21();
         float m22 = this.at.m22();
         float m30 = this.at.m30();
         float m31 = this.at.m31();
         float m32 = this.at.m32();

         for (int i = 0; i < this.size; i += 8) {
            float a = this.v[i];
            float b = this.v[i + 1];
            float c = this.v[i + 2];
            float d = this.v[i + 3];
            float e = this.v[i + 4];
            float f = this.v[i + 5];
            float nx = d * m00 + e * m10 + f * m20;
            float ny = d * m01 + e * m11 + f * m21;
            float nz = d * m02 + e * m12 + f * m22;
            float n = (float)(1.0 / Math.sqrt(Math.max(1.0E-12, nx * nx + ny * ny + nz * nz)));
            vc.vertex(a * m00 + b * m10 + c * m20 + m30, a * m01 + b * m11 + c * m21 + m31, a * m02 + b * m12 + c * m22 + m32)
               .color(-1)
               .texture(this.v[i + 6], this.v[i + 7])
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(light)
               .normal(nx * n, ny * n, nz * n);
         }

         for (CosmeticModel.Node c : this.children) {
            c.draw(vc, this.at, time, light);
         }
      }
   }
}
