package com.poppo.wifiVisuals.client.emotes;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class EmoteClip {
   private static final Map<String, EmoteClip.Info> LIST = new LinkedHashMap();
   private static final Map<String, EmoteClip> LOADED = new HashMap();
   static final int STRIDE = 8;
   public final String id;
   public final float loop;
   public final float intro;
   final String[] bones;
   final float[][] pivots;
   final float[][] props;
   private final float fps;
   private final short[][] introFrames;
   private final short[][] loopFrames;
   static final int[] CORNERS = new int[]{0, 2, 3, 1};
   static final float[][] NORMALS = new float[][]{
      {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}, {0.0F, 1.0F, 0.0F}, {0.0F, -1.0F, 0.0F}, {0.0F, 0.0F, 1.0F}, {0.0F, 0.0F, -1.0F}
   };

   public static synchronized List<EmoteClip.Info> list() {
      if (LIST.isEmpty()) {
         try {
            InputStream in = EmoteClip.class.getResourceAsStream("/assets/move-visuals/emotki/lista.json");

            try {
               if (in == null) {
                  throw new IOException("Missing list");
               }

               for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                  JsonObject o = e.getAsJsonObject();
                  String id = o.get("id").getAsString();
                  LIST.put(id, new EmoteClip.Info(id, o.get("name").getAsString()));
               }
            } catch (Throwable var6) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (in != null) {
               in.close();
            }
         } catch (IOException | RuntimeException e) {
            WifiVisualsClient.LOGGER.error("Could not load the emotes", e);
         }
      }

      return new ArrayList(LIST.values());
   }

   public static EmoteClip.Info info(String id) {
      list();
      return (EmoteClip.Info)LIST.get(id);
   }

   public static EmoteClip of(String id) {
      if (id != null && info(id) != null) {
         if (!LOADED.containsKey(id)) {
            EmoteClip c = null;

            try {
               c = new EmoteClip(id);
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.error("Could not load the emote {}", id, e);
            }

            LOADED.put(id, c);
         }

         return (EmoteClip)LOADED.get(id);
      } else {
         return null;
      }
   }

   public Identifier texture() {
      return WifiVisualsClient.id("textures/emotki/" + this.id + ".png");
   }

   private EmoteClip(String id) throws IOException {
      this.id = id;
      InputStream raw = EmoteClip.class.getResourceAsStream("/assets/move-visuals/emotki/" + id + ".bin");

      try {
         if (raw == null) {
            throw new IOException("Missing emote");
         }

         DataInputStream in = new DataInputStream(new BufferedInputStream(raw));
         if (in.readInt() != 1179408709) {
            throw new IOException("Not an emote");
         }

         this.loop = in.readFloat();
         this.intro = in.readFloat();
         this.fps = in.readFloat();
         in.readFloat();
         int n = in.readUnsignedShort();
         this.bones = new String[n];
         this.pivots = new float[n][3];

         for (int i = 0; i < n; i++) {
            this.bones[i] = in.readUTF();

            for (int k = 0; k < 3; k++) {
               this.pivots[i][k] = in.readFloat();
            }
         }

         List<List<Float>> v = new ArrayList();

         for (int i = 0; i < n; i++) {
            v.add(new ArrayList());
         }

         int count = in.readUnsignedShort();

         for (int i = 0; i < count; i++) {
            box(in, (List<Float>)v.get(in.readUnsignedShort()));
         }

         this.props = new float[n][];

         for (int i = 0; i < n; i++) {
            if (!((List)v.get(i)).isEmpty()) {
               this.props[i] = new float[((List)v.get(i)).size()];

               for (int k = 0; k < this.props[i].length; k++) {
                  this.props[i][k] = (Float)((List)v.get(i)).get(k);
               }
            }
         }

         this.introFrames = frames(in, n);
         this.loopFrames = frames(in, n);
      } catch (Throwable var10) {
         if (raw != null) {
            try {
               raw.close();
            } catch (Throwable var9) {
               var10.addSuppressed(var9);
            }
         }

         throw var10;
      }

      if (raw != null) {
         raw.close();
      }
   }

   private static short[][] frames(DataInputStream in, int bones) throws IOException {
      short[][] f = new short[in.readUnsignedShort()][bones * 7];

      for (short[] row : f) {
         for (int i = 0; i < row.length; i++) {
            row[i] = in.readShort();
         }
      }

      return f;
   }

   private static void box(DataInputStream in, List<Float> out) throws IOException {
      float[] b = new float[12];

      for (int i = 0; i < 12; i++) {
         b[i] = in.readFloat();
      }

      float x0 = b[0];
      float y0 = b[1];
      float z0 = b[2];
      float x1 = b[3];
      float y1 = b[4];
      float z1 = b[5];
      Matrix4f m = new Matrix4f()
         .translate(b[6], b[7], b[8])
         .rotateZYX((float)Math.toRadians(b[11]), (float)Math.toRadians(b[10]), (float)Math.toRadians(b[9]))
         .translate(-b[6], -b[7], -b[8]);
      float[][] sides = sides(x0, y0, z0, x1, y1, z1);
      Vector3f p = new Vector3f();

      for (int s = 0; s < 6; s++) {
         int turn = in.readByte();
         if (turn >= 0) {
            float u0 = in.readFloat();
            float v0 = in.readFloat();
            float u1 = in.readFloat();
            float v1 = in.readFloat();
            float[][] uv = new float[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}};

            while (turn > 0) {
               uv = new float[][]{uv[2], uv[0], uv[3], uv[1]};
               turn--;
            }

            for (int c : CORNERS) {
               m.transformPosition(p.set(sides[s][c * 3], sides[s][c * 3 + 1], sides[s][c * 3 + 2]));
               out.add(p.x);
               out.add(p.y);
               out.add(p.z);
               m.transformDirection(p.set(NORMALS[s]));
               out.add(p.x);
               out.add(p.y);
               out.add(p.z);
               out.add(uv[c][0]);
               out.add(uv[c][1]);
            }
         }
      }
   }

   static float[][] sides(float x0, float y0, float z0, float x1, float y1, float z1) {
      return new float[][]{
         {x1, y1, z1, x1, y1, z0, x1, y0, z1, x1, y0, z0},
         {x0, y1, z0, x0, y1, z1, x0, y0, z0, x0, y0, z1},
         {x0, y1, z0, x1, y1, z0, x0, y1, z1, x1, y1, z1},
         {x0, y0, z1, x1, y0, z1, x0, y0, z0, x1, y0, z0},
         {x0, y1, z1, x1, y1, z1, x0, y0, z1, x1, y0, z1},
         {x1, y1, z0, x0, y1, z0, x1, y0, z0, x0, y0, z0}
      };
   }

   int bone(String name) {
      for (int i = 0; i < this.bones.length; i++) {
         if (this.bones[i].equals(name)) {
            return i;
         }
      }

      return -1;
   }

   Matrix4f[] pose(double seconds) {
      double t = Math.max(0.0, seconds);
      boolean lead = t < this.intro;
      short[][] f = lead ? this.introFrames : this.loopFrames;
      double q = Math.min(f.length - 1, (lead ? t : (t - this.intro) % this.loop) * this.fps);
      int k = (int)q;
      float u = (float)(q - k);
      short[] a = f[k];
      short[] b = f[Math.min(k + 1, f.length - 1)];
      Matrix4f[] out = new Matrix4f[this.bones.length];

      for (int j = 0; j < out.length; j++) {
         int o = j * 7;
         float s = mix(a, b, o + 6, u) / 4096.0F;
         if (!(s <= 5.0E-4F)) {
            float[] p = this.pivots[j];
            float r = (float)Math.toRadians(0.03125);
            out[j] = new Matrix4f()
               .translate(p[0] + mix(a, b, o, u) / 64.0F, p[1] + mix(a, b, o + 1, u) / 64.0F, p[2] + mix(a, b, o + 2, u) / 64.0F)
               .rotateZYX(mix(a, b, o + 5, u) * r, mix(a, b, o + 4, u) * r, mix(a, b, o + 3, u) * r)
               .scale(s)
               .translate(-p[0], -p[1], -p[2]);
         }
      }

      return out;
   }

   private static float mix(short[] a, short[] b, int i, float u) {
      return a[i] + (b[i] - a[i]) * u;
   }

   @Environment(EnvType.CLIENT)
   public record Info(String id, String name) {
   }
}
