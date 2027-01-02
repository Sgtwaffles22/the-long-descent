package terra;

import terra.internal.terracore.Curves;
import static net.minecraft.world.level.block.Blocks.*;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

/** Continuous bathymetry sampled on the same four-block lattice as the surface climate. */
public final class HadalOcean {
  public static final int FLOOR = Depth.HADAL_TOP + 49;
  static final int SEA = 63;

  private HadalOcean() {}

  private static double smooth(double value) {
    return Curves.smooth(value);
  }

  static double noise(long seed, int x, int z, int scale) {
    int u = Math.floorDiv(x, scale), v = Math.floorDiv(z, scale);
    double dx = smooth(Math.floorMod(x, scale) / (double) scale);
    double dz = smooth(Math.floorMod(z, scale) / (double) scale);
    double value = 0;
    for (int i = 0; i < 2; i++)
      for (int j = 0; j < 2; j++)
        value +=
            (Terrain.hash(seed, u + i, scale, v + j) >>> 11)
                * 0x1.0p-53
                * (i == 0 ? 1 - dx : dx)
                * (j == 0 ? 1 - dz : dz);
    return 2 * value - 1;
  }

  public static double offshore(Climate.Sampler climate, int x, int z) {
    return Coastline.distance(climate, x, z);
  }

  // SEA is a sentinel: leave the vanilla column intact along the coast.
  public static int floor(Climate.Sampler climate, int x, int z) {
    return ((x | z) & 3) == 0 ? Coastline.bed(climate, x, z) : computeFloor(climate, x, z);
  }

  static int computeFloor(Climate.Sampler climate, int x, int z) {
    return computeFloor(climate, x, z, Geology.LEGACY);
  }

  static int computeFloor(Climate.Sampler climate, int x, int z, Geology g) {
    return profile(climate, x, z, g, null);
  }

  // Preserve the original mean basin depth (1,090 water blocks). Only the vertical scale
  // changes for the shorter Deep preset or a raised Nether. The shoreline stays put.
  public static int basinFloor(Strata source) {
    if (source.options.depth() == 0) return SEA;
    return (int) Math.round((62 - 1090) * (source.seaFloor() / (double) FLOOR));
  }

