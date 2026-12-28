package com.poppo.wifiVisuals.client.modules.camera;

import java.util.LinkedHashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class SwingStyles {
   private static final float[] VANILLA = new float[]{0.6306F, -0.6092F, -0.7546F, 0.0F, 0.0F, 0.6306F, -1.0196F, 0.373F};
   private static final Map<String, SwingStyles.Style> STYLES = new LinkedHashMap();

   private SwingStyles() {
   }

   private static SwingStyles.Style style(String id, float length, float freeFrom, float freeTo, float[][][] moves) {
      return new SwingStyles.Style(id, length, freeFrom, freeTo, -1.0F, moves);
   }

   private static SwingStyles.Style alone(String id, float length, float pivot, float[][][] moves) {
      return new SwingStyles.Style(id, length, 0.0F, 0.0F, pivot, moves);
   }

   public static SwingStyles.Style of(String id) {
      return (SwingStyles.Style)STYLES.get(id);
   }

   public static String[] ids() {
      return (String[])STYLES.keySet().toArray(new String[0]);
   }

   public static float[] at(SwingStyles.Style style, int move, float t, float strength, boolean ownHold) {
      float[][] keys = style.moves()[Math.floorMod(move, style.moves().length)];
      int n = keys.length;
      int channels = keys[0].length - 1;
      int i = 0;
      boolean own = ownHold || style.floats();
      t = Math.max(0.0F, Math.min(1.0F, t));

      while (i < n - 2 && keys[i + 1][0] <= t) {
         i++;
      }

      float h = keys[i + 1][0] - keys[i][0];
      float u = (t - keys[i][0]) / h;
      float ease = t * t * (3.0F - 2.0F * t);
      float[] pose = new float[channels];

      for (int c = 0; c < channels; c++) {
         float a = value(keys, i, c, own);
         float b = value(keys, i + 1, c, own);
         float ta = tangent(keys, i, c, own);
         float tb = tangent(keys, i + 1, c, own);
         float v = (2.0F * u * u * u - 3.0F * u * u + 1.0F) * a
            + (u * u * u - 2.0F * u * u + u) * h * ta
            + (-2.0F * u * u * u + 3.0F * u * u) * b
            + (u * u * u - u * u) * h * tb;
         float first = value(keys, 0, c, own);
         float last = value(keys, n - 1, c, own);
         float rest = first + (last - first) * ease;
         pose[c] = rest + (v - rest) * strength;
      }

      return pose;
   }

   private static float value(float[][] keys, int k, int c, boolean ownHold) {
      return !ownHold && (k == 0 || k == keys.length - 1)
         ? VANILLA[c] + (c != 3 && c != 4 ? 0.0F : 360.0F * Math.round((keys[k][c + 1] - keys[0][c + 1]) / 360.0F))
         : keys[k][c + 1];
   }

   private static float tangent(float[][] keys, int k, int c, boolean ownHold) {
      if (k != 0 && k != keys.length - 1) {
         float h0 = keys[k][0] - keys[k - 1][0];
         float h1 = keys[k + 1][0] - keys[k][0];
         float v = value(keys, k, c, ownHold);
         float a = (v - value(keys, k - 1, c, ownHold)) / h0;
         float b = (value(keys, k + 1, c, ownHold) - v) / h1;
         if (a * b <= 0.0F) {
            return 0.0F;
         }

         float m = (a * h1 + b * h0) / (h0 + h1);
         return Math.signum(m) * Math.min(Math.abs(m), 3.0F * Math.min(Math.abs(a), Math.abs(b)));
      } else {
         return 0.0F;
      }
   }

   public static void placeAlone(float[] pose, Vector3f at, Quaternionf turn) {
      at.set(pose[0], pose[1], pose[2]);
      turn.identity()
         .rotateZ((float)Math.toRadians(pose[5]))
         .rotateY((float)Math.toRadians(pose[4]))
         .rotateX((float)Math.toRadians(pose[3] - 90.0F))
         .rotateY((float)Math.toRadians(pose[6]));
   }

   public static void place(float[] pose, Vector3f at, Quaternionf turn, Vector3f shoulder, Vector3f palm) {
      at.set(pose[0], pose[1], pose[2]);
      shoulder.set(pose[5], pose[6], pose[7]);
      Vector3f arm = new Vector3f(shoulder).sub(at).normalize();
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F).sub(new Vector3f(arm).mul(arm.y)).normalize();
      Vector3f side = new Vector3f(up).cross(arm);
      double t = Math.toRadians(pose[3]);
      double w = Math.toRadians(pose[4]);
      palm.set(up).mul((float)Math.cos(t)).add(side.mul((float)Math.sin(t)));
      Vector3f blade = new Vector3f(palm).mul((float)Math.cos(w)).sub(new Vector3f(arm).mul((float)Math.sin(w)));
      Vector3f back = new Vector3f(arm).mul((float)Math.cos(w)).add(new Vector3f(palm).mul((float)Math.sin(w)));
      turn.setFromNormalized(new Matrix3f(new Vector3f(blade).cross(back), blade, back));
   }

   static {
      for (SwingStyles.Style s : new SwingStyles.Style[]{
         style(
            "swing_classic",
            1.25F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.11F, 0.38F, -0.22F, -0.78F, 2.0F, -10.0F, 1.02F, -0.98F, -0.04F},
                     {0.27F, 0.24F, -0.26F, -0.9F, 14.0F, 38.0F, 1.0F, -0.92F, -0.05F},
                     {0.39F, 0.1F, -0.44F, -0.86F, 22.0F, 64.0F, 0.98F, -0.95F, -0.1F},
                     {0.64F, 0.24F, -0.49F, -0.8F, 26.0F, 18.0F, 1.0F, -1.0F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_arc",
            1.6F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.14F, 0.44F, -0.52F, -0.8F, 8.0F, -2.0F, 1.06F, -1.08F, -0.05F},
                     {0.29F, 0.56F, -0.32F, -0.76F, -8.0F, -6.0F, 1.1F, -1.02F, 0.02F},
                     {0.43F, 0.44F, -0.08F, -0.8F, -2.0F, -8.0F, 1.08F, -0.92F, 0.02F},
                     {0.57F, 0.2F, -0.13F, -0.92F, 14.0F, 34.0F, 1.02F, -0.86F, 0.0F},
                     {0.69F, -0.03F, -0.32F, -0.9F, 26.0F, 66.0F, 0.96F, -0.88F, -0.05F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_thrust",
            1.3F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.24F, -0.36F, -1.06F, 6.0F, 0.0F, 0.66F, -0.9F, 0.05F},
                     {0.19F, 0.38F, -0.42F, -0.74F, 2.0F, -4.0F, 0.82F, -0.98F, 0.1F},
                     {0.33F, 0.22F, -0.26F, -1.06F, 6.0F, 40.0F, 0.66F, -0.84F, 0.05F},
                     {0.42F, 0.15F, -0.23F, -1.18F, 6.0F, 56.0F, 0.62F, -0.82F, 0.0F},
                     {0.62F, 0.22F, -0.34F, -1.08F, 6.0F, 14.0F, 0.65F, -0.88F, 0.04F},
                     {1.0F, 0.24F, -0.36F, -1.06F, 6.0F, 0.0F, 0.66F, -0.9F, 0.05F}
               }
            }
         ),
         style(
            "swing_flip",
            1.6F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.13F, 0.36F, -0.3F, -0.82F, 8.0F, -14.0F, 1.02F, -0.98F, -0.08F},
                     {0.34F, 0.3F, -0.2F, -0.88F, 10.0F, 95.0F, 1.0F, -0.92F, -0.08F},
                     {0.54F, 0.28F, -0.18F, -0.9F, 8.0F, 230.0F, 1.0F, -0.92F, -0.08F},
                     {0.76F, 0.34F, -0.32F, -0.84F, 18.0F, 335.0F, 1.0F, -0.96F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 360.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_reverse",
            1.35F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.3F, -0.24F, -0.84F, 196.0F, 14.0F, 1.05F, -0.9F, -0.1F},
                     {0.13F, 0.06F, -0.22F, -0.86F, 214.0F, 34.0F, 1.0F, -0.8F, -0.1F},
                     {0.31F, 0.4F, -0.2F, -0.88F, 176.0F, -6.0F, 1.1F, -0.86F, -0.02F},
                     {0.43F, 0.56F, -0.22F, -0.84F, 164.0F, -22.0F, 1.16F, -0.9F, 0.0F},
                     {0.64F, 0.52F, -0.27F, -0.8F, 180.0F, -8.0F, 1.12F, -0.92F, -0.03F},
                     {1.0F, 0.3F, -0.24F, -0.84F, 196.0F, 14.0F, 1.05F, -0.9F, -0.1F}
               }
            }
         ),
         style(
            "swing_combo",
            1.3F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.11F, 0.44F, -0.22F, -0.8F, 8.0F, -12.0F, 1.08F, -0.92F, -0.04F},
                     {0.27F, 0.24F, -0.22F, -0.92F, 24.0F, 34.0F, 1.05F, -0.8F, -0.05F},
                     {0.39F, -0.06F, -0.32F, -0.88F, 34.0F, 70.0F, 1.0F, -0.8F, -0.1F},
                     {0.64F, 0.14F, -0.46F, -0.82F, 30.0F, 24.0F, 1.0F, -0.95F, -0.14F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               },
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.15F, -0.04F, -0.38F, -0.82F, 30.0F, 72.0F, 0.98F, -0.84F, -0.12F},
                     {0.3F, 0.28F, -0.24F, -0.92F, 18.0F, 22.0F, 1.06F, -0.86F, -0.05F},
                     {0.42F, 0.5F, -0.2F, -0.88F, 16.0F, -20.0F, 1.14F, -0.9F, -0.04F},
                     {0.64F, 0.42F, -0.38F, -0.82F, 24.0F, -10.0F, 1.06F, -1.0F, -0.1F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               },
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.15F, 0.36F, -0.02F, -0.76F, -8.0F, -24.0F, 1.02F, -0.95F, 0.02F},
                     {0.31F, 0.3F, -0.3F, -0.88F, 6.0F, 34.0F, 0.98F, -0.95F, -0.02F},
                     {0.41F, 0.24F, -0.48F, -0.86F, 10.0F, 66.0F, 0.96F, -1.0F, -0.08F},
                     {0.64F, 0.3F, -0.5F, -0.82F, 20.0F, 16.0F, 0.98F, -1.02F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_katana",
            1.7F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.0F, -0.45F, -0.74F, -20.0F, 82.0F, 0.95F, -0.86F, -0.1F},
                     {0.08F, -0.05F, -0.44F, -0.72F, -24.0F, 88.0F, 0.94F, -0.85F, -0.1F},
                     {0.24F, 0.26F, -0.24F, -0.9F, 10.0F, 30.0F, 1.05F, -0.86F, -0.05F},
                     {0.34F, 0.5F, -0.14F, -0.88F, 18.0F, -18.0F, 1.16F, -0.88F, -0.04F},
                     {0.5F, 0.53F, -0.17F, -0.87F, 20.0F, -24.0F, 1.18F, -0.9F, -0.04F},
                     {0.76F, 0.3F, -0.38F, -0.78F, 0.0F, 34.0F, 1.05F, -0.92F, -0.05F},
                     {1.0F, 0.0F, -0.45F, -0.74F, -20.0F, 82.0F, 0.95F, -0.86F, -0.1F}
               }
            }
         ),
         style(
            "swing_slam",
            1.7F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.17F, 0.36F, 0.0F, -0.74F, -10.0F, -28.0F, 1.02F, -0.95F, 0.03F},
                     {0.23F, 0.36F, 0.01F, -0.74F, -10.0F, -31.0F, 1.02F, -0.95F, 0.03F},
                     {0.36F, 0.24F, -0.46F, -0.88F, 8.0F, 66.0F, 0.96F, -1.0F, -0.06F},
                     {0.42F, 0.25F, -0.41F, -0.88F, 8.0F, 58.0F, 0.96F, -1.0F, -0.06F},
                     {0.5F, 0.24F, -0.47F, -0.88F, 8.0F, 65.0F, 0.96F, -1.0F, -0.06F},
                     {0.72F, 0.3F, -0.5F, -0.82F, 20.0F, 18.0F, 0.98F, -1.02F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_cross",
            1.9F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.08F, 0.44F, -0.21F, -0.8F, 8.0F, -12.0F, 1.08F, -0.92F, -0.04F},
                     {0.19F, 0.22F, -0.22F, -0.92F, 24.0F, 34.0F, 1.05F, -0.8F, -0.05F},
                     {0.27F, -0.06F, -0.34F, -0.88F, 34.0F, 70.0F, 1.0F, -0.8F, -0.1F},
                     {0.36F, -0.04F, -0.2F, -0.84F, 10.0F, 66.0F, 1.0F, -0.8F, -0.1F},
                     {0.48F, 0.32F, -0.24F, -0.92F, 10.0F, 20.0F, 1.06F, -0.88F, -0.05F},
                     {0.57F, 0.52F, -0.34F, -0.88F, 30.0F, -18.0F, 1.14F, -1.0F, -0.05F},
                     {0.76F, 0.42F, -0.44F, -0.82F, 28.0F, -8.0F, 1.06F, -1.02F, -0.1F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_windmill",
            1.7F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.12F, 0.38F, -0.3F, -0.84F, 0.0F, -6.0F, 1.04F, -0.96F, -0.08F},
                     {0.36F, 0.26F, -0.2F, -1.02F, -130.0F, 0.0F, 1.02F, -0.9F, -0.1F},
                     {0.58F, 0.26F, -0.2F, -1.02F, -250.0F, 0.0F, 1.02F, -0.9F, -0.1F},
                     {0.78F, 0.32F, -0.32F, -0.86F, -325.0F, 0.0F, 1.0F, -0.95F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, -334.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_jab",
            1.0F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.12F, 0.36F, -0.42F, -0.74F, 18.0F, -3.0F, 1.02F, -1.0F, -0.05F},
                     {0.27F, 0.24F, -0.3F, -1.02F, 20.0F, 46.0F, 0.96F, -0.95F, -0.08F},
                     {0.42F, 0.36F, -0.38F, -0.78F, 20.0F, 10.0F, 1.0F, -0.98F, -0.05F},
                     {0.56F, 0.25F, -0.31F, -1.0F, 20.0F, 46.0F, 0.96F, -0.95F, -0.08F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_uppercut",
            1.5F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.14F, 0.06F, -0.56F, -0.76F, 30.0F, 62.0F, 0.95F, -1.02F, -0.12F},
                     {0.31F, 0.24F, -0.26F, -0.92F, 16.0F, 26.0F, 1.0F, -0.94F, -0.05F},
                     {0.43F, 0.4F, 0.0F, -0.82F, -4.0F, -20.0F, 1.06F, -0.92F, 0.0F},
                     {0.62F, 0.42F, -0.12F, -0.82F, 6.0F, -14.0F, 1.05F, -0.96F, -0.04F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_flow",
            1.35F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.14F, 0.38F, -0.32F, -0.8F, 14.0F, -8.0F, 1.03F, -0.98F, -0.08F},
                     {0.34F, 0.22F, -0.31F, -0.9F, 20.0F, 28.0F, 1.0F, -0.94F, -0.1F},
                     {0.48F, 0.2F, -0.38F, -0.87F, 24.0F, 30.0F, 1.0F, -0.96F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_mini",
            1.0F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.22F, 0.3F, -0.38F, -0.86F, 24.0F, 16.0F, 1.0F, -0.97F, -0.14F},
                     {0.46F, 0.31F, -0.42F, -0.83F, 26.0F, 6.0F, 1.0F, -0.98F, -0.15F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_toss",
            2.1F,
            0.12F,
            0.72F,
            new float[][][]{
               {
                     {0.0F, 0.32F, -0.41F, -0.82F, 26.0F, 0.0F, 1.0F, -0.98F, -0.15F},
                     {0.1F, 0.32F, -0.52F, -0.8F, 20.0F, 12.0F, 1.0F, -1.02F, -0.12F},
                     {0.28F, 0.34F, -0.1F, -0.9F, 4.0F, 110.0F, 1.0F, -0.95F, -0.08F},
                     {0.44F, 0.34F, 0.04F, -0.94F, 0.0F, 215.0F, 1.0F, -0.95F, -0.08F},
                     {0.6F, 0.34F, -0.12F, -0.9F, 4.0F, 300.0F, 1.0F, -0.95F, -0.08F},
                     {0.74F, 0.32F, -0.5F, -0.82F, 20.0F, 366.0F, 1.0F, -1.02F, -0.12F},
                     {1.0F, 0.32F, -0.41F, -0.82F, 26.0F, 360.0F, 1.0F, -0.98F, -0.15F}
               }
            }
         ),
         style(
            "swing_dagger",
            1.3F,
            0.0F,
            0.0F,
            new float[][][]{
               {
                     {0.0F, 0.44F, -0.1F, -0.78F, 178.0F, -14.0F, 1.05F, -0.9F, 0.05F},
                     {0.15F, 0.48F, 0.06F, -0.7F, 172.0F, -34.0F, 1.08F, -0.88F, 0.1F},
                     {0.31F, 0.26F, -0.22F, -0.94F, 184.0F, 16.0F, 1.0F, -0.88F, 0.0F},
                     {0.41F, 0.2F, -0.34F, -0.96F, 188.0F, 26.0F, 0.98F, -0.9F, -0.02F},
                     {0.62F, 0.32F, -0.26F, -0.88F, 182.0F, 4.0F, 1.02F, -0.9F, 0.02F},
                     {1.0F, 0.44F, -0.1F, -0.78F, 178.0F, -14.0F, 1.05F, -0.9F, 0.05F}
               }
            }
         ),
         alone(
            "float_drop",
            1.7F,
            0.2F,
            new float[][][]{
               {
                     {0.0F, 0.74F, -0.38F, -0.98F, 82.0F, -6.0F, 72.0F, 90.0F},
                     {0.12F, 0.76F, -0.35F, -0.98F, 80.0F, -8.0F, 60.0F, 90.0F},
                     {0.36F, 0.66F, -0.28F, -0.92F, 116.0F, 0.0F, 160.0F, 90.0F},
                     {0.46F, 0.65F, -0.29F, -0.92F, 120.0F, 0.0F, 170.0F, 90.0F},
                     {0.58F, 0.66F, -0.3F, -0.92F, 117.0F, 0.0F, 164.0F, 90.0F},
                     {1.0F, 0.74F, -0.38F, -0.98F, 82.0F, -6.0F, 72.0F, 90.0F}
               }
            }
         ),
         alone(
            "float_propeller",
            1.6F,
            0.5F,
            new float[][][]{
               {
                     {0.0F, 0.56F, -0.27F, -0.98F, 80.0F, 0.0F, -32.0F, 84.0F},
                     {0.12F, 0.6F, -0.29F, -0.96F, 82.0F, 0.0F, -54.0F, 84.0F},
                     {0.36F, 0.34F, -0.14F, -1.04F, 88.0F, 0.0F, 120.0F, 90.0F},
                     {0.56F, 0.32F, -0.13F, -1.04F, 88.0F, 0.0F, 250.0F, 90.0F},
                     {0.78F, 0.5F, -0.25F, -0.99F, 82.0F, 0.0F, 340.0F, 86.0F},
                     {1.0F, 0.56F, -0.27F, -0.98F, 80.0F, 0.0F, 328.0F, 84.0F}
               }
            }
         ),
         alone(
            "float_drill",
            1.6F,
            0.5F,
            new float[][][]{
               {
                     {0.0F, 0.44F, -0.33F, -0.98F, 30.0F, 34.0F, 0.0F, 20.0F},
                     {0.16F, 0.52F, -0.37F, -0.8F, 34.0F, 36.0F, 0.0F, -30.0F},
                     {0.36F, 0.26F, -0.2F, -1.22F, 20.0F, 24.0F, 0.0F, 300.0F},
                     {0.5F, 0.23F, -0.18F, -1.28F, 18.0F, 22.0F, 0.0F, 470.0F},
                     {0.72F, 0.36F, -0.29F, -1.12F, 24.0F, 28.0F, 0.0F, 680.0F},
                     {1.0F, 0.44F, -0.33F, -0.98F, 30.0F, 34.0F, 0.0F, 740.0F}
               }
            }
         ),
         alone(
            "float_crescent",
            1.7F,
            0.35F,
            new float[][][]{
               {
                     {0.0F, 0.6F, -0.24F, -0.96F, 78.0F, 0.0F, -20.0F, 62.0F},
                     {0.14F, 0.74F, -0.06F, -0.9F, 84.0F, 0.0F, -52.0F, 74.0F},
                     {0.28F, 0.44F, 0.06F, -1.0F, 82.0F, 0.0F, -4.0F, 88.0F},
                     {0.38F, 0.08F, 0.0F, -1.04F, 80.0F, 0.0F, 50.0F, 92.0F},
                     {0.47F, -0.18F, -0.24F, -1.0F, 78.0F, 0.0F, 104.0F, 92.0F},
                     {0.58F, -0.14F, -0.4F, -0.96F, 78.0F, 0.0F, 122.0F, 88.0F},
                     {0.78F, 0.3F, -0.42F, -0.96F, 78.0F, 0.0F, 44.0F, 74.0F},
                     {1.0F, 0.6F, -0.24F, -0.96F, 78.0F, 0.0F, -20.0F, 62.0F}
               }
            }
         ),
         alone(
            "float_boomerang",
            2.2F,
            0.5F,
            new float[][][]{
               {
                     {0.0F, 0.6F, -0.24F, -0.96F, 78.0F, 0.0F, -20.0F, 62.0F},
                     {0.12F, 0.68F, -0.18F, -0.86F, 82.0F, 0.0F, -58.0F, 80.0F},
                     {0.3F, 0.34F, -0.06F, -1.7F, 88.0F, 0.0F, 200.0F, 90.0F},
                     {0.46F, 0.0F, -0.02F, -2.4F, 88.0F, 0.0F, 560.0F, 90.0F},
                     {0.6F, -0.42F, -0.06F, -2.0F, 88.0F, 0.0F, 820.0F, 90.0F},
                     {0.78F, 0.02F, -0.24F, -1.25F, 84.0F, 0.0F, 1010.0F, 84.0F},
                     {1.0F, 0.6F, -0.24F, -0.96F, 78.0F, 0.0F, 1060.0F, 62.0F}
               }
            }
         ),
         alone(
            "float_guillotine",
            1.7F,
            0.5F,
            new float[][][]{
               {
                     {0.0F, 0.46F, -0.36F, -0.98F, 82.0F, 0.0F, 84.0F, 90.0F},
                     {0.2F, 0.34F, 0.16F, -1.0F, 92.0F, 0.0F, 76.0F, 80.0F},
                     {0.28F, 0.34F, 0.18F, -1.0F, 93.0F, 0.0F, 75.0F, 80.0F},
                     {0.39F, 0.3F, -0.42F, -0.96F, 78.0F, 0.0F, 92.0F, 96.0F},
                     {0.46F, 0.3F, -0.34F, -0.96F, 80.0F, 0.0F, 89.0F, 94.0F},
                     {0.53F, 0.3F, -0.41F, -0.96F, 78.0F, 0.0F, 91.0F, 96.0F},
                     {0.72F, 0.4F, -0.4F, -0.97F, 83.0F, 0.0F, 87.0F, 90.0F},
                     {1.0F, 0.46F, -0.36F, -0.98F, 82.0F, 0.0F, 84.0F, 90.0F}
               }
            }
         ),
         alone(
            "float_pendulum",
            2.0F,
            0.12F,
            new float[][][]{
               {
                     {0.0F, 0.54F, 0.02F, -1.04F, 92.0F, 0.0F, 186.0F, 90.0F},
                     {0.13F, 0.56F, 0.02F, -1.02F, 92.0F, 0.0F, 150.0F, 90.0F},
                     {0.34F, 0.5F, 0.0F, -1.04F, 92.0F, 0.0F, 272.0F, 90.0F},
                     {0.54F, 0.54F, 0.02F, -1.03F, 92.0F, 0.0F, 158.0F, 90.0F},
                     {0.7F, 0.54F, 0.02F, -1.04F, 92.0F, 0.0F, 205.0F, 90.0F},
                     {0.85F, 0.54F, 0.02F, -1.04F, 92.0F, 0.0F, 179.0F, 90.0F},
                     {1.0F, 0.54F, 0.02F, -1.04F, 92.0F, 0.0F, 186.0F, 90.0F}
               }
            }
         ),
         alone(
            "float_salto",
            1.7F,
            0.5F,
            new float[][][]{
               {
                     {0.0F, 0.6F, -0.24F, -0.96F, 78.0F, 0.0F, -20.0F, 62.0F},
                     {0.12F, 0.62F, -0.32F, -0.94F, 88.0F, 0.0F, -24.0F, 66.0F},
                     {0.34F, 0.52F, -0.04F, -1.0F, -20.0F, 0.0F, -22.0F, 78.0F},
                     {0.54F, 0.52F, -0.02F, -1.0F, -170.0F, 0.0F, -22.0F, 78.0F},
                     {0.74F, 0.58F, -0.2F, -0.97F, -268.0F, 0.0F, -20.0F, 68.0F},
                     {1.0F, 0.6F, -0.24F, -0.96F, -282.0F, 0.0F, -20.0F, 62.0F}
               }
            }
         )
      }) {
         STYLES.put(s.id(), s);
      }
   }

   @Environment(EnvType.CLIENT)
   public record Style(String id, float length, float freeFrom, float freeTo, float pivot, float[][][] moves) {
      public boolean floats() {
         return this.pivot >= 0.0F;
      }

      public boolean letsGo() {
         return this.freeTo > this.freeFrom;
      }
   }
}
