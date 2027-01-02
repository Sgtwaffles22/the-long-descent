package terra;

import it.unimi.dsi.fastutil.longs.*;
import java.lang.ref.WeakReference;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.*;

/**
 * Decide from the seeded waterline, including adjoining chunks, before decoration. No neighbour
 * reads, so scratch terrain and playable chunks agree in any generation order.
 */
public final class OceanIslet {
  private static final int WATERLINE = 62, SHELF_AREA = 2048, OLD_DROP = 48;
  // A shelf needs a low cap and a continuous band of water around the whole patch.
  // At least half of the distinct water columns on its rim must form a steep face.
  private static final int SHELF_DROP = 16, STEEP_DROP = 24, SHELF_TOP = 69;
  // Only extend the survey when every point, including the wet rim, would sit
  // over at least 254 blocks of water. Keep work and memory bounded per worker.
  private static final int DEEP_DROP = 254, MAX_AREA = 8192;

  // Retain the original cutoff for ice and existing terrain profiles.
  static boolean deepEnough(Strata source, int bed) {
    return WATERLINE - bed >= (source.refined ? OLD_DROP : DEEP_DROP);
  }

  static boolean shelves(Strata source) {
    return source.blended && source.options.shelfIslets() && source.options.depth() != 0;
  }

  static boolean shelfCandidate(Strata source, int bed) {
    return WATERLINE - bed >= SHELF_DROP && shelves(source);
  }

  private static boolean eligible(Strata source, int bed) {
    return deepEnough(source, bed) || shelfCandidate(source, bed);
  }

  public static int maxTop(Strata source) {
    return source.refined ? 76 : 69;
  }

  private static final LevelHeightAccessor SLICE = LevelHeightAccessor.create(48, 32);
  private static final ThreadLocal<OceanIslet> LOCAL = ThreadLocal.withInitial(OceanIslet::new);
  private final Long2BooleanOpenHashMap answers = new Long2BooleanOpenHashMap();
  private final Long2ByteOpenHashMap ocean = new Long2ByteOpenHashMap();

  // An exact native height query builds a NoiseChunk. Share just that integer across
  // generation workers. A slot contains two signed 26-bit positions and the height,
  // published in one atomic write. Eviction or a different world only costs a miss.
  private static final class Heights {
    private static final int MASK = 32767;
    final WeakReference<NoiseBasedChunkGenerator> owner;
    final WeakReference<RandomState> seed;
    final java.util.concurrent.atomic.AtomicLongArray entries =
        new java.util.concurrent.atomic.AtomicLongArray(MASK + 1);

    Heights(NoiseBasedChunkGenerator generator, RandomState random) {
      owner = new WeakReference<>(generator);
      seed = new WeakReference<>(random);
    }
  }

  // Separate the most recent worlds. Alternating a server and a scratch
  // generator on one worker must not allocate a new 256 KiB array per switch.
  private static final Heights[] shared = new Heights[4];
  private static int next;
  private Heights heights;

  private static synchronized Heights heightsFor(
      NoiseBasedChunkGenerator generator, RandomState random) {
    for (var h : shared)
      if (h != null && h.owner.refersTo(generator) && h.seed.refersTo(random)) return h;
    return shared[next++ & 3] = new Heights(generator, random);
  }

  private final LongOpenHashSet seen = new LongOpenHashSet();
  private final long[] land = new long[MAX_AREA];
  private final int[] frontier = new int[MAX_AREA];
  private int size;
  private final int[] cell = new int[16];

  static boolean extendedSurvey(Strata source) {
    return source.blended && source.ascension && source.options.generation() >= 14;
  }

  private static int limit(Strata source, int bed) {
    if (!source.blended) return source.refined ? 1024 : 160;
    return extendedSurvey(source) && WATERLINE - bed >= DEEP_DROP
        ? MAX_AREA : SHELF_AREA;
  }

  private OceanIslet() {}

  /** A caveless estimate can put a dry fringe just outside a removed island.
   * Confirm those low ocean samples against the seeded waterline. A preview
   * correction alone must never authorize excavation in playable terrain. */
  public static boolean submergedPreview(
      NoiseBasedChunkGenerator generator, RandomState random, int x, int z, int estimatedTop) {
    if (!(generator.getBiomeSource() instanceof Strata source)
        || !source.flatOceans
        || estimatedTop < WATERLINE
        || estimatedTop > maxTop(source)
        || generator.getSeaLevel() != WATERLINE + 1
        || !oceanAt(generator, random, x, z)) return false;
    int bed = HadalOcean.seabed(random.sampler(), x, z, source);
    return remove(generator, random, source, x, z, estimatedTop, bed)
        || (shelfCandidate(source, bed) && waterline(generator, random, x, z) < WATERLINE);
  }

  public static boolean remove(
      NoiseBasedChunkGenerator generator,
      RandomState random,
      Strata source,
      int x,
      int z,
      int top,
      int bed) {
    if (!source.flatOceans
        || top < WATERLINE
        || top > maxTop(source)
        || !eligible(source, bed)
        || generator.getSeaLevel() != WATERLINE + 1
        || generator.getBiomeSource() != source) return false;
    var cache = forWorld(generator, random);
    long key = ChunkPos.asLong(x, z);
    if (cache.answers.containsKey(key)) return cache.answers.get(key);
    if (!cache.oceanAt(source, random.sampler(), x, z)) return false;
    boolean tiny = cache.survey(generator, random, source, x, z);
    for (int i = 0; i < cache.size; i++) cache.answers.put(cache.land[i], tiny);
    return tiny;
  }