  private static int profile(Climate.Sampler climate, int x, int z, Geology g, Strata flat) {
    double distance = Coastline.distance(climate, x, z, flat != null);
    if (distance <= 100) return SEA;
    long seed = Strata.climateSalt(climate);
    // Even the widest configured shelf ends before distance 400. Skip shelf noise
    // in the basin, and defer ridge noise until a trench is actually possible.
    if (flat != null && distance >= 400) {
      int plain = basinFloor(flat);
      double t = g.scale(Geology.Field.TRENCHES);
      if (distance <= 448 || t <= 0) return plain;
      double fault = Math.abs(noise(seed + 5, x, z, 380) + .08 * noise(seed, x, z, 104));
      double depth =
          flat.options.generation() >= 4
              ? FrontierAbyss.trench(seed, x, z, distance, fault, t)
              : smooth((distance - 448) / 80.) * smooth((.16 * t - fault) / (.11 * t));
      if (flat.options.generation() >= 7) depth = SculptedEarth.wall(seed, x, z, depth);
      return plain + (int) Math.round(depth * (flat.seaFloor() - plain));
    }
    double detail = noise(seed, x, z, 36);
    double ridge = noise(seed, x, z, 104);
    double width = distance < (flat == null ? 384 : 400) ? Coastline.width(climate, x, z) : 1;
    double start = 166 + 32 * width + 10 * ridge + 4 * detail;
    if (g.enabled) start = 100 + (start - 100) * (.5 + .5 * g.scale(Geology.Field.SHELF));
    double shelf = 20 + 35 * smooth((distance - 100) / (start - 100)) + 4 * detail;
    if (distance <= start) return 62 - (int) Math.round(shelf);
    // Alternating steep faces and shelves, with smaller incisions across the slope.
    double slope = (distance - start) / (104 + 20 * width);
    if (flat != null) {
      // Two level beds connected by slopes. The fault steers the trench walls only.
      // Neither bed gets post-interpolation hills, canyons, seamounts or ridges.
      int plain = basinFloor(flat);
      if (slope < 1) {
        double ramp =
            flat.options.generation() >= 4
                ? FrontierAbyss.escarpment(slope, ridge, detail)
                : smooth(slope);
        if (flat.options.generation() >= 7) ramp = SculptedEarth.ledges(ramp, detail, ridge);
        return (int) Math.round(62 - shelf + (plain - 62 + shelf) * ramp);
      }
      return plain;
    }
    double drop =
        .37 * smooth(slope / .33)
            + .35 * smooth((slope - .38) / .29)
            + .28 * smooth((slope - .72) / .28);
    double ravine = smooth(1 - Math.abs(ridge + .13 * detail) / .14);
    double mount = smooth((noise(seed + 1, x, z, 128) - .45) / .45);
    double basin =
        Math.clamp(1090 + 240 * noise(seed + 2, x, z, 224) + 72 * detail + 175 * ravine, 800, 1400);
    basin -= mount * (420 + 100 * detail);
    // Long, branching crests on the open seabed. Gate the narrow trench
    // axes separately, so a broad ocean never flattens into a single pit.
    double chain = noise(seed + 3, x, z, 440) + .13 * ridge;
    double crest = smooth(1 - Math.abs(chain) / .19);
    double range = smooth((distance - 336) / 112.) * crest;
    basin -= range * (610 + 180 * noise(seed + 4, x, z, 96));
    basin = Math.max(basin, 95 + 40 * detail);
    double fault = Math.abs(noise(seed + 5, x, z, 380) + .08 * ridge);
    double trench = smooth((distance - 448) / 80.) * smooth((.16 - fault) / .11);
    if (g.enabled) {
      double t = g.scale(Geology.Field.TRENCHES);
      trench = t == 0 ? 0 : smooth((distance - 448) / 80.) * smooth((.16 * t - fault) / (.11 * t));
      // Long spreading ridges, a terraced platform and scattered seamounts.
      double spread = smooth((distance - 309) / 129.);
      double mesa = smooth((noise(seed + 326, x, z, 210) - .21) * 6);
      double spine = smooth(1 - Math.abs(chain + .31) / .11);
      double vent = smooth((noise(seed + 321, x, z, 83) - .48) * 3.4);
      double pit = smooth((noise(seed + 325, x, z, 37) - .66) * 5);
      basin =
          Math.clamp(
              basin
                  + spread
                      * (240 * pit
                          - 400 * spine
                          - 380 * mesa
                          - 485 * vent * g.scale(Geology.Field.VOLCANISM)),
              100,
              1660);
    }
    double depth = shelf + (basin - shelf) * drop;
    depth += trench * (62 - FLOOR - depth);
    return Math.max(FLOOR, 62 - (int) Math.round(depth));
  }

  private static int interpolate(int a, int b, int c, int d, int dx, int dz) {
    return Math.floorDiv((a * (4 - dx) + b * dx) * (4 - dz) + (c * (4 - dx) + d * dx) * dz + 8, 16);
  }

  private static int sample(int[] grid, int x, int z) {
    int i = ((z >> 2) + 1) * 7 + (x >> 2) + 1;
    return interpolate(grid[i], grid[i + 1], grid[i + 7], grid[i + 8], x & 3, z & 3);
  }

  /** Match the actual carved column, even between grid nodes on steep trench walls. */
  public static int seabed(Climate.Sampler climate, int x, int z) {
    return seabed(climate, x, z, null);
  }

  static int node(Climate.Sampler climate, int x, int z, Strata source) {
    if (source == null || !source.modern) return floor(climate, x, z);
    if (source.options.depth() == 0) return SEA;
    var fields = terrahorizons.Fields.forSampler(climate);
    var depths = fields.forSource(source);
    int bed = depths.get(x, z);
    if (bed != terrahorizons.Fields.Grid.MISS) return bed;
    if (source.smoothShelves) {
      var raw = fields.rawBed;
      bed = rawNode(raw, climate, x, z, source);
      int plain = basinFloor(source);
      if (bed < 0 && bed > plain) {
        int center = bed;
        bed =
            Shelf.smooth(
                bed,
                plain,
                rawNode(raw, climate, x - 4, z, source),
                rawNode(raw, climate, x + 4, z, source),
                rawNode(raw, climate, x, z - 4, source),
                rawNode(raw, climate, x, z + 4, source),
                rawNode(raw, climate, x - 8, z, source),
                rawNode(raw, climate, x + 8, z, source),
                rawNode(raw, climate, x, z - 8, source),
                rawNode(raw, climate, x, z + 8, source));
        if (source.blended)
          bed =
              Shelf.blend(
                  center,
                  bed,
                  plain,
                  rawNode(raw, climate, x - 16, z, source),
                  rawNode(raw, climate, x + 16, z, source),
                  rawNode(raw, climate, x, z - 16, source),
                  rawNode(raw, climate, x, z + 16, source),
                  rawNode(raw, climate, x - 12, z - 12, source),
                  rawNode(raw, climate, x + 12, z - 12, source),
                  rawNode(raw, climate, x - 12, z + 12, source),
                  rawNode(raw, climate, x + 12, z + 12, source));
      }
    } else bed = shape(climate, x, z, source);
    depths.put(x, z, bed);
    return bed;
  }

