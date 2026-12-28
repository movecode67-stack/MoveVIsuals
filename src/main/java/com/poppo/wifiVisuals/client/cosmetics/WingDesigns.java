package com.poppo.wifiVisuals.client.cosmetics;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class WingDesigns {
   public static final int COUNT = 6;
   public static final int[][] PALETTES = new int[][]{
      {-7439511, -593690, -15524},
      {-15725538, -12966808, -4031489},
      {-16309197, -15357786, -5701648},
      {-11793904, -42465, -10402},
      {-13950444, -3300530, -6298369},
      {-15328216, -8744788, -8850689}
   };
   private static final Mesh[] CACHE = new Mesh[12];
   private static boolean far;
   private static final double[] HUB = new double[]{0.62, 0.42, 0.2};
   private static final double[] RING_R = new double[]{0.62, 0.98, 1.34};
   private static final double RING_FROM = -2.0;
   private static final double RING_TO = 0.62;
   private static Mesh planetMesh;

   private WingDesigns() {
   }

   public static Mesh mesh(int style) {
      return mesh(style, false);
   }

   public static synchronized Mesh mesh(int style, boolean simple) {
      int s = Math.floorMod(style, 6);
      Mesh m = CACHE[s * 2 + (simple ? 1 : 0)];
      if (m == null) {
         far = simple;
         m = new Mesh(simple ? 0.5 : 0.62);
         switch (s) {
            case 0:
               seraph(m);
               break;
            case 1:
               voidwyrm(m);
               break;
            case 2:
               manta(m);
               break;
            case 3:
               phoenix(m);
               break;
            case 4:
               orrery(m);
               break;
            default:
               alloy(m);
         }

         CACHE[s * 2 + (simple ? 1 : 0)] = m;
      }

      return m;
   }

   private static double smooth(double a, double b, double x) {
      double t = Math.max(0.0, Math.min(1.0, (x - a) / (b - a)));
      return t * t * (3.0 - 2.0 * t);
   }

   static void feather(
      Mesh m,
      double rx,
      double ry,
      double rz,
      double angle,
      double length,
      double width,
      double bend,
      double curl,
      double twist,
      double toneRoot,
      double toneTip,
      double glowTip,
      double shine
   ) {
      double dx = Math.cos(angle);
      double dy = Math.sin(angle);
      double px = -dy;
      double py = dx;
      Mesh.Surface s = (u, v, out) -> {
         double side = 2.0 * v - 1.0;
         double rootTaper = 0.5 + 0.5 * smooth(0.0, 0.16, u);
         double end = u < 0.55 ? 1.0 : Math.sqrt(Math.max(0.0, 1.0 - Math.pow((u - 0.55) / 0.45, 2.0)));
         double half = width * rootTaper * end * (side < 0.0 ? 0.62 : 1.0);
         double along = length * u;
         double sweep = length * bend * u * u;
         double cx = rx + dx * along + px * sweep;
         double cy = ry + dy * along + py * sweep;
         double cz = rz + length * curl * u * u;
         double cup = -0.022 * width / 0.12 * (1.0 - side * side) * end;
         out[0] = cx + px * side * half;
         out[1] = cy + py * side * half;
         out[2] = cz + cup + side * half * twist * u;
      };
      Mesh.Field tone = (u, v) -> {
         double side = 2.0 * v - 1.0;
         double t = toneRoot + (toneTip - toneRoot) * smooth(0.25, 1.0, u);
         t -= 0.09 * Math.pow(Math.abs(side), 3.0);
         return t + 0.16 * Math.exp(-side * side / 0.02) * (1.0 - u);
      };
      Mesh.Field glow = (u, v) -> glowTip * smooth(0.55, 1.0, u) * (0.5 + 0.5 * Math.abs(2.0 * v - 1.0));
      m.gridExact(far ? 4 : 7, far ? 2 : 4, false, s, tone, glow, Mesh.constant(shine));
   }

   static void plate(Mesh m, double[][] outline, double z, double thick, double bevel, double tone, double glowEdge, double shine) {
      int n = outline.length;
      double cx = 0.0;
      double cy = 0.0;

      for (double[] p : outline) {
         cx += p[0];
         cy += p[1];
      }

      cx /= n;
      cy /= n;
      double[][] inner = new double[n][];

      for (int i = 0; i < n; i++) {
         double ox = outline[i][0] - cx;
         double oy = outline[i][1] - cy;
         double l = Math.hypot(ox, oy);
         double k = Math.max(0.0, (l - bevel) / l);
         inner[i] = new double[]{cx + ox * k, cy + oy * k};
      }

      double front = z - thick / 2.0;
      double back = z + thick / 2.0;
      double[][] faceFront = new double[n][];
      double[][] faceBack = new double[n][];

      for (int i = 0; i < n; i++) {
         faceFront[i] = new double[]{inner[i][0], inner[i][1], front};
         faceBack[n - 1 - i] = new double[]{inner[i][0], inner[i][1], back};
      }

      m.face(faceFront, tone, 0.0, shine);
      m.face(faceBack, tone - 0.06, 0.0, shine);

      for (int i = 0; i < n; i++) {
         int j = (i + 1) % n;
         double[] oi = outline[i];
         double[] oj = outline[j];
         double[] ii = inner[i];
         double[] ij = inner[j];
         double mid = (front + back) / 2.0;
         m.face(new double[][]{{ii[0], ii[1], front}, {ij[0], ij[1], front}, {oj[0], oj[1], mid}, {oi[0], oi[1], mid}}, tone + 0.14, glowEdge, shine);
         m.face(new double[][]{{oi[0], oi[1], mid}, {oj[0], oj[1], mid}, {ij[0], ij[1], back}, {ii[0], ii[1], back}}, tone + 0.04, glowEdge * 0.6, shine);
      }
   }

   static void rod(Mesh m, double[] a, double[] b, double ra, double rb, double tone, double glow, double shine) {
      m.tube((u, out) -> {
         for (int i = 0; i < 3; i++) {
            out[i] = a[i] + (b[i] - a[i]) * u;
         }
      }, (u, v) -> ra + (rb - ra) * u, 6, 10, Mesh.constant(tone), Mesh.constant(glow), Mesh.constant(shine));
   }

   private static double[] p(double x, double y, double z) {
      return new double[]{x, y, z};
   }

   private static void seraph(Mesh m) {
      Mesh.Path arm = Mesh.bezier(p(0.04, 0.02, 0.0), p(0.42, 0.62, 0.05), p(1.05, 0.98, 0.26), p(1.62, 0.86, 0.44));
      double[] at = new double[3];
      int primaries = 12;

      for (int i = 0; i < primaries; i++) {
         double k = i / (primaries - 1.0);
         arm.point(0.55 + 0.44 * k, at);
         double angle = Math.toRadians(-100.0 + 80.0 * Math.pow(k, 0.9));
         double length = 1.0 + 0.4 * Math.sin(Math.PI * (0.25 + 0.6 * k));
         feather(m, at[0], at[1] - 0.04, at[2] + 0.06 + 0.007 * i, angle, length, 0.16, 0.05, 0.15, 0.22, 0.5, 0.72, 0.12, 0.4);
      }

      int secondaries = 15;

      for (int i = 0; i < secondaries; i++) {
         double k = i / (secondaries - 1.0);
         arm.point(0.05 + 0.52 * k, at);
         double angle = Math.toRadians(-96.0 + 10.0 * k);
         double length = 0.88 + 0.16 * k;
         feather(m, at[0], at[1] - 0.05, at[2] + 0.06 + 0.006 * (secondaries - i), angle, length, 0.16, -0.03, 0.12, 0.15, 0.5, 0.66, 0.06, 0.38);
      }

      for (int i = 0; i < 20; i++) {
         double k = i / 19.0;
         arm.point(0.03 + 0.92 * k, at);
         double angle = Math.toRadians(-97.0 + 62.0 * Math.pow(k, 1.5));
         feather(m, at[0], at[1] - 0.02, at[2] + 0.02 + 0.003 * i, angle, 0.56 - 0.1 * k, 0.14, 0.02, 0.08, 0.12, 0.54, 0.6, 0.0, 0.38);
      }

      for (int i = 0; i < 18; i++) {
         double k = i / 17.0;
         arm.point(0.02 + 0.9 * k, at);
         double angle = Math.toRadians(-94.0 + 56.0 * Math.pow(k, 1.4));
         feather(m, at[0], at[1] + 0.01, at[2] - 0.01 + 0.002 * i, angle, 0.3 - 0.06 * k, 0.12, 0.02, 0.05, 0.1, 0.56, 0.6, 0.0, 0.4);
      }

      m.tube(
         arm,
         (u, v) -> 0.055 * (1.0 - 0.55 * u),
         22,
         12,
         (u, v) -> 0.58 + 0.38 * smooth(0.55, 1.0, u),
         (u, v) -> 0.12 * smooth(0.55, 1.0, u),
         Mesh.constant(0.55)
      );
   }

   private static void voidwyrm(Mesh m) {
      double[] shoulder = p(0.04, 0.03, 0.02);
      double[] elbow = p(0.55, 0.58, 0.12);
      double[] wrist = p(0.98, 0.92, 0.26);
      double[][] tips = new double[][]{p(2.02, 1.12, 0.6), p(2.2, 0.42, 0.66), p(1.72, -0.48, 0.62), p(1.12, -0.86, 0.52), p(0.48, -0.7, 0.34)};
      rod(m, shoulder, elbow, 0.06, 0.05, 0.12, 0.0, 0.55);
      rod(m, elbow, wrist, 0.05, 0.042, 0.12, 0.0, 0.55);
      m.sphere(elbow[0], elbow[1], elbow[2], 0.062, 8, 12, 0.14, 0.0, 0.6);
      m.sphere(wrist[0], wrist[1], wrist[2], 0.055, 8, 12, 0.14, 0.0, 0.6);
      Mesh.Path[] fingers = new Mesh.Path[tips.length + 1];

      for (int i = 0; i < tips.length; i++) {
         double[] tip = tips[i];
         double[] knee = p(wrist[0] + (tip[0] - wrist[0]) * 0.55, wrist[1] + (tip[1] - wrist[1]) * 0.55 + 0.08, wrist[2] + (tip[2] - wrist[2]) * 0.55 - 0.06);
         fingers[i] = Mesh.bezier(wrist, knee, knee, tip);
         m.tube(fingers[i], (u, v) -> 0.034 * (1.0 - 0.8 * u), 14, 8, Mesh.constant(0.13), (u, v) -> 0.0, Mesh.constant(0.55));
         double[] t2 = p(tip[0] + (tip[0] - knee[0]) * 0.12, tip[1] + (tip[1] - knee[1]) * 0.12, tip[2] + 0.02);
         rod(m, tip, t2, 0.012, 0.001, 0.75, 0.3, 0.8);
      }

      fingers[tips.length] = Mesh.bezier(shoulder, p(0.08, -0.25, 0.08), p(0.2, -0.55, 0.18), p(0.48, -0.7, 0.34));
      double[] a = new double[3];
      double[] b = new double[3];

      for (int i = 0; i + 1 < tips.length; i++) {
         Mesh.Path left = fingers[i];
         Mesh.Path right = fingers[i + 1];
         Mesh.Surface s = (u, v, out) -> {
            left.point(u, a);
            right.point(u, b);

            for (int k = 0; k < 3; k++) {
               out[k] = a[k] + (b[k] - a[k]) * v;
            }

            double pull = 0.2 * Math.sin(Math.PI * v) * Math.pow(u, 3.0);

            for (int k = 0; k < 3; k++) {
               out[k] += (wrist[k] - out[k]) * pull;
            }

            out[2] += 0.1 * Math.sin(Math.PI * v) * Math.sin(Math.PI * u * 0.9);
         };
         Mesh.Field tone = (u, v) -> 0.32 + 0.12 * u + 0.1 * Math.exp(-Math.pow((v - 0.5) / 0.08, 2.0)) * u;
         Mesh.Field glow = (u, v) -> 0.85 * smooth(0.82, 1.0, u + 0.25 * Math.sin(Math.PI * v) * Math.pow(u, 3.0));
         m.grid(16, 10, false, s, tone, glow, Mesh.constant(0.25));
      }

      Mesh.Path low = fingers[tips.length - 1];
      Mesh.Path body = fingers[tips.length];
      m.grid(14, 10, false, (u, v, out) -> {
         low.point(u, a);
         body.point(u, b);

         for (int k = 0; k < 3; k++) {
            out[k] = a[k] + (b[k] - a[k]) * v;
         }

         double pull = 0.18 * Math.sin(Math.PI * v) * Math.pow(u, 3.0);

         for (int k = 0; k < 3; k++) {
            out[k] += (wrist[k] - out[k]) * pull * 0.6;
         }

         out[2] += 0.08 * Math.sin(Math.PI * v) * Math.sin(Math.PI * u);
      }, (u, v) -> 0.3 + 0.12 * u, (u, v) -> 0.8 * smooth(0.85, 1.0, u), Mesh.constant(0.25));
   }

   private static void manta(Mesh m) {
      Mesh.Path lead = Mesh.bezier(p(0.04, 0.06, 0.0), p(0.55, 0.92, 0.12), p(1.5, 1.02, 0.42), p(2.18, 0.62, 0.66));
      Mesh.Path trail = Mesh.bezier(p(0.08, -0.32, 0.06), p(0.75, -0.86, 0.3), p(1.75, -0.28, 0.58), p(2.18, 0.62, 0.66));
      double[] a = new double[3];
      double[] b = new double[3];
      Mesh.Surface fin = (u, v, out) -> {
         lead.point(u, a);
         trail.point(u, b);

         for (int k = 0; k < 3; k++) {
            out[k] = a[k] + (b[k] - a[k]) * v;
         }

         out[2] += 0.13 * Math.sin(Math.PI * v) * (1.0 - 0.6 * u) + 0.05 * Math.sin(u * 8.0 + v * 2.5) * v;
      };
      Mesh.Field bands = (u, v) -> Math.pow(0.5 + 0.5 * Math.sin(u * 15.0 - v * 5.0), 4.0);
      m.grid(
         30,
         14,
         false,
         fin,
         (u, v) -> 0.34 + 0.12 * v + 0.42 * bands.at(u, v) * (0.3 + 0.7 * v),
         (u, v) -> 0.75 * smooth(0.86, 1.0, v) + 0.35 * bands.at(u, v) * v + 0.4 * smooth(0.9, 1.0, u),
         Mesh.constant(0.6)
      );
      m.tube(lead, (u, v) -> 0.045 * (1.0 - 0.7 * u), 30, 10, Mesh.constant(0.62), (u, v) -> 0.15 * u, Mesh.constant(0.75));
      m.tube(trail, (u, v) -> 0.016 * (1.0 - 0.5 * u), 30, 8, Mesh.constant(0.95), Mesh.constant(0.85), Mesh.constant(0.4));

      for (int i = 0; i < 4; i++) {
         double u0 = 0.18 + 0.2 * i;
         double[] from = new double[3];
         double[] to = new double[3];
         fin.at(u0, 0.04, from);
         fin.at(u0 + 0.05, 0.9, to);
         double[] mid = new double[3];
         fin.at(u0 + 0.02, 0.5, mid);
         mid[2] -= 0.02;
         m.tube(Mesh.bezier(from, mid, mid, to), (u, v) -> 0.014 * (1.0 - 0.6 * u), 14, 6, Mesh.constant(0.72), (u, v) -> 0.3 * u, Mesh.constant(0.7));
      }
   }

   private static void phoenix(Mesh m) {
      Mesh.Path arm = Mesh.bezier(p(0.04, 0.02, 0.0), p(0.4, 0.55, 0.06), p(0.98, 0.82, 0.24), p(1.55, 0.7, 0.4));
      double[] at = new double[3];
      int count = 13;

      for (int i = 0; i < count; i++) {
         double k = i / (count - 1.0);
         arm.point(0.08 + 0.9 * k, at);
         double angle = Math.toRadians(-112.0 + 98.0 * Math.pow(k, 1.1));
         double length = 1.0 + 0.55 * Math.sin(Math.PI * (0.15 + 0.75 * k));
         feather(m, at[0], at[1] - 0.03, at[2] + 0.05 + 0.006 * i, angle, length, 0.1, 0.18 + 0.1 * k, 0.2, 0.3, 0.22, 0.95, 0.75, 0.25);
      }

      for (int i = 0; i < 14; i++) {
         double k = i / 13.0;
         arm.point(0.04 + 0.9 * k, at);
         double angle = Math.toRadians(-100.0 + 70.0 * Math.pow(k, 1.4));
         feather(m, at[0], at[1] - 0.01, at[2] + 0.012 + 0.003 * i, angle, 0.48 - 0.1 * k, 0.095, 0.15, 0.1, 0.2, 0.3, 0.8, 0.45, 0.3);
      }

      for (int i = 0; i < 3; i++) {
         feather(m, 0.12 + 0.07 * i, -0.15, 0.1 + 0.01 * i, Math.toRadians(-84 + 9 * i), 1.35 - 0.15 * i, 0.07, 0.35, 0.3, 0.2, 0.25, 1.0, 0.9, 0.2);
      }

      m.tube(arm, (u, v) -> 0.045 * (1.0 - 0.55 * u), 20, 10, (u, v) -> 0.35 + 0.4 * u, (u, v) -> 0.2 * u, Mesh.constant(0.4));
   }

   private static void ring(double u, int ring, double[] out) {
      double a = -2.0 + 2.62 * u;
      double r = RING_R[ring];
      out[0] = HUB[0] + r * Math.cos(a);
      out[1] = HUB[1] + r * Math.sin(a);
      out[2] = HUB[2] + 0.1 * r + 0.04 * ring * Math.sin(a);
   }

   private static void orrery(Mesh m) {
      rod(m, p(0.04, 0.05, 0.0), HUB, 0.05, 0.04, 0.5, 0.0, 0.9);
      m.sphere(HUB[0], HUB[1], HUB[2], 0.085, 10, 16, 0.62, 0.0, 0.95);
      m.sphere(HUB[0], HUB[1], HUB[2] - 0.06, 0.04, 6, 10, 1.0, 0.8, 0.4);
      double[] e = new double[3];

      for (int r = 0; r < 3; r++) {
         int ring = r;
         Mesh.Path arc = (ux, out) -> ring(ux, ring, out);
         m.tube(arc, (ux, v) -> 0.03 - 0.006 * ring, 44, 10, Mesh.constant(0.58), Mesh.constant(0.0), Mesh.constant(0.95));
         Mesh.Path groove = (ux, out) -> {
            ring(ux, ring, out);
            out[2] -= 0.022;
         };
         m.tube(groove, (ux, v) -> 0.009, 44, 6, Mesh.constant(1.0), Mesh.constant(0.7), Mesh.constant(0.4));

         for (double u : new double[]{0.0, 1.0}) {
            ring(u, ring, e);
            m.sphere(e[0], e[1], e[2], 0.042, 6, 10, 0.62, 0.0, 0.95);
         }

         ring(0.5, ring, e);
         rod(m, HUB, (double[])e.clone(), 0.012, 0.01, 0.5, 0.0, 0.9);
      }

      for (int i = 0; i < 9; i++) {
         ring(0.06 + 0.11 * i, 2, e);
         m.sphere(e[0] + 0.0, e[1] - 0.09, e[2] + 0.02, 0.018, 4, 8, 1.0, 0.9, 0.3);
      }
   }

   public static double[] planet(int style, int i, double time) {
      if (Math.floorMod(style, 6) == 4 && i <= 2) {
         double[] at = new double[3];
         ring(0.5 + 0.44 * Math.sin(time * (0.32 + 0.11 * i) + i * 2.1), i, at);
         return new double[]{at[0], at[1], at[2] - 0.01, 0.07 + 0.012 * i};
      } else {
         return null;
      }
   }

   public static Mesh planetMesh() {
      if (planetMesh == null) {
         Mesh m = new Mesh();
         m.grid(10, 16, true, (u, v, out) -> {
            double t = Math.PI * u;
            double a = (Math.PI * 2) * v;
            out[0] = Math.sin(t) * Math.cos(a);
            out[1] = -Math.cos(t);
            out[2] = Math.sin(t) * Math.sin(a);
         }, (u, v) -> 0.85 + 0.15 * Math.sin(u * 9.0), (u, v) -> 0.45, Mesh.constant(0.8));
         planetMesh = m;
      }

      return planetMesh;
   }

   private static void alloy(Mesh m) {
      double[] shoulder = p(0.04, 0.03, 0.0);
      double[] elbow = p(0.62, 0.62, 0.16);
      double[] wrist = p(1.1, 0.84, 0.3);
      rod(m, shoulder, elbow, 0.055, 0.045, 0.2, 0.0, 0.85);
      rod(m, elbow, wrist, 0.045, 0.035, 0.2, 0.0, 0.85);
      m.sphere(elbow[0], elbow[1], elbow[2], 0.065, 8, 12, 0.35, 0.0, 0.9);
      m.sphere(wrist[0], wrist[1], wrist[2], 0.055, 8, 12, 0.35, 0.0, 0.9);
      m.sphere(elbow[0], elbow[1], elbow[2] - 0.045, 0.028, 6, 10, 1.0, 0.9, 0.3);
      Mesh.Path arm = Mesh.bezier(shoulder, elbow, elbow, wrist);
      double[] at = new double[3];
      int blades = 7;

      for (int i = 0; i < blades; i++) {
         double k = i / (blades - 1.0);
         arm.point(0.15 + 0.85 * k, at);
         double angle = Math.toRadians(-108.0 + 92.0 * k);
         double length = 0.85 + 0.55 * Math.sin(Math.PI * (0.2 + 0.65 * k));
         double width = 0.13;
         double dx = Math.cos(angle);
         double dy = Math.sin(angle);
         double px = -dy;
         double py = dx;
         double bx = at[0];
         double by = at[1];
         double[][] outline = new double[][]{
            {bx - px * width * 0.5, by - py * width * 0.5},
            {bx + dx * length * 0.15 - px * width, by + dy * length * 0.15 - py * width},
            {bx + dx * length * 0.8 - px * width * 0.7, by + dy * length * 0.8 - py * width * 0.7},
            {bx + dx * length, by + dy * length},
            {bx + dx * length * 0.82 + px * width * 0.9, by + dy * length * 0.82 + py * width * 0.9},
            {bx + dx * length * 0.1 + px * width, by + dy * length * 0.1 + py * width},
            {bx + px * width * 0.5, by + py * width * 0.5}
         };
         double z = at[2] + 0.05 + 0.03 * i;
         plate(m, outline, z, 0.04, 0.026, 0.5 + 0.05 * (i % 2), 0.0, 0.9);

         for (double face : new double[]{-0.022, 0.022}) {
            rod(
               m,
               p(bx + dx * length * 0.12, by + dy * length * 0.12, z + face),
               p(bx + dx * length * 0.8, by + dy * length * 0.8, z + face),
               0.009,
               0.006,
               1.0,
               1.0,
               0.3
            );
         }

         m.sphere(bx + dx * length * 0.9, by + dy * length * 0.9, z, 0.016, 4, 8, 1.0, 1.0, 0.3);
      }
   }
}
