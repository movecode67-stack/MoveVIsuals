package com.poppo.wifiVisuals.client.cosmetics;

import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;

@Environment(EnvType.CLIENT)
public final class MeshDraw {
   private static float[] px = new float[4096];
   private static float[] py = new float[4096];
   private static float[] pz = new float[4096];
   private static int[] colors = new int[4096];
   private static final double[] P = new double[3];
   private static final double[] N = new double[3];

   private MeshDraw() {
   }

   public static void draw(
      VertexConsumer vc,
      Mesh mesh,
      WingPose pose,
      Vec3d origin,
      Vec3d ax,
      Vec3d ay,
      Vec3d az,
      double scale,
      int dark,
      int body,
      int accent,
      int glowColor,
      float glow,
      float bright,
      float alpha
   ) {
      int n = mesh.vertices();
      if (px.length < n) {
         int size = Integer.highestOneBit(n) << 1;
         px = new float[size];
         py = new float[size];
         pz = new float[size];
         colors = new int[size];
      }

      double ox = origin.x;
      double oy = origin.y;
      double oz = origin.z;
      double xx = ax.x;
      double xy = ax.y;
      double xz = ax.z;
      double yx = ay.x;
      double yy = ay.y;
      double yz = ay.z;
      double zx = az.x;
      double zy = az.y;
      double zz = az.z;

      for (int i = 0; i < n; i++) {
         double lx = mesh.x(i);
         double ly = mesh.y(i);
         double lz = mesh.z(i);
         double nx = mesh.nx(i);
         double ny = mesh.ny(i);
         double nz = mesh.nz(i);
         if (pose != null) {
            pose.point(lx, ly, lz, P);
            lx = P[0];
            ly = P[1];
            lz = P[2];
            pose.normal(nx, ny, nz, N);
            nx = N[0];
            ny = N[1];
            nz = N[2];
         }

         double wx = ox + (lx * xx + ly * yx + lz * zx) * scale;
         double wy = oy + (lx * xy + ly * yy + lz * zy) * scale;
         double wz = oz + (lx * xz + ly * yz + lz * zz) * scale;
         double wnx = nx * xx + ny * yx + nz * zx;
         double wny = nx * xy + ny * yy + nz * zy;
         double wnz = nx * xz + ny * yz + nz * zz;
         double d = Math.sqrt(wx * wx + wy * wy + wz * wz);
         double vx = 0.0;
         double vy = 1.0;
         double vz = 0.0;
         if (d > 1.0E-6) {
            vx = -wx / d;
            vy = -wy / d;
            vz = -wz / d;
         }

         int base = Shade.ramp(dark, body, accent, mesh.tone(i));
         colors[i] = Shade.shade(base, glowColor, mesh.glow(i) * glow, mesh.shine(i), wnx, wny, wnz, vx, vy, vz, bright, alpha);
         px[i] = (float)wx;
         py[i] = (float)wy;
         pz[i] = (float)wz;
      }

      int quads = mesh.quads();

      for (int q = 0; q < quads; q++) {
         for (int k = 0; k < 4; k++) {
            int v = mesh.corner(q, k);
            vc.vertex(px[v], py[v], pz[v]).color(colors[v]);
         }
      }
   }

   public static float light(Vec3d at) {
      ClientWorld world = MinecraftClient.getInstance().world;
      if (world != null && !Stage.previewing()) {
         BlockPos pos = BlockPos.ofFloored(at);
         int block = world.getLightLevel(LightType.field_9282, pos);
         float sky = world.getLightLevel(LightType.field_9284, pos) * (1.0F - 0.72F * SkyState.night());
         return 0.3F + 0.7F * Math.max(block, sky) / 15.0F;
      } else {
         return 1.0F;
      }
   }

   public static void strip(VertexConsumer vc, Vec3d a, Vec3d b, double width, int color) {
      double dx = b.x - a.x;
      double dy = b.y - a.y;
      double dz = b.z - a.z;
      double mx = (a.x + b.x) * 0.5;
      double my = (a.y + b.y) * 0.5;
      double mz = (a.z + b.z) * 0.5;
      double sx = dy * -mz - dz * -my;
      double sy = dz * -mx - dx * -mz;
      double sz = dx * -my - dy * -mx;
      double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(sl < 1.0E-9)) {
         double h = width * 0.5 / sl;
         sx *= h;
         sy *= h;
         sz *= h;
         vc.vertex((float)(a.x - sx), (float)(a.y - sy), (float)(a.z - sz)).color(color);
         vc.vertex((float)(a.x + sx), (float)(a.y + sy), (float)(a.z + sz)).color(color);
         vc.vertex((float)(b.x + sx), (float)(b.y + sy), (float)(b.z + sz)).color(color);
         vc.vertex((float)(b.x - sx), (float)(b.y - sy), (float)(b.z - sz)).color(color);
      }
   }
}