  private static int rawNode(
      terrahorizons.Fields.Grid raw, Climate.Sampler climate, int x, int z, Strata source) {
    int h = raw.get(x, z);
    if (h == terrahorizons.Fields.Grid.MISS) {
      h = shape(climate, x, z, source);
      raw.put(x, z, h);
    }
    return h;
  }

  private static int shape(Climate.Sampler climate, int x, int z, Strata source) {
    if (source.flatOceans) return profile(climate, x, z, source.geo, source);
    int h = source.geo.enabled ? Coastline.rock(climate, x, z, source.geo) : floor(climate, x, z);
    if (h >= 0) return h;
    // Cut narrow winding canyons across the continental slope, leaving shallow shores alone.
    long salt = Strata.climateSalt(climate);
    double canyon = smooth(1 - Math.abs(noise(salt + 39, x, z, 155)) / .085);
    h = Math.max(FLOOR, h - (int) Math.round(140 * canyon * smooth(-h / 180.)));
    h = (int) Math.round(h * (source.seaFloor() / (double) FLOOR));
    return h;
  }

  public static int seabed(Climate.Sampler climate, int x, int z, Strata source) {
    int u = x & ~3, v = z & ~3;
    // Most rough DH samples fall exactly on the four-block lattice.
    // Do not evaluate coast and trench fields with zero interpolation weight.
    int a = node(climate, u, v, source);
    if (x == u && z == v) return a;
    return interpolate(
        a,
        x == u ? 0 : node(climate, u + 4, v, source),
        z == v ? 0 : node(climate, u, v + 4, source),
        x == u || z == v ? 0 : node(climate, u + 4, v + 4, source),
        x & 3,
        z & 3);
  }

  // Check the interpolation lattice before placing rooms or railways in a dry cavern.
  public static boolean overlaps(
      Climate.Sampler climate, int minX, int minZ, int maxX, int maxZ, int roof) {
    return overlaps(climate, minX, minZ, maxX, maxZ, roof, null);
  }

  public static boolean overlaps(
      Climate.Sampler climate, int minX, int minZ, int maxX, int maxZ, int roof, Strata source) {
    if (roof < (source == null ? FLOOR : source.seaFloor()) - 6) return false;
    for (int x = (minX - 1) & ~3; x <= maxX + 4; x += 4)
      for (int z = (minZ - 1) & ~3; z <= maxZ + 4; z += 4)
        if (node(climate, x, z, source) <= roof + 6) return true;
    return false;
  }

  private static int neighbor(int[] beds, int[] grid, int x, int z) {
    if (x >= 0 && x < 16 && z >= 0 && z < 16) return beds[z * 16 + x];
    return sample(grid, x, z);
  }

  private static final ThreadLocal<int[]> GRID = ThreadLocal.withInitial(() -> new int[49]),
      BEDS = ThreadLocal.withInitial(() -> new int[256]),
      FOOTINGS = ThreadLocal.withInitial(() -> new int[256]),
      CEILINGS = ThreadLocal.withInitial(() -> new int[256]);

  // Icebergs count as the highest solid in OCEAN_FLOOR_WG. Preserve the entire
  // cap including water gaps. A low ice block may touch the old shelf even
  // when higher samples contain water. Dry land is tested separately.
  private static int iceCeiling(ChunkAccess c, BlockPos.MutableBlockPos pos, int x, int z) {
    int ceiling = SEA - 1;
    boolean water = false, iceberg = false;
    for (int y = SEA - 1; y >= 0; y--) {
      var state = c.getBlockState(pos.set(x, y, z));
      if (state.is(ICE) || state.is(PACKED_ICE) || state.is(BLUE_ICE) || state.is(FROSTED_ICE)) {
        ceiling = y;
        iceberg |= state.is(PACKED_ICE) || state.is(BLUE_ICE);
      } else if (state.is(WATER)) water = true;
      else break;
    }
    return water || iceberg ? ceiling : Integer.MIN_VALUE;
  }

