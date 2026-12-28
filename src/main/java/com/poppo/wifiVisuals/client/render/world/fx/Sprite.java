package com.poppo.wifiVisuals.client.render.world.fx;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public enum Sprite {
   GLOW,
   CORE,
   STAR,
   RING,
   RING_THIN,
   SPARK,
   FLAKE,
   DISC,
   SMOKE,
   HEART,
   DIAMOND,
   BUBBLE,
   PETAL,
   DOT,
   SQUARE,
   RIPPLE,
   SNOW1,
   SNOW2,
   SNOW3,
   SNOW4,
   GLINT,
   PIXEL_STAR,
   PUFF,
   SHARD,
   FEATHER,
   SPLAT,
   CRESCENT,
   BEAM,
   PIXEL_PLUS,
   SKULL,
   BOLT,
   WISP;

   private static final int ROWS = 8;
   private static final float CELL_V = 0.125F;
   public static final Sprite[] SNOWFLAKES = new Sprite[]{SNOW1, SNOW2, SNOW3, SNOW4};

   public float u0() {
      return this.ordinal() % 4 * 0.25F + 0.002F;
   }

   public float v0() {
      return this.ordinal() / 4 * 0.125F + 0.001F;
   }

   public float u1() {
      return this.ordinal() % 4 * 0.25F + 0.248F;
   }

   public float v1() {
      return this.ordinal() / 4 * 0.125F + 0.125F - 0.001F;
   }
}
