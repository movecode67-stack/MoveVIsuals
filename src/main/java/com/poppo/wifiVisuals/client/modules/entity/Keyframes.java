package com.poppo.wifiVisuals.client.modules.entity;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
final class Keyframes {
   private final float duration;
   private final Keyframes.Key[] position;
   private final Keyframes.Key[] rotation;
   private final Keyframes.Key[] scale;

   static Keyframes read(JsonObject clip, String id) {
      if (clip == null) {
         return null;
      }

      JsonObject bone = clip.getAsJsonObject("animators").getAsJsonObject(id);
      return bone == null ? null : new Keyframes(clip.get("length").getAsFloat(), bone.getAsJsonArray("keyframes"));
   }

   private Keyframes(float duration, JsonArray frames) {
      this.duration = duration;
      this.position = track(frames, "position", 0.0625F);
      this.rotation = track(frames, "rotation", (float) (Math.PI / 180.0));
      this.scale = track(frames, "scale", 1.0F);
   }

   private static Keyframes.Key[] track(JsonArray frames, String channel, float unit) {
      List<Keyframes.Key> keys = new ArrayList();

      for (JsonElement entry : frames) {
         JsonObject frame = entry.getAsJsonObject();
         if (frame.get("channel").getAsString().equals(channel)) {
            JsonObject point = frame.getAsJsonArray("data_points").get(0).getAsJsonObject();
            keys.add(
               new Keyframes.Key(
                  frame.get("time").getAsFloat(), unit * point.get("x").getAsFloat(), unit * point.get("y").getAsFloat(), unit * point.get("z").getAsFloat()
               )
            );
         }
      }

      keys.sort(Comparator.comparingDouble(Keyframes.Key::t));
      return (Keyframes.Key[])keys.toArray(Keyframes.Key[]::new);
   }

   void pose(Matrix4f out, double seconds) {
      float t = (float)(seconds % this.duration);
      if (t < 0.0F) {
         t += this.duration;
      }

      this.sample(out, this.position, t);
      this.sample(out, this.rotation, t);
      this.sample(out, this.scale, t);
   }

   private void sample(Matrix4f out, Keyframes.Key[] keys, float t) {
      if (keys.length != 0) {
         int i = 0;

         while (i + 1 < keys.length && keys[i + 1].t <= t) {
            i++;
         }

         Keyframes.Key a = keys[i];
         Keyframes.Key b = keys[Math.min(i + 1, keys.length - 1)];
         float u = a == b ? 0.0F : Math.max(0.0F, (t - a.t) / (b.t - a.t));
         float x = a.x + u * (b.x - a.x);
         float y = a.y + u * (b.y - a.y);
         float z = a.z + u * (b.z - a.z);
         if (keys == this.position) {
            out.translate(x, y, z);
         } else if (keys == this.rotation) {
            out.rotateZYX(z, y, x);
         } else {
            out.scale(x, y, z);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Key(float t, float x, float y, float z) {
   }
}