  // A dry lip may have water underneath. iceCeiling also returns sea level for
  // plain water. Only allow an overhang with no ice above or below the waterline
  // into the same connected survey as the rest of the land.
  private static boolean bareOverhang(
      ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z, int top) {
    if (!chunk.getBlockState(pos.set(x, SEA - 1, z)).is(WATER)) return false;
    for (int y = top; y >= SEA; y--)
      if (chunk.getBlockState(pos.setY(y)).is(net.minecraft.tags.BlockTags.ICE)) return false;
    return true;
  }

  public static void carve(
      ChunkAccess c,
      RandomState random,
      Strata source,
      NoiseBasedChunkGenerator generator,
      boolean preview) {
    if (preview && !DistantWork.temporary(c))
      throw new IllegalArgumentException("Expected a scratch chunk");
    var climate = random.sampler();
    int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
    // Read each saved sea-level biome once. Keep the exact holder for the biome fill.
    var seaBiomes =
        new java.util.ArrayList<net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>>(
            16);
    int wet = 0;
    for (int i = 0; i < 16; i++) {
      var biome = c.getNoiseBiome((x0 >> 2) + (i & 3), 15, (z0 >> 2) + (i >> 2));
      seaBiomes.add(biome);
      if (biome.is(BiomeTags.IS_OCEAN)) wet |= 1 << i;
    }
    boolean ocean = wet != 0;
    // Include the dry side of an ocean biome boundary in the wall pass.
    for (int i = 0; i < 4 && !ocean; i++) {
      int qx = x0 >> 2, qz = z0 >> 2;
      ocean =
          source.getNoiseBiome(qx + i, 15, qz - 1, climate).is(BiomeTags.IS_OCEAN)
              || source.getNoiseBiome(qx + i, 15, qz + 4, climate).is(BiomeTags.IS_OCEAN)
              || source.getNoiseBiome(qx - 1, 15, qz + i, climate).is(BiomeTags.IS_OCEAN)
              || source.getNoiseBiome(qx + 4, 15, qz + i, climate).is(BiomeTags.IS_OCEAN);
    }
    if (!ocean) return;
    int[] grid = GRID.get();
    boolean submerged = false;
    for (int i = 0; i < 49; i++) {
      grid[i] = node(climate, x0 + 4 * (i % 7 - 1), z0 + 4 * (i / 7 - 1), source);
      submerged |= grid[i] < SEA;
    }
    if (!submerged) return;
    int[] beds = BEDS.get();
    Arrays.fill(beds, SEA);
    var pos = new BlockPos.MutableBlockPos();
    int lowest = SEA, highest = FLOOR;
    // Do not leave an uncut pillar where the original seabed happens to reach
    // Y 56. Check for open ocean at the waterline and leave that layer intact.
    int waterline = SEA - 1;
    int[] ceilings = CEILINGS.get();
    Arrays.fill(ceilings, waterline);
    int lowestCeiling = waterline;
    for (int i = 0; i < 256; i++) {
      int x = i & 15, z = i >> 4;
      int y = sample(grid, x, z);
      if (y < SEA && (wet & (1 << ((x >> 2) + (z & 12)))) != 0) {
        int old = c.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
        boolean checkCap =
            source.flatOceans
                && old >= 0
                && ((old >= waterline && OceanIslet.deepEnough(source, y))
                    // An iceberg raises the solid heightmap even in shelf water.
                    // Check floating ice independently of the dry island rule.
                    || (old > y
                        && c.getBlockState(pos.set(x0 + x, old, z0 + z))
                            .is(net.minecraft.tags.BlockTags.ICE))
                    || (old >= waterline
                        && c.getBlockState(pos.set(x0 + x, waterline, z0 + z))
                            .is(net.minecraft.tags.BlockTags.ICE)));
        // Only a confirmed isolated island can change a previously protected
        // shallow column. Rejected overhangs must keep their original support.
        if (checkCap || (old >= waterline && OceanIslet.shelfCandidate(source, y))) {
          int limit = iceCeiling(c, pos, x0 + x, z0 + z);
          // Ice on dry land can raise the heightmap above the native cap. Keep
          // the ice and test the land underneath, as in the seeded survey.
          int cap = old;
          if (source.refined && limit == Integer.MIN_VALUE) {
            while (cap >= waterline
                && c.getBlockState(pos.set(x0 + x, cap, z0 + z))
                    .is(net.minecraft.tags.BlockTags.ICE)) cap--;
          }
          boolean overhang = limit == waterline && cap > waterline
              && cap <= OceanIslet.maxTop(source)
              && (OceanIslet.extendedSurvey(source) || OceanIslet.shelves(source))
              && bareOverhang(c, pos, x0 + x, z0 + z, cap);
          if ((limit == Integer.MIN_VALUE || overhang)
              && cap >= waterline
              && OceanIslet.remove(generator, random, source, x0 + x, z0 + z, cap, y)) {
            // Clear the exposed cap through ProtoChunk to update both WG heightmaps.
            // The bulk pass below stops just short of the original waterline.
            for (int h = cap; h >= waterline; h--)
              c.setBlockState(
                  pos.set(x0 + x, h, z0 + z),
                  (h == waterline ? WATER : AIR).defaultBlockState(),
                  false);
            beds[i] = y;
          } else if (checkCap && limit > y) {
            beds[i] = y;
            ceilings[i] = limit;
            lowestCeiling = Math.min(lowestCeiling, limit);
          }
        } else if (old < waterline
            && old > y
            && c.getFluidState(pos.set(x0 + x, waterline, z0 + z)).is(FluidTags.WATER)) {
          beds[i] = y;
        }
      }
      lowest = Math.min(lowest, beds[i]);
      highest = Math.max(highest, beds[i]);
    }

    // Scratch oceans use the same depths but do not participate in gameplay support checks.
    if (!preview) Support.ocean(c, beds, waterline, ceilings);
    // Large water volumes have only one state. No individual water ticks or
    // neighbor notifications are scheduled for these stable source blocks.
    var water = WATER.defaultBlockState();
    var sections = c.getSections();
    for (int y = lowest & ~15; y <= 48; y += 16) {
      int index = c.getSectionIndex(y);
      var section = sections[index];
      if (y > highest
          && y <= 32
          && y + 15 < lowestCeiling
          && section.getClass() == LevelChunkSection.class
          && section.getStates().getClass() == PalettedContainer.class) {
        section =
            new LevelChunkSection(
                new PalettedContainer<>(
                    net.minecraft.world.level.block.Block.BLOCK_STATE_REGISTRY,
                    water,
                    PalettedContainer.Strategy.SECTION_STATES),
                section.getBiomes());
        sections[index] = section;
      } else {
        for (int i = 0; i < 256; i++) {
          int bed = beds[i];
          if (bed >= y + 15) continue;
          for (int h = Math.max(y, bed + 1); h < Math.min(ceilings[i], y + 16); h++)
            section.setBlockState(i & 15, h & 15, i >> 4, water, false);
        }
      }
      // Ocean biome cells continue below the old world floor, ending at the seabed.
      if (y < 0) {
        var current = section;
        section.fillBiomesFromNoise(
            (qx, qy, qz, s) -> {
              int x = (qx & 3) * 4 + 2, z = (qz & 3) * 4 + 2;
              return qy * 4 + 2 >= beds[z * 16 + x]
                  ? seaBiomes.get((qx & 3) + 4 * (qz & 3))
                  : current.getNoiseBiome(qx & 3, qy & 3, qz & 3);
            },
            climate,
            x0 >> 2,
            y >> 2,
            z0 >> 2);
      }
    }
    int[] footings = FOOTINGS.get();
    var oceanFloor = c.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
    for (int i = 0; i < 256; i++) {
      int x = i & 15, z = i >> 4, bed = beds[i];
      // A halo of climate samples seals steps between columns even across chunk borders.
      int toe =
          Math.min(
              Math.min(neighbor(beds, grid, x + 1, z), neighbor(beds, grid, x - 1, z)),
              Math.min(neighbor(beds, grid, x, z - 1), neighbor(beds, grid, x, z + 1)));
      // A passage below this column can still cut through the exposed side of
      // a steep step. Keep the wet cavity below the lowest adjoining floor.
      footings[i] = Math.min(bed, toe);
      if (bed == SEA && toe >= SEA) continue;
      int top = bed == SEA ? Math.min(49, oceanFloor.getHighestTaken(x, z)) : bed;
      // The original heightmap can describe a stone overhang above open water.
      // Once the overhang is cut away, a shelf placed in that water would hang
      // in midair. Let the native floor stand and seal only an exposed side.
      // Stop at the first non-water block so aquifers and caves remain intact.
      if (source.flatOceans
          && bed >= 0
          && bed < SEA
          && c.getBlockState(pos.set(x0 + x, bed, z0 + z)).is(WATER)) {
        int floor = bed - 1;
        while (floor >= -64 && c.getBlockState(pos.setY(floor)).is(WATER)) floor--;
        if (floor >= -64 && c.getBlockState(pos).blocksMotion()) {
          int old = oceanFloor.getHighestTaken(x, z);
          if (old > bed && old < waterline) oceanFloor.update(x, old, z, water);
          if (toe >= floor) continue;
          top = floor - 1;
        }
      }
      if (bed == SEA && toe >= top) continue;
      int bottom = Math.min(top, Math.min(toe, bed)) - 6;
      for (int y = top; y >= bottom; y--) {
        var block = y < -400 ? DEEPSLATE : STONE;
        if (source.flatOceans
            && source.options.generation() >= 4
            && y < -400
            && y <= bed - 4
            && y > toe) block = FrontierAbyss.stratum(x0 + x, y, z0 + z);
        if (!preview) Support.record(c, x, y, z, block.defaultBlockState());
        c.getSection(c.getSectionIndex(y))
            .setBlockState(x, y & 15, z, block.defaultBlockState(), false);
      }
      if (bed != SEA) {
        int old = oceanFloor.getHighestTaken(x, z);
        if (old > bed && old < waterline) oceanFloor.update(x, old, z, water);
      }
    }
    // DH builds the ocean before the carver stage. Its scratch chunk needs the same
    // flooded passages, arches and vents before lighting and heightmap conversion.
    if (source.modern && lowest <= Marine.HIGHEST_BED)
      Marine.decorate(c, climate, source, beds, footings, preview);
    Marine.sand(c, beds, preview);
  }

