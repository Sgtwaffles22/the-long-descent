package terrahorizons.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceDensitySampler_neoforge;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder_neoforge;
import terra.Depth;
import terra.Strata;
import terrahorizons.Heights;
import net.minecraft.core.HolderGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DhRoughSurfaceHeightFinder_neoforge.class, remap = false)
abstract class HeightMixin {
  @Shadow @Final public boolean usingCavelessDensity;
  @Unique private Heights terraHorizons$table;
  @Unique private DhRoughSurfaceDensitySampler_neoforge terraHorizons$coast;
  @Unique private int terraHorizons$sea;
  @Unique private NoiseBasedChunkGenerator terraHorizons$generator;
  @Unique private NoiseBasedChunkGenerator terraHorizons$wide;
  @Unique private RandomState terraHorizons$state;
  @Unique private terra.Ascension terraHorizons$mountains;
  @Unique private NoiseBasedChunkGenerator terraHorizons$riverTerrain;
  @Unique private RandomState terraHorizons$riverState;
  @Unique private net.minecraft.world.level.LevelHeightAccessor terraHorizons$bounds;
  @Unique private int terraHorizons$nativeTop = Integer.MAX_VALUE;
  @Unique private net.minecraft.world.level.biome.Climate.Sampler terraHorizons$sky;

  // ChunkMap applies the selected ocean shape when it binds the world's seed. DH builds
  // its fast candidates separately from the registry. Repeat the world-local substitution
  // after DH inserts each candidate, before it verifies the candidate against real heights.
  @WrapOperation(
      method = "createCavelessSamplerCandidates",
      at =
          @At(
              value = "INVOKE",
              target =
                  "Lnet/minecraft/world/level/levelgen/RandomState;create(Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;Lnet/minecraft/core/HolderGetter;J)Lnet/minecraft/world/level/levelgen/RandomState;"))
  private static RandomState terraHorizons$matchOcean(
      NoiseGeneratorSettings candidate,
      HolderGetter<NormalNoise.NoiseParameters> noises,
      long seed,
      Operation<RandomState> original,
      @Local(argsOnly = true) ServerLevel level) {
    if (Level.OVERWORLD.equals(level.dimension())
        && Depth.matches(level)
        && level.getChunkSource().getGenerator().getBiomeSource() instanceof Strata source
        && source.oceanShape.isPresent()) {
      candidate = source.oceanSettings(candidate);
    }
    return original.call(candidate, noises, seed);
  }

  // Key exact lookups by the unmodified range DH chose for this finder.
  @Inject(method = "<init>", at = @At("RETURN"))
  private void terraHorizons$init(
      ServerLevel level, RandomState state, int min, int max, CallbackInfo ci) {
    if (level != null
        && Level.OVERWORLD.equals(level.dimension())
        && Depth.supported(level.getMinBuildHeight())
        && Depth.matches(level)) {
      if (Depth.ascension(level)
          && level.getChunkSource().getGenerator().getBiomeSource() instanceof Strata skySource
          && skySource.ascension) {
        terraHorizons$mountains = skySource.mountains;
        if (level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator terrain
            && min <= 63
            && max > skySource.mountains.peak) {
          if (skySource.mountains.riverBanks) {
            terraHorizons$riverTerrain = terrain;
            terraHorizons$bounds =
                net.minecraft.world.level.LevelHeightAccessor.create(
                    level.getMinBuildHeight(), level.getHeight());
            terraHorizons$riverState = level.getChunkSource().randomState();
          }
          var noise = terrain.generatorSettings().value().noiseSettings();
          terraHorizons$nativeTop = Math.max(320, noise.minY() + noise.height());
        }
        terraHorizons$sky = level.getChunkSource().randomState().sampler();
      }
      terraHorizons$table = Heights.shared(level, state, min, max, usingCavelessDensity);
      if (level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator
          && generator.getBiomeSource() instanceof Strata source
          && source.hadal
          && state == level.getChunkSource().randomState()
          && generator.generatorSettings().value().noiseSettings().getCellHeight() == 8
          && generator.generatorSettings().value().noiseSettings().getCellWidth() == 4
          && (generator.getSeaLevel() & 7) == 7) {
        terraHorizons$coast =
            new DhRoughSurfaceDensitySampler_neoforge(state, state.router().finalDensity());
        terraHorizons$sea = generator.getSeaLevel();
        // Floating coastal layers also occur with vanilla ocean depth.
        if (source.modern && source.oceanShape.isPresent() && min <= 63 && max >= 320) {
          terraHorizons$wide = generator;
          terraHorizons$state = state;
        }
        if (source.flatOceans
            && source.options.depth() != 0
            && min < 62
            && max > terra.OceanIslet.maxTop(source) + 1) {
          terraHorizons$generator = generator;
          terraHorizons$state = state;
        }
      }
    }
  }

  @Inject(method = "createThreadLocal", at = @At("RETURN"))
  private void terraHorizons$begin(CallbackInfo ci) {
    if (terraHorizons$coast != null) terraHorizons$coast.createThreadLocal();
  }

