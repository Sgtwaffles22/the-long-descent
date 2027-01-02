package testmod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import terra.HadalOcean;
import terra.OceanIslet;
import terra.Strata;

/** Use a fresh normal-size ocean world for each run. Old presets omit shelf_islets. */
public final class ShelfIsletProbe {
  public static void verify(ServerLevel level, boolean enabled, boolean reverse) {
    var chunks = level.getChunkSource();
    var generator = (NoiseBasedChunkGenerator) chunks.getGenerator();
    var source = (Strata) generator.getBiomeSource();
    var state = chunks.randomState();
    if (level.getSeed() != 0L || source.size() != 0
        || source.options.depth() != 2 || !source.integrated)
      throw new AssertionError("Wrong shelf fixture");
    var bounds = LevelHeightAccessor.create(48, 32);
    var pos = new BlockPos.MutableBlockPos();
    int candidates = 0, removed = 0, dry = 0, protruding = 0, gaps = 0, pillars = 0;
    for (int i = 0; i < 25; i++) {
      int index = reverse ? 24 - i : i;
      int cx = -29 + index % 5, cz = -95 + index / 5;
      var c = level.getChunk(cx, cz, ChunkStatus.FULL);
      for (int k = 0; k < 256; k++) {
        int x = cx * 16 + (k & 15), z = cz * 16 + (k >> 4);
        int top = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, bounds, state) - 1;
        int bed = HadalOcean.seabed(state.sampler(), x, z, source);
        boolean clear = OceanIslet.remove(generator, state, source, x, z, top, bed);
        if (clear) removed++;
        if (clear != (enabled && top >= 62))
          throw new AssertionError("Unexpected decision at " + x + ", " + z);
        if (!c.getFluidState(pos.set(x, 62, z)).is(FluidTags.WATER)) dry++;
        for (int y = 63; y <= 79; y++)
          if (!c.getBlockState(pos.set(x, y, z)).isAir()) protruding++;
        if (top < 62) continue;
        candidates++;
        if (bed <= 14 || bed > 46 || !OceanIslet.oceanAt(generator, state, x, z))
          throw new AssertionError("Unexpected shelf at " + x + ", " + z);
        if (!enabled) continue;
        int floor = c.getHeight(Heightmap.Types.OCEAN_FLOOR, x & 15, z & 15);
        if (floor > bed || !c.getBlockState(pos.set(x, floor, z)).blocksMotion()) pillars++;
        for (int y = floor + 1; y <= 62; y++)
          if (!c.getFluidState(pos.set(x, y, z)).is(FluidTags.WATER)) gaps++;
      }
    }
    System.out.printf(
        "PROBE shelf candidates=%d removed=%d dry=%d above=%d gaps=%d pillars=%d%n",
        candidates, removed, dry, protruding, gaps, pillars);
    if (candidates != 234 || removed != (enabled ? candidates : 0)
        || dry != (enabled ? 0 : 205) || (enabled && protruding != 0) || gaps != 0 || pillars != 0)
      throw new AssertionError("Shelf cleanup regression");
  }
}
