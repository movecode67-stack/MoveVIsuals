package com.poppo.wifiVisuals.client.cosmetics;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class WingPose {
   public double spread = 0.9;
   public double beat;
   private double cos = 1.0;
   private double sin;

   public void set(double spread, double beat) {
      this.spread = spread;
      this.beat = beat;
      double opening = (1.0 - spread) * 0.92 + beat * 0.65;
      this.cos = Math.cos(opening);
      this.sin = Math.sin(opening);
   }

   public void point(double x, double y, double z, double[] out) {
      double wingX = x * this.cos - z * this.sin;
      double wingZ = z * this.cos + x * this.sin;
      double flex = Math.min(1.5, Math.abs(x)) * this.beat * 0.33;
      out[0] = wingX;
      out[1] = y + flex;
      out[2] = wingZ + x * x * this.beat * 0.12;
   }

   public void normal(double nx, double ny, double nz, double[] out) {
      out[0] = nx * this.cos - nz * this.sin;
      out[1] = ny;
      out[2] = nz * this.cos + nx * this.sin;
   }
}