  @Inject(method = "removeThreadLocal", at = @At("HEAD"))
  private void terraHorizons$finish(CallbackInfo ci) {
    if (terraHorizons$coast != null) terraHorizons$coast.removeThreadLocal();
  }

  // Only the public lookup. Leave DH's internal density validation and choice of sampler intact.
  @WrapMethod(method = "findYAboveSurface(II)I", remap = false)
  private int terraHorizons$lookup(int x, int z, Operation<Integer> original) {
    var table = terraHorizons$table;
    if (table == null) return original.call(x, z);
    int y = table.get(x, z);
    if (y != Heights.MISS) return y;
    int peak =
        terraHorizons$sky == null
            ? 0
            : terraHorizons$riverTerrain != null && terraHorizons$mountains.generation >= 13
                ? terraHorizons$mountains.terrainProfile(
                    terraHorizons$riverTerrain, terraHorizons$riverState, x, z).surface()
                : terraHorizons$mountains.surface(terraHorizons$sky, x, z);
    // In sculpted worlds the caveless estimate can hide a narrow channel even
    // when it reports solid land well above sea level. Resolve only overlapping
    // native and raised columns. Skyline peaks and untouched land keep the fast paths.
    if (peak >= 62
        && peak < terraHorizons$nativeTop
        && terraHorizons$riverTerrain != null
        && terraHorizons$mountains.generation >= 7) {
      int resolved =
          terra.PreviewGrid.surface(
              terraHorizons$riverTerrain,
              terraHorizons$riverState,
              terraHorizons$bounds,
              terraHorizons$mountains,
              x,
              z);
      table.put(x, z, resolved);
      return resolved;
    }
    if (peak > 63
        && peak <= 100
        && terraHorizons$mountains.generation >= 1
        && terraHorizons$mountains.profile(terraHorizons$sky, x, z).island()) {
      int island = Math.max(peak + 1, original.call(x, z));
      table.put(x, z, island);
      return island;
    }
    // Rough density can mistake a narrow river between two steep faces for
    // dry land. Use the same sea-level confirmation as the playable columns.
    if (peak > 63
        && terraHorizons$riverTerrain != null
        && terraHorizons$mountains.valleyWater(
            terraHorizons$riverTerrain, terraHorizons$riverState, x, z)) {
      table.put(x, z, 63);
      return 63;
    }
    if (peak >= 62
        && terraHorizons$mountains.generation >= 6
        && terraHorizons$mountains.profile(terraHorizons$sky, x, z).outlet()) {
      table.put(x, z, peak + 1);
      return peak + 1;
    }
    if (peak >= terraHorizons$nativeTop) {
      table.put(x, z, peak + 1);
      return peak + 1;
    }
    if (peak == 62 && terraHorizons$mountains.profile(terraHorizons$sky, x, z).inlet()) {
      table.put(x, z, 63);
      return 63;
    }
    y = original.call(x, z);
    if (peak > 63
        && y <= 64
        && terraHorizons$riverTerrain != null
        && terraHorizons$mountains.openWater(
            terraHorizons$riverTerrain, terraHorizons$riverState, x, z)) {
      table.put(x, z, 63);
      return 63;
    }
    // A rough estimate just above a ledge can conceal the actual
    // slope. Confirm those boundary cells against full terrain.
    if (terraHorizons$riverTerrain != null
        && terraHorizons$mountains.naturalValleys
        && peak > 67
        && y > peak + 1
        && y <= peak + 8
        && ((x | z) & 3) == 0) {
      y =
          terraHorizons$riverTerrain.getBaseHeight(
              x,
              z,
              net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,
              terraHorizons$bounds,
              terraHorizons$riverState);
      table.put(x, z, y);
      return y;
    }
    // A raised slope wins over every shoreline correction. Keep the
    // native result for higher outcrops without resampling underwater noise.
    if (peak > 64 && y <= peak + 1) {
      table.put(x, z, peak + 1);
      return peak + 1;
    }
    if (terraHorizons$wide != null && y > 65)
      y = terra.HighlandSupport.corrected(terraHorizons$wide, terraHorizons$state, x, z, y);
    // DH estimates a rough height using caveless density. At the sea transition
    // that can move the shore by a whole cell. Check the seeded terrain density
    // at the two ends of the enclosing vertical cell, only on grid nodes.
    int sea = terraHorizons$sea;
    if (terraHorizons$coast != null && ((x | z) & 3) == 0 && y >= sea - 2 && y <= sea + 1) {
      double lo = terraHorizons$coast.sampleValue(x, sea - 7, z);
      double hi = terraHorizons$coast.sampleValue(x, sea + 1, z);
      if (lo > 0 && hi < 0) {
        int estimate = sea - 7 + (int) Math.ceil(8 * lo / (lo - hi));
        if (Math.abs(estimate - y) <= 2) y = estimate;
      }
    }
    // Require a confirmed island removal or an already submerged native
    // shelf. Keep DH's actual underwater estimates and raised land intact.
    if (terraHorizons$generator != null
        && y >= 63
        && terra.OceanIslet.submergedPreview(
            terraHorizons$generator, terraHorizons$state, x, z, y - 1)) y = 61;
    if (peak > 63) y = Math.max(y, peak + 1);
    table.put(x, z, y);
    return y;
  }
}
