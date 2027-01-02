# Terra Core v1

**Public API for Terra Profunda 7.4.2** · Minecraft 1.21.1 · NeoForge 21.1.269 · Java 21

Terra Profunda provides the API in its own JAR under `terra.api.v1`. The mod ID stays `terra`. Players install only the mods they want. There is no extra Terra Core JAR or configuration.

The v1 contract first shipped with 7.1.0. Terra Core 1.0.0 also provides reusable source modules for local utilities. Only this API handles communication between mods.

## Compile an optional integration

Put the Terra Profunda JAR on your compile classpath. For a Gradle project using a local copy, add this inside the dependencies block.

```groovy
compileOnly files("libs/terra-profunda-1.21.1-7.4.2.jar")
```

For local testing, put the full mod in the test instance's mods folder. Keep all provider classes out of your distributable. For a server, put matching mods on the client and server. The Bellwake and Abandoned Mines source packages use the same compile-only dependency through the TERRA_API environment variable.

## Detect v1 once

Terra 7.0.0 also uses the ID `terra`. Check the public class before invoking the integration. Do this after mod discovery. Keep API event types out of automatically scanned subscribers and common startup signatures.

```java
static boolean hasTerraCore() {
    try {
        Class.forName("terra.api.v1.TerrainApi", false, MyMod.class.getClassLoader());
        return true;
    } catch (ClassNotFoundException absent) {
        return false;
    }
}
```

Replace MyMod with your entry point. Cache the result for the process. Only call your integration when the result is true. Otherwise use your normal generator logic. For older Terra versions you may need to skip placements that depend on predicting ocean carving.

## Query terrain during generation

Use `terra.api.v1.TerrainApi`. All coordinates are block coordinates. Pass the current task's biome source and climate sampler together. These read-only queries do not request neighboring chunks. Avoid keeping generation contexts after a task ends.

| Method | Contract |
| --- | --- |
| `isTerra(source)` | Identifies a Terra biome source, including classic presets. |
| `isHadal(source)` | Identifies a deep-ocean profile, including Ascension. |
| `integratedNetherTop(source)` | OptionalInt with the inclusive roof Y. Empty for other generators and separate Nether worlds. |
| `isPreview(region)` | Identifies Terra's temporary Distant Horizons preview regions. Skip persistent work in these regions. |
| `hasHadalCarving(context)` | Checks that the structure context has both a Hadal source and the expected vertical range. |
| `oceanFloorY(context, x, z)` | Predicts the first block above the solid floor. Returns the generator's OCEAN_FLOOR_WG height outside applicable ocean columns. |
| `overlapsHadalOcean(source, sampler, minX, minZ, maxX, maxZ, roofY)` | Tests a horizontal footprint against the Hadal carving field. Includes nearby interpolation samples and six blocks of roof clearance. |

For a structure using `Structure.GenerationContext ctx`, this example places its base at the predicted first water block. Validate the biome, water and clearance separately. Later features, terrain edits and structures can change the final floor.

```java
int firstWaterY = TerrainApi.oceanFloorY(ctx, x, z);
int solidFloorY = firstWaterY - 1;
```

For a dry gallery, use ordered, inclusive bounds. This example follows the 24-block mine clearance and caps the coast test at Y 54 because dry samples can reach sea level. These are placement choices made by Abandoned Mines. The ocean test alone does not detect aquifers, lakes or ordinary Overworld water.

```java
var source = ctx.biomeSource();
int minY = ctx.heightAccessor().getMinBuildHeight();
int floor = Math.max(minY, TerrainApi.integratedNetherTop(source).orElse(minY)) + 24;
boolean risk = TerrainApi.overlapsHadalOcean(source, ctx.randomState().sampler(),
    minX, minZ, maxX, maxZ, Math.min(roofY, 54));
```

## Extend underwater effects on the client

Register the listener on the NeoForge game bus once during client setup, after checking for v1. Keep the listener in its own client integration class. During a deep dive, Terra posts a DiveEvent when a loaded camera chunk is available and at least one dive effect is enabled.

```java
static void register() {
    NeoForge.EVENT_BUS.addListener(MyDiveIntegration::onDive);
}

private static void onDive(terra.api.v1.DiveEvent event) {
    if (!event.connected() && isFloodedHull(event.chunk(), event.eye(), event.seaLevel())) {
        event.connectToOcean();
    }
    if (wearingInspectionGear()) event.suppressFade();
}
```

Supply your own hull and equipment checks. Read only loaded blocks, keep checks cheap and release the chunk reference at the end of the callback. Connection and fade suppression are additive for this tick. Suppression preserves ambient calls. The event does not change server pressure damage or world lighting.

## Compatibility boundary

The v1 contract consists of the public types in `terra.api.v1`. The version is part of the package name. Extend v1 compatibly and use a new package for breaking changes. Internal classes, fields, mixins, preset implementation and client render methods are outside the contract. The existing licenses on all three mods remain unchanged.
