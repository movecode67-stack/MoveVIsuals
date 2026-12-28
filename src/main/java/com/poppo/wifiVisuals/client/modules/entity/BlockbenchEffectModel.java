package com.poppo.wifiVisuals.client.modules.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.compat.Mc;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class BlockbenchEffectModel {
   private static final float UNIT = 0.0625F;
   private static final String[] FACE_NAMES = new String[]{"north", "east", "south", "west", "up", "down"};
   private static final int[][] CORNERS = new int[][]{{3, 2, 0, 1}, {7, 3, 1, 5}, {6, 7, 5, 4}, {2, 6, 4, 0}, {2, 3, 7, 6}, {4, 5, 1, 0}};
   private final Identifier texture;
   private final Map<String, BlockbenchEffectModel.Part> parts;

   BlockbenchEffectModel(String name) {
      this("effects", name);
   }

   public BlockbenchEffectModel(String directory, String name) {
      this.texture = Identifier.of("move-visuals", "textures/" + directory + "/" + name + ".png");
      this.parts = bake("/assets/move-visuals/models/" + directory + "/" + name + ".bbmodel");
   }

   public RenderLayer layer() {
      return Mc.capeLayer(this.texture);
   }

   public RenderLayer translucentLayer() {
      return Mc.skinLayer(this.texture);
   }

   public BlockbenchEffectModel.Part part(String name) {
      BlockbenchEffectModel.Part part = (BlockbenchEffectModel.Part)this.parts.get(name);
      if (part == null) {
         throw new IllegalStateException("Missing Blockbench model part: " + name);
      } else {
         return part;
      }
   }

   public Map<String, BlockbenchEffectModel.Part> parts() {
      return this.parts;
   }

   private static Map<String, BlockbenchEffectModel.Part> bake(String resource) {
      try {
         InputStream input = BlockbenchEffectModel.class.getResourceAsStream(resource);

         Map var23;
         try {
            if (input == null) {
               throw new IOException("Missing " + resource);
            }

            JsonObject model = JsonParser.parseReader(new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject resolution = model.getAsJsonObject("resolution");
            float width = resolution.get("width").getAsFloat();
            float height = resolution.get("height").getAsFloat();
            Map<String, JsonObject> elements = new HashMap();

            for (JsonElement e : model.getAsJsonArray("elements")) {
               JsonObject cube = e.getAsJsonObject();
               elements.put(cube.get("uuid").getAsString(), cube);
            }

            JsonArray clips = model.getAsJsonArray("animations");
            JsonObject clip = resource.contains("/cosmetics/") && clips != null && !clips.isEmpty() ? clips.get(0).getAsJsonObject() : null;
            Map<String, BlockbenchEffectModel.Part> parts = new HashMap();

            for (JsonElement e : model.getAsJsonArray("outliner")) {
               JsonObject group = e.getAsJsonObject();
               Vector3f origin = vector(group.getAsJsonArray("origin"));
               List<BlockbenchEffectModel.Vertex> vertices = new ArrayList();

               for (JsonElement child : group.getAsJsonArray("children")) {
                  bakeCube((JsonObject)elements.get(child.getAsString()), origin, width, height, vertices);
               }

               parts.put(
                  group.get("name").getAsString(),
                  new BlockbenchEffectModel.Part(origin, vertices, clip == null ? null : Keyframes.read(clip, group.get("uuid").getAsString()))
               );
            }

            var23 = Map.copyOf(parts);
         } catch (Throwable var18) {
            if (input != null) {
               try {
                  input.close();
               } catch (Throwable var17) {
                  var18.addSuppressed(var17);
               }
            }

            throw var18;
         }

         if (input != null) {
            input.close();
         }

         return var23;
      } catch (IOException e) {
         throw new IllegalStateException("Cannot load effect model " + resource, e);
      }
   }

   private static void bakeCube(JsonObject cube, Vector3f origin, float width, float height, List<BlockbenchEffectModel.Vertex> result) {
      Vector3f from = vector(cube.getAsJsonArray("from"));
      Vector3f to = vector(cube.getAsJsonArray("to"));
      Vector3f pivot = vector(cube.getAsJsonArray("origin"));
      Vector3f angle = cube.has("rotation") ? vector(cube.getAsJsonArray("rotation")).mul((float) (Math.PI / 180.0)) : new Vector3f();
      Quaternionf rotation = new Quaternionf().rotationXYZ(angle.x, angle.y, angle.z);
      JsonObject faces = cube.getAsJsonObject("faces");
      Vector3f position = new Vector3f();

      for (int i = 0; i < FACE_NAMES.length; i++) {
         JsonObject face = faces.getAsJsonObject(FACE_NAMES[i]);
         if (!face.get("texture").isJsonNull()) {
            JsonArray uv = face.getAsJsonArray("uv");
            float u0 = uv.get(0).getAsFloat() / width;
            float v0 = uv.get(1).getAsFloat() / height;
            float u1 = uv.get(2).getAsFloat() / width;
            float v1 = uv.get(3).getAsFloat() / height;

            for (int j = 0; j < 4; j++) {
               int corner = CORNERS[i][j];
               position.set((corner & 1) == 0 ? from.x : to.x, (corner & 2) == 0 ? from.y : to.y, (corner & 4) == 0 ? from.z : to.z);
               rotation.transform(position.sub(pivot)).add(pivot).sub(origin).mul(0.0625F);
               result.add(new BlockbenchEffectModel.Vertex(position.x, position.y, position.z, j != 0 && j != 3 ? u1 : u0, j < 2 ? v0 : v1));
            }
         }
      }
   }

   private static Vector3f vector(JsonArray a) {
      return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat());
   }

   @Environment(EnvType.CLIENT)
   public static final class Part {
      final float x;
      final float y;
      final float z;
      private final List<BlockbenchEffectModel.Vertex> vertices;
      private final Keyframes clip;

      public void animate(Matrix4f pose, double seconds) {
         if (this.clip != null && Double.isFinite(seconds)) {
            this.clip.pose(pose, seconds);
         }
      }

      private Part(Vector3f origin, List<BlockbenchEffectModel.Vertex> vertices, Keyframes clip) {
         this.clip = clip;
         this.x = (origin.x - 8.0F) * 0.0625F;
         this.y = origin.y * 0.0625F;
         this.z = (origin.z - 8.0F) * 0.0625F;
         this.vertices = List.copyOf(vertices);
      }

      void draw(VertexConsumer target, Vec3d camera, double x, double y, double z, float yaw, float pitch, float roll, float width, float height, int tint) {
         Quaternionf rotation = new Quaternionf().rotationYXZ(yaw, pitch, roll);
         Vector3f[] at = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
         float cx = (float)(x - camera.x);
         float cy = (float)(y - camera.y);
         float cz = (float)(z - camera.z);

         for (int i = 0; i + 3 < this.vertices.size(); i += 4) {
            for (int j = 0; j < 4; j++) {
               BlockbenchEffectModel.Vertex p = (BlockbenchEffectModel.Vertex)this.vertices.get(i + j);
               rotation.transform(at[j].set(p.x * width, p.y * height, p.z * width)).add(cx, cy, cz);
            }

            this.face(target, i, at, tint);
         }
      }

      private void face(VertexConsumer target, int first, Vector3f[] at, int tint) {
         float normal = Mc.litNormal(front(at[0], at[1], at[2]));

         for (int j = 0; j < 4; j++) {
            BlockbenchEffectModel.Vertex p = (BlockbenchEffectModel.Vertex)this.vertices.get(first + j);
            target.vertex(at[j].x, at[j].y, at[j].z)
               .color(tint)
               .texture(p.u, p.v)
               .overlay(OverlayTexture.DEFAULT_UV)
               .light(15728880)
               .normal(0.0F, normal, 0.0F);
         }
      }

      private static boolean front(Vector3f a, Vector3f b, Vector3f c) {
         float ux = b.x - a.x;
         float uy = b.y - a.y;
         float uz = b.z - a.z;
         float vx = c.x - a.x;
         float vy = c.y - a.y;
         float vz = c.z - a.z;
         return (uy * vz - uz * vy) * a.x + (uz * vx - ux * vz) * a.y + (ux * vy - uy * vx) * a.z < 0.0F;
      }

      public void drawPosed(VertexConsumer target, Matrix4f head, Matrix4f pose, int tint) {
         pose.translateLocal(this.x, this.y, this.z).mulLocal(head);
         Vector3f[] at = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};

         for (int i = 0; i + 3 < this.vertices.size(); i += 4) {
            for (int j = 0; j < 4; j++) {
               BlockbenchEffectModel.Vertex p = (BlockbenchEffectModel.Vertex)this.vertices.get(i + j);
               pose.transformPosition(at[j].set(p.x, p.y, p.z));
            }

            this.face(target, i, at, tint);
         }
      }

      public void draw(VertexConsumer target, Vec3d origin, Vec3d right, Vec3d up, Vec3d forward, double scale, int tint) {
         double rx = right.x * scale;
         double ry = right.y * scale;
         double rz = right.z * scale;
         double ux = up.x * scale;
         double uy = up.y * scale;
         double uz = up.z * scale;
         double fx = forward.x * scale;
         double fy = forward.y * scale;
         double fz = forward.z * scale;
         Vector3f[] at = new Vector3f[]{new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};

         for (int i = 0; i + 3 < this.vertices.size(); i += 4) {
            for (int j = 0; j < 4; j++) {
               BlockbenchEffectModel.Vertex p = (BlockbenchEffectModel.Vertex)this.vertices.get(i + j);
               at[j]
                  .set(
                     (float)(origin.x + rx * p.x + ux * p.y + fx * p.z),
                     (float)(origin.y + ry * p.x + uy * p.y + fy * p.z),
                     (float)(origin.z + rz * p.x + uz * p.y + fz * p.z)
                  );
            }

            this.face(target, i, at, tint);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Vertex(float x, float y, float z, float u, float v) {
   }
}
