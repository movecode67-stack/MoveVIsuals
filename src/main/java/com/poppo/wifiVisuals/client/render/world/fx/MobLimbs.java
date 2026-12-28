package com.poppo.wifiVisuals.client.render.world.fx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class MobLimbs {
   public static final int HEAD = 0;
   public static final int TORSO = 1;
   private static final int MOST = 12;
   public final int count;
   public final int[] parent;
   public final float[][] joint;
   final int[] of;

   MobLimbs(List<float[]> boxes, float pixel) {
      int n = boxes.size();
      int[] group = new int[n];
      List<float[]> bounds = new ArrayList();
      List<Double> volume = new ArrayList();

      for (int i = 0; i < n; i++) {
         group[i] = i;
         float[] b = (float[])boxes.get(i);
         bounds.add(b == null ? null : (float[])b.clone());
         volume.add(b == null ? 0.0 : volume(b, pixel));
      }

      for (int i = 0; i < n; i++) {
         for (int j = 0; j < i; j++) {
            if (bounds.get(i) != null && bounds.get(j) != null) {
               float[] a = (float[])boxes.get(i);
               float[] b = (float[])boxes.get(j);
               double shared = 1.0;

               for (int k = 0; k < 3; k++) {
                  shared *= Math.max(0.0F, Math.min(a[k + 3], b[k + 3]) - Math.max(a[k], b[k]) + pixel);
               }

               if (shared > 0.6 * Math.min(volume(a, pixel), volume(b, pixel)) && shared > 0.2 * Math.max(volume(a, pixel), volume(b, pixel))) {
                  merge(group, bounds, volume, find(group, i), find(group, j));
               }
            }
         }
      }

      double biggest = 0.0;

      for (int i = 0; i < n; i++) {
         if (group[i] == i) {
            biggest = Math.max(biggest, (Double)volume.get(i));
         }
      }

      while (true) {
         int left = 0;
         int small = -1;

         for (int i = 0; i < n; i++) {
            if (group[i] == i && bounds.get(i) != null) {
               left++;
               if (small < 0 || (Double)volume.get(i) < (Double)volume.get(small)) {
                  small = i;
               }
            }
         }

         if (left <= 1 || left <= 12 && (Double)volume.get(small) > biggest * 0.03) {
            List<Integer> roots = new ArrayList();

            for (int i = 0; i < n; i++) {
               if (group[i] == i && bounds.get(i) != null) {
                  roots.add(i);
               }
            }

            small = 0;
            int head = -1;
            double most = -1.0;
            double high = -Double.MAX_VALUE;

            for (int i = 0; i < roots.size(); i++) {
               double score = (Double)volume.get((Integer)roots.get(i)) / Math.max(1.0E-9, biggest) * 0.9;

               for (int j = 0; j < roots.size(); j++) {
                  if (i != j && gap((float[])bounds.get((Integer)roots.get(i)), (float[])bounds.get((Integer)roots.get(j))) < pixel * 1.6) {
                     score++;
                  }
               }

               if (score > most) {
                  most = score;
                  small = i;
               }
            }

            for (int i = 0; i < roots.size(); i++) {
               float[] b = (float[])bounds.get((Integer)roots.get(i));
               double at = b[1] + b[4] + b[2] + b[5];
               if (i != small && at > high) {
                  high = at;
                  head = i;
               }
            }

            this.count = Math.max(2, roots.size());
            int[] name = new int[roots.size()];
            int next = 2;

            for (int i = 0; i < name.length; i++) {
               name[i] = i == small ? 1 : (i == head ? 0 : next++);
            }

            this.of = new int[n];

            for (int i = 0; i < n; i++) {
               int r = roots.indexOf(find(group, i));
               this.of[i] = r < 0 ? 1 : name[r];
            }

            this.parent = new int[this.count];
            this.joint = new float[this.count][3];
            Arrays.fill(this.parent, -1);

            for (int i = 0; i < name.length; i++) {
               if (i != small) {
                  float[] a = (float[])bounds.get((Integer)roots.get(i));
                  int to = small;
                  double best = gap(a, (float[])bounds.get((Integer)roots.get(small))) - pixel * 1.6;
                  if (best > 0.0) {
                     for (int j = 0; j < name.length; j++) {
                        if (j != i && j != small && !(gap((float[])bounds.get((Integer)roots.get(j)), (float[])bounds.get((Integer)roots.get(small))) > best)) {
                           double g = gap(a, (float[])bounds.get((Integer)roots.get(j)));
                           if (g < best) {
                              best = g;
                              to = j;
                           }
                        }
                     }
                  }

                  float[] b = (float[])bounds.get((Integer)roots.get(to));
                  this.parent[name[i]] = name[to];

                  for (int k = 0; k < 3; k++) {
                     this.joint[name[i]][k] = (Math.max(a[k], b[k]) + Math.min(a[k + 3], b[k + 3])) * 0.5F;
                  }
               }
            }

            return;
         }

         int near = -1;
         double best = Double.MAX_VALUE;

         for (int i = 0; i < n; i++) {
            if (i != small && group[i] == i && bounds.get(i) != null) {
               double gap = gap((float[])bounds.get(small), (float[])bounds.get(i)) - 1.0E-6 * (Double)volume.get(i);
               if (gap < best) {
                  best = gap;
                  near = i;
               }
            }
         }

         merge(group, bounds, volume, small, near);
      }
   }

   private static double volume(float[] b, float pixel) {
      return (double)(b[3] - b[0] + pixel * 0.5F) * (b[4] - b[1] + pixel * 0.5F) * (b[5] - b[2] + pixel * 0.5F);
   }

   private static double gap(float[] a, float[] b) {
      double d = 0.0;

      for (int k = 0; k < 3; k++) {
         double g = Math.max(0.0F, Math.max(a[k] - b[k + 3], b[k] - a[k + 3]));
         d += g * g;
      }

      return Math.sqrt(d);
   }

   private static int find(int[] group, int i) {
      while (group[i] != i) {
         i = group[i];
      }

      return i;
   }

   private static void merge(int[] group, List<float[]> bounds, List<Double> volume, int a, int b) {
      if (a != b) {
         if ((Double)volume.get(a) > (Double)volume.get(b)) {
            int t = a;
            a = b;
            b = t;
         }

         group[a] = b;
         float[] from = (float[])bounds.get(a);
         float[] to = (float[])bounds.get(b);

         for (int k = 0; k < 3; k++) {
            to[k] = Math.min(to[k], from[k]);
            to[k + 3] = Math.max(to[k + 3], from[k + 3]);
         }
      }
   }
}
