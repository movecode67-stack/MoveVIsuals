package com.poppo.wifiVisuals.client.render.world;

import com.poppo.wifiVisuals.client.compat.Mc;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.biome.Biome;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.biome.Biome.Precipitation;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.Heightmap.Type;

@Environment(EnvType.CLIENT)
public final class WorldUtil {
   private static final Mutable MUT = new Mutable();

   private WorldUtil() {
   }

   public static int surfaceY(ClientWorld world, int x, int z) {
      return world.getTopY(Type.field_13197, x, z);
   }

   public static Precipitation precipitation(ClientWorld world, int x, int y, int z) {
      MUT.set(x, y, z);
      Biome biome = (Biome)world.getBiome(MUT).comp_349();
      return !biome.hasPrecipitation() ? Precipitation.field_9384 : Mc.precipitation(biome, MUT, world);
   }
}
