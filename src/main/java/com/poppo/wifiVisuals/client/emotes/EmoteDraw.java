package com.poppo.wifiVisuals.client.emotes;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.WorldText;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.modules.client.WifiBadge;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.wardrobe.CosmeticDraw;
import com.poppo.wifiVisuals.client.wardrobe.MeshQueue;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class EmoteDraw {
   private static final Map<RenderLayer, WorldDraw.Batch> BATCHES = new HashMap();

   private EmoteDraw() {
   }

   private static WorldDraw.Batch batch(RenderLayer layer) {
      if (BATCHES.size() > 80) {
         BATCHES.clear();
      }

      return (WorldDraw.Batch)BATCHES.computeIfAbsent(layer, l -> new WorldDraw.Batch(l, 65536));
   }

   private static EmoteDraw.Limb[] limbs(boolean slim, boolean elbows, boolean knees, boolean ends) {
      float a = slim ? 7.0F : 8.0F;
      float ay = elbows ? 17.8F : 12.0F;
      float ly = ends ? 6.74F : (knees ? 5.7F : 0.0F);
      float fy = ends ? 13.8F : 12.0F;
      float sy = ends ? 1.8F : 0.0F;
      float st = ends ? 7.23F : 6.3F;
      return new EmoteDraw.Limb[]{
         new EmoteDraw.Limb("head", -4.0F, 24.0F, 4.0F, 32.0F, 4.0F, 0, 0, 32, 0, 0.5F, 32.0F, 24.0F, PlayerModelPart.field_7563),
         new EmoteDraw.Limb("body", -4.0F, 12.0F, 4.0F, 24.0F, 2.0F, 16, 16, 16, 32, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7564),
         new EmoteDraw.Limb("right_arm", -a, ay, -4.0F, 24.0F, 2.0F, 40, 16, 40, 32, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7570),
         new EmoteDraw.Limb("left_arm", 4.0F, ay, a, 24.0F, 2.0F, 32, 48, 48, 48, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7568),
         new EmoteDraw.Limb("right_leg", -3.99F, ly, -0.01F, 12.0F, 2.0F, 0, 16, 0, 32, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7565),
         new EmoteDraw.Limb("left_leg", 0.01F, ly, 3.99F, 12.0F, 2.0F, 16, 48, 0, 48, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7566),
         new EmoteDraw.Limb("right_forearm", -a, fy, -4.0F, 18.2F, 2.0F, 40, 16, 40, 32, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7570),
         new EmoteDraw.Limb("left_forearm", 4.0F, fy, a, 18.2F, 2.0F, 32, 48, 48, 48, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7568),
         new EmoteDraw.Limb("right_shin", -3.99F, sy, -0.01F, st, 2.0F, 0, 16, 0, 32, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7565),
         new EmoteDraw.Limb("left_shin", 0.01F, sy, 3.99F, st, 2.0F, 16, 48, 0, 48, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7566),
         new EmoteDraw.Limb("right_hand", -a, 12.0F, -4.0F, 14.14F, 2.0F, 40, 16, 40, 32, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7570),
         new EmoteDraw.Limb("left_hand", 4.0F, 12.0F, a, 14.14F, 2.0F, 32, 48, 48, 48, 0.25F, 24.0F, 12.0F, PlayerModelPart.field_7568),
         new EmoteDraw.Limb("right_foot", -3.99F, 0.0F, -0.01F, 2.14F, 2.0F, 0, 16, 0, 32, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7565),
         new EmoteDraw.Limb("left_foot", 0.01F, 0.0F, 3.99F, 2.14F, 2.0F, 16, 48, 0, 48, 0.24F, 12.0F, 0.0F, PlayerModelPart.field_7566)
      };
   }

   private static float[] joint(String bone, boolean ends) {
      return switch (bone) {
         case "head" -> new float[]{0.0F, 24.0F, 0.0F};
         case "body" -> new float[]{0.0F, 12.0F, 0.0F};
         case "right_arm" -> new float[]{-6.0F, 22.0F, 0.0F};
         case "left_arm" -> new float[]{6.0F, 22.0F, 0.0F};
         case "right_leg" -> new float[]{-2.0F, 12.0F, 0.0F};
         case "left_leg" -> new float[]{2.0F, 12.0F, 0.0F};
         case "right_forearm" -> new float[]{-6.0F, 18.0F, 0.0F};
         case "left_forearm" -> new float[]{6.0F, 18.0F, 0.0F};
         case "right_shin" -> new float[]{-2.0F, ends ? 7.0F : 6.0F, 0.0F};
         case "right_hand" -> new float[]{-6.0F, 14.0F, 0.0F};
         case "left_hand" -> new float[]{6.0F, 14.0F, 0.0F};
         case "right_foot" -> new float[]{-2.0F, 2.0F, 0.0F};
         case "left_foot" -> new float[]{2.0F, 2.0F, 0.0F};
         default -> new float[]{2.0F, ends ? 7.0F : 6.0F, 0.0F};
      };
   }

   private static boolean ends(EmoteClip c) {
      return c.bone("left_foot") >= 0;
   }

   private static Matrix4f body(EmoteClip c, Matrix4f[] pose, String bone) {
      int i = c.bone(bone);
      boolean ends = ends(c);
      if (i >= 0 && pose[i] != null && (ends || !bone.endsWith("_hand") && !bone.endsWith("_foot"))) {
         float[] p = c.pivots[i];
         float[] j = joint(bone, ends);
         return new Matrix4f(pose[i]).translate(p[0] - j[0], p[1] - j[1], p[2] - j[2]);
      } else {
         return null;
      }
   }

   static void draw(PlayerEntity p, EmoteClip clip, double seconds, float yaw, float tickDelta, boolean label) {
      Identifier skin = Mc.skinTexture(p);
      if (skin != null && !p.isInvisible() && !p.isSpectator()) {
         WorldDraw.beginFrame();
         Vec3d cam = WorldDraw.camera();
         Vec3d feet = p.getLerpedPos(tickDelta);
         float size = p.getScale() * 0.9375F / 16.0F;
         Matrix4f root = new Matrix4f()
            .translate((float)(feet.x - cam.x), (float)(feet.y - cam.y), (float)(feet.z - cam.z))
            .rotateY((float)Math.toRadians(-yaw))
            .scale(size);
         int light = light(p);
         Matrix4f[] pose = clip.pose(seconds);
         WorldDraw.Batch b = batch(Mc.skinLayer(skin));
         EmoteDraw.Limb[] limbs = limbs(Mc.slimSkin(p), clip.bone("left_forearm") >= 0, clip.bone("left_shin") >= 0, ends(clip));

         for (int layer = 0; layer < 2; layer++) {
            for (EmoteDraw.Limb l : limbs) {
               Matrix4f m = body(clip, pose, l.bone);
               if (m != null && (layer != 1 || Mc.partVisible(p, l.part))) {
                  limb(b.begin(), new Matrix4f(root).mul(m), l, layer == 1, light);
               }
            }
         }

         b.draw();
         WorldDraw.Batch things = null;

         for (int i = 0; i < clip.bones.length; i++) {
            if (clip.props[i] != null && pose[i] != null) {
               if (things == null) {
                  things = batch(Mc.capeLayer(clip.texture()));
               }

               props(things.begin(), root, pose[i], clip.props[i], light);
            }
         }

         if (things != null) {
            things.draw();
         }

         CosmeticDraw.posed(new CosmeticDraw.Sink() {
            @Override
            public void draw(RenderLayer layer, Consumer<VertexConsumer> shape) {
               WorldDraw.Batch c = EmoteDraw.batch(layer);
               shape.accept(c.begin());
               c.draw();
            }

            @Override
            public Object key() {
               return EmoteDraw.class;
            }

            @Override
            public void flush(RenderLayer any) {
               Mc.drawInWorld(() -> MeshQueue.flush(EmoteDraw.class));
            }
         }, bone -> {
            Matrix4f mx = bone == null ? new Matrix4f() : body(clip, pose, bone);
            return mx == null ? null : new Matrix4f(root).mul(mx);
         }, light, p);
         if (label) {
            label(p, feet.subtract(cam), light);
         }
      }
   }

   private static int light(PlayerEntity p) {
      ClientWorld world = MinecraftClient.getInstance().world;
      if (world != null && Stage.current() == null) {
         BlockPos at = BlockPos.ofFloored(p.getX(), p.getEyeY(), p.getZ());
         return world.getLightLevel(LightType.field_9282, at) << 4 | world.getLightLevel(LightType.field_9284, at) << 20;
      } else {
         return 15728880;
      }
   }

   private static void limb(VertexConsumer vc, Matrix4f m, EmoteDraw.Limb l, boolean over, int light) {
      float g = over ? l.grow : 0.0F;
      int w = Math.round(l.x1 - l.x0);
      int d = Math.round(l.z * 2.0F);
      int u = over ? l.ou : l.u;
      int v = over ? l.ov : l.v;
      float vt = v + d + (l.top - l.y1);
      float vb = v + d + (l.top - l.y0);
      boolean cutTop = l.y1 < l.top - 0.01F;
      boolean cutBottom = l.y0 > l.bottom + 0.01F;
      float[][] s = EmoteClip.sides(l.x0 - g, l.y0 - (cutBottom ? 0.0F : g), -l.z - g, l.x1 + g, l.y1 + (cutTop ? 0.0F : g), l.z + g);
      float[][] uv = new float[][]{
         {u + d + w, vt, u + d + w + d, vb},
         {u, vt, u + d, vb},
         cutTop ? new float[]{u + d, vt, u + d + w, vt + 1.0F} : new float[]{u + d, v, u + d + w, v + d},
         cutBottom ? new float[]{u + d, vb - 1.0F, u + d + w, vb} : new float[]{u + d + w, v + d, u + d + w + w, v},
         {u + d, vt, u + d + w, vb},
         {u + d + w + d, vt, u + d + w + d + w, vb}
      };
      Vector3f p = new Vector3f();
      Vector3f n = new Vector3f();

      for (int f = 0; f < 6; f++) {
         if (!over || (f != 2 || !cutTop) && (f != 3 || !cutBottom)) {
            m.transformDirection(n.set(EmoteClip.NORMALS[f])).normalize();

            for (int c : EmoteClip.CORNERS) {
               m.transformPosition(p.set(s[f][c * 3], s[f][c * 3 + 1], s[f][c * 3 + 2]));
               vertex(vc, p, (c & 1) == 0 ? uv[f][0] / 64.0F : uv[f][2] / 64.0F, c < 2 ? uv[f][1] / 64.0F : uv[f][3] / 64.0F, n, light);
            }
         }
      }
   }

   private static void vertex(VertexConsumer vc, Vector3f p, float u, float v, Vector3f n, int light) {
      vc.vertex(p.x, p.y, p.z).color(-1).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(n.x, n.y, n.z);
   }

   private static void props(VertexConsumer vc, Matrix4f root, Matrix4f bone, float[] v, int light) {
      int st = 8;
      Vector3f p = new Vector3f();
      Vector3f n = new Vector3f();
      float[][] in = new float[4][5];
      float[][] out = new float[8][5];

      for (int q = 0; q < v.length; q += 32) {
         int under = 0;

         for (int c = 0; c < 4; c++) {
            int o = q + c * 8;
            bone.transformPosition(p.set(v[o], v[o + 1], v[o + 2]));
            in[c][0] = p.x;
            in[c][1] = p.y;
            in[c][2] = p.z;
            in[c][3] = v[o + 6];
            in[c][4] = v[o + 7];
            if (p.y < 0.0F) {
               under++;
            }
         }

         if (under != 4) {
            bone.transformDirection(n.set(v[q + 3], v[q + 4], v[q + 5]));
            root.transformDirection(n);
            if (!(n.lengthSquared() < 1.0E-12F)) {
               n.normalize();
               int count = 0;
               if (under == 0) {
                  for (float[] c : in) {
                     System.arraycopy(c, 0, out[count++], 0, 5);
                  }
               } else {
                  for (int c = 0; c < 4; c++) {
                     float[] a = in[c];
                     float[] b = in[c + 1 & 3];
                     if (a[1] >= 0.0F) {
                        System.arraycopy(a, 0, out[count++], 0, 5);
                     }

                     if (a[1] >= 0.0F != b[1] >= 0.0F) {
                        float k = a[1] / (a[1] - b[1]);

                        for (int i = 0; i < 5; i++) {
                           out[count][i] = a[i] + (b[i] - a[i]) * k;
                        }

                        count++;
                     }
                  }

                  if (count < 3) {
                     continue;
                  }
               }

               for (int k = 1; k + 1 < count; k += 2) {
                  int[] ids = new int[]{0, k, k + 1, Math.min(k + 2, count - 1)};

                  for (int id : ids) {
                     root.transformPosition(p.set(out[id][0], out[id][1], out[id][2]));
                     vertex(vc, p, out[id][3], out[id][4], n, light);
                  }
               }
            }
         }
      }
   }

   private static void label(PlayerEntity p, Vec3d at, int light) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!mc.options.hudHidden && !p.isSneaking() && !(at.lengthSquared() > 4096.0)) {
         Text name = p.getDisplayName();
         if (name != null) {
            name = WifiBadge.decorate(name, p);
            Matrix4f m = new Matrix4f()
               .translate((float)at.x, (float)at.y + 2.35F * p.getScale(), (float)at.z)
               .rotate(WorldDraw.rotation())
               .scale(0.025F, -0.025F, 0.025F);
            WorldText.add(name.asOrderedText(), -mc.textRenderer.getWidth(name) / 2.0F, 0.0F, -1, false, m, TextLayerType.field_33993, 1073741824, light);
            WorldText.draw();
         }
      }
   }

   static void forget() {
      BATCHES.clear();
   }

   @Environment(EnvType.CLIENT)
   private record Limb(
      String bone, float x0, float y0, float x1, float y1, float z, int u, int v, int ou, int ov, float grow, float top, float bottom, PlayerModelPart part
   ) {
   }
}