  private static OceanIslet forWorld(NoiseBasedChunkGenerator generator, RandomState random) {
    var cache = LOCAL.get();
    if (cache.heights == null
        || !cache.heights.seed.refersTo(random)
        || !cache.heights.owner.refersTo(generator)) {
      cache.heights = heightsFor(generator, random);
      cache.answers.clear();
      cache.ocean.clear();
    } else if (cache.answers.size() >= 8192) cache.answers.clear();
    return cache;
  }

  // Preview and survey query the same sea-level quart. Never cache a
  // height decision at quart resolution, only the ocean biome predicate.
  public static boolean oceanAt(
      NoiseBasedChunkGenerator generator, RandomState random, int x, int z) {
    return forWorld(generator, random)
        .oceanAt((Strata) generator.getBiomeSource(), random.sampler(), x, z);
  }

  private boolean oceanAt(
      Strata source, net.minecraft.world.level.biome.Climate.Sampler climate, int x, int z) {
    long key = ChunkPos.asLong(x >> 2, z >> 2);
    byte answer = ocean.get(key);
    if (answer == 0) {
      if (ocean.size() >= 4096) ocean.clear();
      answer =
          (byte)
              (source.getNoiseBiome(x >> 2, 15, z >> 2, climate).is(BiomeTags.IS_OCEAN) ? 1 : -1);
      ocean.put(key, answer);
    }
    return answer == 1;
  }

  // Query just the sea-level slice of native terrain. Include diagonal links so
  // a narrow peninsula can't be cut off. Reject the whole patch on any uncertainty.
  private boolean survey(
      NoiseBasedChunkGenerator generator, RandomState random, Strata source, int x, int z) {
    seen.clear();
    size = 0;
    int nativeTop = top(generator, random, x, z);
    if (nativeTop < WATERLINE || nativeTop > maxTop(source)) return false;
    land[size++] = ChunkPos.asLong(x, z);
    seen.add(land[0]);
    var climate = random.sampler();
    // Visit the leading edge first. On a mainland this reaches a protected
    // coast or tall point much sooner. Acceptance still requires the entire rim.
    // Include the starting column too. The cap can only shrink as we discover
    // shallower ground, so the outcome is independent of traversal order.
    int firstBed = HadalOcean.seabed(climate, x, z, source);
    if (!eligible(source, firstBed)) return false;
    int areaLimit = limit(source, firstBed);
    boolean shelf = WATERLINE - firstBed < OLD_DROP;
    int highest = nativeTop, rim = 0, steep = 0;
    int pending = 1;
    frontier[0] = 0;
    while (pending != 0) {
      long point = land[frontier[--pending]];
      int u = ChunkPos.getX(point), v = ChunkPos.getZ(point);
      for (int a = u - 1; a <= u + 1; a++)
        for (int b = v - 1; b <= v + 1; b++) {
          long p = ChunkPos.asLong(a, b);
          if (!seen.add(p)) continue;
          // A previously rejected connected piece of land rules out
          // this entire candidate. Water and unknown columns are never cached.
          if (answers.containsKey(p) && !answers.get(p)) return false;
          int bed = HadalOcean.seabed(climate, a, b, source);
          if (!eligible(source, bed) || !oceanAt(source, climate, a, b)) return false;
          if (areaLimit > SHELF_AREA && WATERLINE - bed < DEEP_DROP) {
            areaLimit = SHELF_AREA;
            if (size > areaLimit) return false;
          }
          // A single shallow point switches the entire component to the
          // stricter height and rim tests, including columns visited earlier.
          shelf |= WATERLINE - bed < OLD_DROP;
          if (shelf && highest > SHELF_TOP) return false;
          int h = top(generator, random, a, b, source.blended);
          if (h < WATERLINE) {
            rim++;
            if (WATERLINE - bed >= STEEP_DROP) steep++;
            continue;
          }
          highest = Math.max(highest, h);
          // Bound the work by connected area, not the bounding box. A narrow
          // islet may cross several chunks yet expose a very small grass cap.
          if (h > (shelf ? SHELF_TOP : maxTop(source)) || size >= areaLimit) return false;
          frontier[pending++] = size;
          land[size++] = p;
        }
    }
    return !shelf || (highest <= SHELF_TOP && rim > 0 && steep * 2 >= rim);
  }

  static int waterline(NoiseBasedChunkGenerator generator, RandomState random, int x, int z) {
    return forWorld(generator, random).top(generator, random, x, z);
  }

  private int top(NoiseBasedChunkGenerator generator, RandomState random, int x, int z) {
    return top(generator, random, x, z, false);
  }

  private int top(NoiseBasedChunkGenerator generator, RandomState random, int x, int z, boolean batch) {
    boolean cacheable = (x >> 25 == 0 || x >> 25 == -1) && (z >> 25 == 0 || z >> 25 == -1);
    long key = ((long) x << 38) | ((z & 0x3ffffffL) << 12);
    int slot = (x + 1765 * z) & Heights.MASK;
    if (cacheable) {
      long entry = heights.entries.get(slot);
      if (entry != 0 && (entry & ~4095L) == key) return (int) (entry & 4095);
    }
    // Only the connected survey walks adjacent blocks. Keep isolated lookups cheap.
    if (batch && cacheable && WaterlineCell.sample(generator, random, SLICE, x, z, cell)) {
      for (int i = 0; i < 16; i++) {
        int a = (x & ~3) + (i & 3), b = (z & ~3) + (i >> 2);
        long k = ((long) a << 38) | ((b & 0x3ffffffL) << 12);
        heights.entries.set((a + 1765 * b) & Heights.MASK, k | cell[i]);
      }
      return cell[(x & 3) + 4 * (z & 3)];
    }
    int height = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, SLICE, random) - 1;
    if (cacheable && height >= 47 && height <= 79) heights.entries.set(slot, key | height);
    return height;
  }
}
