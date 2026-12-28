package com.poppo.wifiVisuals.client.cosmetics;

import java.util.Arrays;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Mesh {
   private final double detail;
   private float[] x = new float[256];
   private float[] y = new float[256];
   private float[] z = new float[256];
   private float[] nx = new float[256];
   private float[] ny = new float[256];
   private float[] nz = new float[256];
   private float[] tone = new float[256];
   private float[] glow = new float[256];
   private float[] shine = new float[256];
   private int[] quads = new int[512];
   private int vertices;
   private int quadCount;
   private static final double E = 0.001;

   public static Mesh.Field constant(double value) {
      return (u, v) -> value;
   }

   public Mesh() {
      this(1.0);
   }

   public Mesh(double detail) {
      this.detail = detail;
   }

   private int cells(int n) {
      return Math.max(2, (int)Math.round(n * this.detail));
   }

   public int vertices() {
      return this.vertices;
   }

   public int quads() {
      return this.quadCount;
   }

   public float x(int i) {
      return this.x[i];
   }

   public float y(int i) {
      return this.y[i];
   }

   public float z(int i) {
      return this.z[i];
   }

   public float nx(int i) {
      return this.nx[i];
   }

   public float ny(int i) {
      return this.ny[i];
   }

   public float nz(int i) {
      return this.nz[i];
   }

   public float tone(int i) {
      return this.tone[i];
   }

   public float glow(int i) {
      return this.glow[i];
   }

   public float shine(int i) {
      return this.shine[i];
   }

   public int corner(int q, int k) {
      return this.quads[q * 4 + k];
   }

   public int vertex(double px, double py, double pz, double qx, double qy, double qz, double t, double g, double s) {
      if (this.vertices == this.x.length) {
         this.grow();
      }

      double len = Math.sqrt(qx * qx + qy * qy + qz * qz);
      if (len < 1.0E-9) {
         qx = 0.0;
         qy = 0.0;
         qz = 1.0;
         len = 1.0;
      }

      this.x[this.vertices] = (float)px;
      this.y[this.vertices] = (float)py;
      this.z[this.vertices] = (float)pz;
      this.nx[this.vertices] = (float)(qx / len);
      this.ny[this.vertices] = (float)(qy / len);
      this.nz[this.vertices] = (float)(qz / len);
      this.tone[this.vertices] = (float)t;
      this.glow[this.vertices] = (float)g;
      this.shine[this.vertices] = (float)s;
      return this.vertices++;
   }

   public void tri(int a, int b, int c) {
      this.quad(a, b, c, c);
   }

   public void quad(int a, int b, int c, int d) {
      if (this.quadCount * 4 + 4 > this.quads.length) {
         this.quads = Arrays.copyOf(this.quads, this.quads.length * 2);
      }

      this.quads[this.quadCount * 4] = a;
      this.quads[this.quadCount * 4 + 1] = b;
      this.quads[this.quadCount * 4 + 2] = c;
      this.quads[this.quadCount * 4 + 3] = d;
      this.quadCount++;
   }

   private void grow() {
      int n = this.x.length * 2;
      this.x = Arrays.copyOf(this.x, n);
      this.y = Arrays.copyOf(this.y, n);
      this.z = Arrays.copyOf(this.z, n);
      this.nx = Arrays.copyOf(this.nx, n);
      this.ny = Arrays.copyOf(this.ny, n);
      this.nz = Arrays.copyOf(this.nz, n);
      this.tone = Arrays.copyOf(this.tone, n);
      this.glow = Arrays.copyOf(this.glow, n);
      this.shine = Arrays.copyOf(this.shine, n);
   }

   public void grid(int nu, int nv, boolean wrapV, Mesh.Surface s, Mesh.Field tone, Mesh.Field glow, Mesh.Field shine) {
      this.gridExact(this.cells(nu), wrapV ? Math.max(3, this.cells(nv)) : this.cells(nv), wrapV, s, tone, glow, shine);
   }

   public void gridExact(int nu, int nv, boolean wrapV, Mesh.Surface s, Mesh.Field tone, Mesh.Field glow, Mesh.Field shine) {
      int cols = wrapV ? nv : nv + 1;
      int base = this.vertices;
      double[] p = new double[3];
      double[] a = new double[3];
      double[] b = new double[3];

      for (int i = 0; i <= nu; i++) {
         double u = (double)i / nu;

         for (int j = 0; j < cols; j++) {
            double v = (double)j / nv;
            s.at(u, v, p);
            double[] n = normal(s, u, v, wrapV, a, b);
            this.vertex(p[0], p[1], p[2], n[0], n[1], n[2], tone.at(u, v), glow.at(u, v), shine.at(u, v));
         }
      }

      for (int i = 0; i < nu; i++) {
         for (int j = 0; j < nv; j++) {
            int j1 = wrapV ? (j + 1) % nv : j + 1;
            int v00 = base + i * cols + j;
            int v01 = base + i * cols + j1;
            int v10 = base + (i + 1) * cols + j;
            int v11 = base + (i + 1) * cols + j1;
            this.quad(v00, v10, v11, v01);
         }
      }
   }

   private static double[] normal(Mesh.Surface s, double u, double v, boolean wrapV, double[] a, double[] b) {
      for (double inset = 0.0; inset <= 0.06; inset += 0.015) {
         double uu = Math.min(0.999 - inset, Math.max(0.001 + inset, u));
         double vv = wrapV ? v : Math.min(0.999 - inset, Math.max(0.001 + inset, v));
         s.at(uu + 0.001, vv, a);
         s.at(uu - 0.001, vv, b);
         double ux = a[0] - b[0];
         double uy = a[1] - b[1];
         double uz = a[2] - b[2];
         s.at(uu, vv + 0.001, a);
         s.at(uu, vv - 0.001, b);
         double vx = a[0] - b[0];
         double vy = a[1] - b[1];
         double vz = a[2] - b[2];
         double cx = uy * vz - uz * vy;
         double cy = uz * vx - ux * vz;
         double cz = ux * vy - uy * vx;
         double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
         if (len > 1.0E-12) {
            return new double[]{cx / len, cy / len, cz / len};
         }
      }

      return new double[]{0.0, 0.0, 1.0};
   }

   public void face(double[][] corners, double tone, double glow, double shine) {
      double[] a = corners[0];
      double[] b = corners[1];
      double[] c = corners[2];
      double ux = b[0] - a[0];
      double uy = b[1] - a[1];
      double uz = b[2] - a[2];
      double vx = c[0] - a[0];
      double vy = c[1] - a[1];
      double vz = c[2] - a[2];
      double qx = uy * vz - uz * vy;
      double qy = uz * vx - ux * vz;
      double qz = ux * vy - uy * vx;
      int first = this.vertices;

      for (double[] p : corners) {
         this.vertex(p[0], p[1], p[2], qx, qy, qz, tone, glow, shine);
      }

      int i;
      for (i = 1; i + 2 < corners.length; i += 2) {
         this.quad(first, first + i, first + i + 1, first + i + 2);
      }

      if (i + 1 < corners.length) {
         this.tri(first, first + i, first + i + 1);
      }
   }

   public void sphere(double cx, double cy, double cz, double r, int rings, int segments, double tone, double glow, double shine) {
      this.grid(rings, segments, true, (u, v, out) -> {
         double t = Math.PI * u;
         double a = (Math.PI * 2) * v;
         out[0] = cx + r * Math.sin(t) * Math.cos(a);
         out[1] = cy - r * Math.cos(t);
         out[2] = cz + r * Math.sin(t) * Math.sin(a);
      }, constant(tone), constant(glow), constant(shine));
   }

   public void tube(Mesh.Path path, Mesh.Field radius, int along, int around, Mesh.Field tone, Mesh.Field glow, Mesh.Field shine) {
      this.grid(along, around, true, (u, v, out) -> {
         double[] f = path.frame(u);
         double r = radius.at(u, v);
         double a = (Math.PI * 2) * v;
         double c = Math.cos(a) * r;
         double s = Math.sin(a) * r;
         out[0] = f[0] + f[3] * c + f[6] * s;
         out[1] = f[1] + f[4] * c + f[7] * s;
         out[2] = f[2] + f[5] * c + f[8] * s;
      }, tone, glow, shine);
   }

   public static Mesh.Path bezier(double[] a, double[] b, double[] c, double[] d) {
      return (u, out) -> {
         double m = 1.0 - u;
         double k0 = m * m * m;
         double k1 = 3.0 * m * m * u;
         double k2 = 3.0 * m * u * u;
         double k3 = u * u * u;

         for (int i = 0; i < 3; i++) {
            out[i] = k0 * a[i] + k1 * b[i] + k2 * c[i] + k3 * d[i];
         }
      };
   }

   public void add(Mesh other) {
      int base = this.vertices;

      for (int i = 0; i < other.vertices; i++) {
         this.vertex(other.x[i], other.y[i], other.z[i], other.nx[i], other.ny[i], other.nz[i], other.tone[i], other.glow[i], other.shine[i]);
      }

      for (int q = 0; q < other.quadCount; q++) {
         this.quad(base + other.quads[q * 4], base + other.quads[q * 4 + 1], base + other.quads[q * 4 + 2], base + other.quads[q * 4 + 3]);
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Field {
      double at(double var1, double var3);
   }

   @Environment(EnvType.CLIENT)
   public interface Path {
      void point(double var1, double[] var3);

      default double[] frame(double u) {
         double[] p = new double[3];
         double[] a = new double[3];
         double[] b = new double[3];
         this.point(u, p);
         this.point(Math.min(1.0, u + 0.001), a);
         this.point(Math.max(0.0, u - 0.001), b);
         double tx = a[0] - b[0];
         double ty = a[1] - b[1];
         double tz = a[2] - b[2];
         double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
         if (tl < 1.0E-12) {
            tx = 0.0;
            ty = 1.0;
            tz = 0.0;
            tl = 1.0;
         }

         tx /= tl;
         ty /= tl;
         tz /= tl;
         double sx = 0.0;
         double sy = 0.0;
         double sz = 1.0;
         if (Math.abs(tz) > 0.9) {
            sx = 1.0;
            sz = 0.0;
         }

         double d = sx * tx + sy * ty + sz * tz;
         sx -= d * tx;
         sy -= d * ty;
         sz -= d * tz;
         double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
         sx /= sl;
         sy /= sl;
         sz /= sl;
         double wx = ty * sz - tz * sy;
         double wy = tz * sx - tx * sz;
         double wz = tx * sy - ty * sx;
         return new double[]{p[0], p[1], p[2], sx, sy, sz, wx, wy, wz};
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Surface {
      void at(double var1, double var3, double[] var5);
   }
}
