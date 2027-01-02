package testmod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import terra.HadalOcean;
import terra.OceanIslet;
import terra.Strata;
import terrahorizons.Fields;

/** Disposable server only. Vary the predicted depth around the largest island in the test area.
 * Its 202 native columns have 80 distinct wet neighbours, including diagonals. */
public final class ShelfBoundaryProbe {
  public static void verify(ServerLevel level) {
    var chunks = level.getChunkSource();
    var original = (NoiseBasedChunkGenerator) chunks.getGenerator();
    var state = chunks.randomState();
    var source = (Strata) original.getBiomeSource();
    if (level.getSeed() != 0L || source.size() != 0
        || !source.options.shelfIslets() || source.options.depth() != 2)
      throw new AssertionError("Wrong shelf fixture");
    var fields = Fields.forSampler(state.sampler());
    var grid = fields.forSource(source);
    int trials = 0;
    try {
      // Run each case from opposite ends. None of these overrides touch a real chunk.
      for (int test = 0; test < 6; test++) {
        for (int x = -444; x <= -424; x += 4)
          for (int z = -1508; z <= -1480; z += 4) {
            int depth = switch (test) {
              case 0 -> 23; // Gradual bank.
              case 1 -> 24; // Entire rim qualifies.
              case 2, 3 -> Math.clamp(24 + (test == 2 ? -435 : -434) - x, 18, 36);
              default -> x == -440 && z == -1500 ? (test == 4 ? 15 : 16) : 32;
            };
            grid.put(x, z, 62 - depth);
          }
        // Cases 2 and 3 have 37 and 40 qualifying neighbours respectively.
        // Cases 4 and 5 differ by one block on a single island column.
        boolean expected = (test & 1) != 0;
        for (int side = 0; side < 2; side++) {
          var generator = new NoiseBasedChunkGenerator(source, original.generatorSettings());
          for (int i = 0; i < 2; i++) {
            boolean west = i == side;
            int x = west ? -441 : -427, z = west ? -1500 : -1484;
            int bed = HadalOcean.seabed(state.sampler(), x, z, source);
            if (OceanIslet.remove(generator, state, source, x, z, 62, bed) != expected
                || OceanIslet.submergedPreview(generator, state, x, z, 64) != expected)
              throw new AssertionError("Shelf case " + test + " from side " + side);
            trials++;
          }
        }
      }
    } finally {
      // Discard the controlled depth grid even if an assertion fails.
      fields.forSource(new Object());
    }
    System.out.println("PROBE shelf boundary checks passed " + trials);
  }
}
