package testmod;

import com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder_neoforge;
import net.minecraft.server.level.ServerLevel;
import terra.Strata;

/** Run with Distant Horizons 3.5.0 and the same fresh world as ShelfIsletProbe. */
public final class ShelfPreviewProbe {
  public static void verify(ServerLevel level) {
    var src = level.getChunkSource();
    if (level.getSeed() != 0L
        || !(src.getGenerator().getBiomeSource() instanceof Strata terrain)
        || !terrain.options.shelfIslets() || terrain.size() != 0 || terrain.options.depth() != 2)
      throw new AssertionError("Wrong preview fixture");
    var finder = new DhRoughSurfaceHeightFinder_neoforge(
        level, src.randomState(), level.getMinBuildHeight(), level.getMaxBuildHeight());
    int[] samples = new int[80 * 80];
    int dry = 0, unstable = 0;
    finder.createThreadLocal();
    try {
      for (int i = 0; i < samples.length; i++) {
        samples[i] = finder.findYAboveSurface(-464 + i % 80, -1520 + i / 80);
        if (samples[i] >= 63) dry++;
      }
      for (int i = samples.length - 1; i >= 0; i--)
        if (samples[i] != finder.findYAboveSurface(-464 + i % 80, -1520 + i / 80)) unstable++;
    } finally {
      finder.removeThreadLocal();
    }
    System.out.printf("PROBE DH shelf samples=%d dry=%d unstable=%d%n",
        samples.length, dry, unstable);
    if (dry != 0 || unstable != 0) throw new AssertionError("Shelf preview mismatch");
  }
}