  // Carvers run before vanilla's iceberg cleanup. Blue ice introduced there
  // changes which packed ice survives. Grow and colour only thick, finished keels.
  public static void iceCore(ChunkAccess c, long seed, Strata source) {
    if (!source.hadal
        || !source.modern
        || source.options.generation() < 6
        || source.geo.get(Geology.Field.INTENSITY) == 0) return;
    int x0 = c.getPos().getMinBlockX(), z0 = c.getPos().getMinBlockZ();
    BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
    for (int i = 0; i < 16; i++) {
      int x1 = x0 + 4 * (i & 3), z1 = z0 + 4 * (i >> 2);
      var biome = c.getNoiseBiome(x1 >> 2, 15, z1 >> 2);
      if (!biome.is(net.minecraft.world.level.biome.Biomes.FROZEN_OCEAN)
          && !biome.is(net.minecraft.world.level.biome.Biomes.DEEP_FROZEN_OCEAN)) continue;
      for (int z = z1; z < z1 + 4; z++)
        for (int x = x1; x < x1 + 4; x++) {
          int base = iceCeiling(c, p, x, z);
          if (base > 55 || base < 1 || !c.getBlockState(p.set(x, base - 1, z)).is(WATER)) continue;
          if (source.options.generation() >= 7 && base < 54) {
            // Measure contiguous ice, not the heightmap (which can span water gaps).
            // Keep a full two blocks of open water under the keel. Do not replace
            // plants, structure blocks, flowing water, stone or the underlying bed.
            int thick = 0;
            for (int y = base; y < 63; y++) {
              var ice = c.getBlockState(p.setY(y));
              if (!ice.is(PACKED_ICE) && !ice.is(BLUE_ICE)) break;
              thick++;
            }
            int length = SculptedEarth.keel(seed, x, z, thick);
            int clear = 0;
            while (length > 0 && clear < length + 2 && base - clear > 1) {
              var wet = c.getBlockState(p.setY(base - 1 - clear));
              if (!wet.is(WATER) || !wet.getFluidState().isSource()) break;
              clear++;
            }
            for (int block = 1; block <= clear - 2; block++)
              c.setBlockState(p.setY(base - block), PACKED_ICE.defaultBlockState(), false);
          }
          int band = (int) (6 * smooth((noise(seed + 822, x, z, 8) + .34) * 1.3));
          if (band < 3 || !c.getBlockState(p.setY(base)).is(PACKED_ICE)) continue;
          for (int y = base + 1; y < Math.min(59, base + band); y++) {
            if (!c.getBlockState(p.setY(y + 1)).is(PACKED_ICE)
                || !c.getBlockState(p.setY(y)).is(PACKED_ICE)) break;
            c.setBlockState(p, BLUE_ICE.defaultBlockState(), false);
          }
        }
    }
  }
}
