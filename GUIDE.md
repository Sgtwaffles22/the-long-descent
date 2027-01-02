# Terra Profunda 7.4.2 · Player guide

[World settings](#creating-a-world) · [Server presets](#server-presets) · [Client settings](#in-game) · [Build from source](#building-from-source)

## Installation

Terra Profunda embeds the Terra Core utilities and provides the `terra.api.v1` world API. No separate Terra Core JAR is required. [Developer guide](docs/Terra-Core-v1.md)

**World compatibility.** For versions before 7.0, keep the original instance and saves on their original version. Start a fresh world in a separate instance for 7.x. The mod ID, registries, assets and commands now use `terra`. Existing 7.x worlds keep their saved terrain settings.

Use **Minecraft Java Edition 1.21.1**, **Java 21** and **NeoForge 21.1.x**. The release was tested with NeoForge 21.1.269.

1. Close the game and place `terra-profunda-1.21.1-7.4.2.jar` in the instance’s `mods` folder. For multiplayer, install the same JAR on the server and every client.
2. Launch the NeoForge profile and look for **Terra Profunda** in **Mods**. The internal ID is `terra`.
3. Choose **Ascension** or **Terra Profunda** when creating a world. Minecraft’s **Default** preset uses its standard height.

Create a fresh **Ascension** world to try Classic Peaks. Existing 7.x worlds keep their saved terrain style and landforms.

Terra Profunda works on its own. Distant Horizons and Sodium provide optional rendering features.

## Creating a world

Open **Create New World → World → World Type**. Select a row to expand its own settings. A checkmark shows the active choice.

The Ascension presets use generation 15. The standard Terra Profunda presets keep generation 11. Both ocean sizes use the same mountain rules. Larger seas shift the coastlines and can move a range inland or leave it under water.

The Y 500 peak limit and Y 767 build limit apply to new Ascension worlds. The underground generator and integrated Nether are unchanged.


| World type | Mountains | Build limit | World floor |
| --- | --- | --- | --- |
| Ascension | Alpine ranges up to Y 500 | Y 767 | Y −2032 |
| Terra Profunda | Standard peaks | Y 319 | Y −2032 |

Each row keeps its own terrain draft while you switch between them in the dropdown. The seed applies to the whole world. For a first trip, leave **Large Oceans** off and **Integrated Nether** on. You’ll get standard continents, deep oceans and a route through the caves into the Nether.

Open **Advanced Terrain Settings** to customize the world. Choose a preset under **Terrain presets and seed preview** before adjusting individual controls. A preset replaces your draft. Cycle through **Map**, **Depth** and **Section** to compare settings. Section shows a west–east slice at Z 0. Select **Done** on each screen to apply your choices.

### Living Atlas

Open **Advanced Terrain Settings → Living Atlas** after choosing your terrain preset and seed. Hover over the map for X, Z and approximate Y. Click to center the view, zoom from 128 to 4 blocks per sample with **−** and **+**, or return to the origin with **Recenter**. The preview uses the seed and climate sampler. It skips structures and vegetation, and narrow channels can disappear between samples.

**Frequency** changes where regional relief, high streams and deep chambers occur. **Intensity** changes relief strength, the drop along high streams and the scale of deep chambers. Both start at 100% and range from 0 to 200%. They work alongside the existing mountain, ocean, cave and Nether controls. The classic-height Terra Profunda preset retains its standard surface. Use Ascension for the new mountain and coastal forms.

**Reset** in the atlas restores its two controls. **Cancel** discards the atlas edits. Press **Done** on the atlas and again on Advanced Terrain Settings to apply them to this world.

### The ascent

In **Ascension**, open **Advanced Terrain Settings → Mountain settings**. Changes apply to the new world when you press **Done** on each screen. Use **Defaults** to reset this page or **Cancel** to discard the latest edits.

| Setting | Default | Effect |
| --- | --- | --- |
| Mountain Style | Classic Peaks | Classic Peaks uses the first Ascension ridges with layered Perlin noise at the 5.0.1 scale. Grand adds the 5.0.2 passes. Rolling rounds the summits, Balanced adds occasional crags and Alpine sharpens ridges. |
| Peak limit | Y 500 | Sets the upper limit for added ridges from Y 256 to Y 500. Existing Minecraft terrain can still exceed a low setting. Building remains possible to Y 767. |
| Snow line | Y 300 | Sets the average snow elevation from Y 160 to Y 500. Local conditions vary along the slopes. |
| Frequency | 100% | Adjusts how often ranges appear from 25% to 175%. Oceans still interrupt ranges. |
| Ruggedness | 100% | Adjusts the size of rolling rises along the ridge from 0% to 200%. |
| Mountain caves | On | Allows high galleries, rock arches and river tunnels. Underground cave generation is independent. |
| Waterfalls | On | Adds drops to mountain streams. Turn it off for gradual outlets. |

All new Ascension styles use taiga, meadow, grove, snowy slopes, jagged peaks, frozen peaks and High Peaks in the mountains. The original snow and tree bands follow altitude. New worlds omit the later volcanoes, glacial valleys, cliff inlets, banded mesas and extra habitats. Existing 7.x saves keep their stored feature settings.

### High Peaks

In a new Ascension world, run `/terra locate biome terra:high_peaks` with cheats or permission level 2. The generator surveys nearby sea-level channels and ocean shelves. It leaves the shore low, then lets the slopes climb more quickly as they move inland. The other mountain biomes still appear below the summits.

High Peaks follows the surface of dry ridges that reach both Y 256 and the local snow line. A very high snow line or low peak limit can make the biome rare or absent. The snow line still varies with local conditions. Summits have rock and snow, no trees of their own and a chance of goats. Alpine storms and drifting snow use your existing weather settings.

For a quick visit, use seed `-5502766999847365717` with Classic Peaks, default controls and Integrated Nether. Fly in Creative or Spectator mode before teleporting above a summit.

| Ocean setting | Teleport above High Peaks | Measured surface |
| --- | --- | --- |
| Standard | `/tp @s 5600 435 6480` | Y 424 |
| Large | `/tp @s 5616 402 6496` | Y 391 |

### Ocean islands

New worlds with **Deep** or **Hadal** depth check low islands in both Terra Profunda and Ascension. The rule works with standard and larger oceans. Vanilla depth keeps Minecraft’s seabed.

- **On shelves**, the generator traces exposed land in all eight directions, including diagonal links across chunks. It only clears patches of at most 2,048 columns reaching no higher than Y 69. The entire patch and its water border must be in ocean biomes with at least 16 blocks of predicted depth. At least half of the distinct surrounding water columns must be 24 blocks deep or more.
- **In deeper water**, the earlier rules still apply. When the entire area is at least 48 blocks deep, low islands up to Y 76 and 2,048 columns can give way to open water. Ascension allows up to 8,192 columns when the whole area is at least 254 blocks deep.

The setting is saved as `terrain.shelf_islets` on the Overworld biome source. Worlds without this field keep their original shoreline rules even in unexplored chunks. To see the change on the same seed, create a new world.

### River tunnels

In a fresh Ascension world, leave **Mountain caves** on to allow river tunnels in all five mountain styles. A crossing needs an inland river with a continuous route, solid banks on both sides and open approaches. The roof follows the bend and leaves five to ten air blocks above the water. Ineligible rivers keep the open valley. The separate **Underground rivers** option controls the deeper cave system.

For a quick test in Creative mode use seed `-5502766999847365717`, Classic Peaks, default mountain controls and Integrated Nether. These positions are near the water at opposite ends of each passage.

| Ocean setting | First entrance | Second entrance |
| --- | --- | --- |
| Standard | `/tp @s 432 64 609` | `/tp @s 414 64 657` |
| Large | `/tp @s -991 64 684` | `/tp @s -1059 64 692` |

### A seed to explore

Use the numeric seed `0` with Ascension, standard oceans and the default mountain settings. The coordinates below mark terrain features, so approach from above in Creative or Spectator mode.

| Landmark | X | Y | Z |
| --- | ---: | ---: | ---: |
| Classic Peaks viewpoint | 5190 | 427 | 11404 |
| Underground lake | −768 | −1088 | −256 |
| Moss and dark oak grove | −256 | −1088 | −256 |
| Crystal chamber | 256 | −1050 | 256 |
| Integrated Nether lava fall | 0 | −1951 | 252 |
| Deep gallery above a crossing | 256 | −760 | 232 |
| Sandy ocean plain | −8192 | −1028 | −3488 |
| Trench floor | −5792 | −1728 | −1664 |
| Integrated Nether crossing | 0 | −1908 | 0 |

These are landmark coordinates, including blocks under water and near lava. Use Spectator mode for the deep sites. Keep Integrated Nether enabled with its default thickness.

Follow the treeline into meadow and snow. Some ranges have high lakes, cascades and lower pools. The highest peaks leave 267 blocks of build space. The client shows the nearest cloud deck as you ascend, respecting the Minecraft cloud setting.

### Server presets

To start a new server world, set `level-type` in `server.properties` before generating the world. For example, `level-type=terra:ascension_large` selects Ascension with Large Oceans and an integrated Nether. Existing worlds keep their stored generator and terrain style.

| Terrain | Ocean size | Integrated Nether | Separate Nether |
| --- | --- | --- | --- |
| Ascension | Standard | `terra:ascension` | `terra:ascension_vanilla` |
| Ascension | Large | `terra:ascension_large` | `terra:ascension_large_vanilla` |
| Terra Profunda | Standard | `terra:hadal` | `terra:hadal_vanilla` |
| Terra Profunda | Large | `terra:large_oceans` | `terra:large_oceans_vanilla` |

High Peaks is a biome inside Ascension. Use `/terra locate biome terra:high_peaks` to find it.

### Coastlines and icebergs

In newly generated terrain, Large Oceans checks whether high rock connects back to the coast, including across chunk boundaries. Icebergs can float freely over shelf water.

### High mountain weather

Look for valley mist near sunrise and passing wisps between the peaks. Enable clouds and set particles to All for the wisps. Exposed ridges catch more wind. Sheltered slopes muffle it. The ambience setting also controls the sound of nearby waterfalls.

In compact Ascension worlds, the air clears gradually as you climb exposed slopes. Clear weather shifts the start of fog farther away. With Minecraft clouds on, mist collects in sheltered valleys, especially at dawn and in rain. Small wisps form where cloud decks meet a slope with particles set to All.

Wind builds from a breeze to a hollow summit wind. Exposed slopes are louder than the sheltered side of a ridge. Four gusts rotate without immediate repeats. A roof or high cave muffles the wind and stops the gusts. Diving silences the mountain sounds. In open air at Y 180 or higher, listen for a distant rumble or the crack of nearby glacier ice. In snowy mountains, an occasional distant avalanche joins these sounds. Avalanches are sound effects and leave blocks in place. The first sound takes 30–75 seconds of exposure. Later sounds are spaced 90–210 seconds apart.

Open **Esc → Terra Profunda → Wind & weather**. Use the arrow keys for small adjustments. Set any percentage to zero to turn that effect off. Press **Done** on both screens to save. Minecraft’s **Ambient/Environment** volume also applies.

| Setting | Default | Effect |
| --- | --- | --- |
| Wind from Y | 200 | Sets where the breeze begins, from Y 144 to Y 512. |
| Wind volume | 100% | Controls wind and gusts. |
| Sheltered wind | 25% | Sets how much wind you hear under cover. |
| Mountain ambience | 65% | Adjusts rockfalls, glacier cracks, avalanches, coastal wash and cave echoes. Zero also disables shore spray. |
| Drifting snow | 75% | Changes local blowing snow independently of vanilla snowfall. Minimal particles turns off drifts. |
| Whiteout intensity | 65% | Sets how far visibility drops during short alpine squalls. |

Snow skims exposed ridges even in fair weather. During a sustained thunderstorm on snowy slopes or jagged and frozen peaks, a whiteout can last 12 seconds, including three seconds each to fade in and out. Take shelter to clear the view. The effects leave snow accumulation and the weather cycle unchanged.

Choose a style before creating the world. **Ruggedness** adjusts local rock detail within that style. For a quieter skyline, start with **Rolling** and lower Ruggedness. Compare styles on the same seed in the Living Atlas.

Look for sandy or gravelly banks in the valleys. As the slope rises, patches of forest give way to meadows, exposed rock and snow. Mountain lakes have a shallow shelf around the rim and streams widen below the falls.

In a fresh Ascension world, look for meadows on the gentler foothills and rock arches on high, dry spurs. The **Mountain caves** switch also controls these openings.

### Oceans and trenches

**Oceans** controls the coastline. **Normal** keeps the standard continent layout. **Large** and **Massive** widen the seas. Choose **Depth** independently.

| Depth | Basin | Trench floor |
| --- | --- | --- |
| Vanilla | Natural seabed | No added trenches |
| Deep | Y −343 | Y −576 |
| Hadal | Y −1028 | Y −1728 |

These values use the default 256-layer integrated Nether. A thicker Nether raises the Hadal floors. On the **Oceans** preview tab, increase **Shelf width** for a longer shallow approach or set **Trenches** to zero for basins alone.

The slopes step down through ledges and gullies. Far offshore, faults can split into branching trenches with exposed rock bands. The deep basins and trenches have level sandy floors. Vents, flooded passages and structures can interrupt the sand. Shipwrecks, monuments, ruins and ocean portals have foundation checks near steep slopes.

### Caves, rivers and ores

**Caves** sets the size of chambers. Try **Large** or **Colossal** for taller spaces. **Frequency** ranges from 50% to 150%. Enable **Underground rivers** for winding waterways, waterfalls and lakes.

Look between about Y −530 and −1040 for galleries with a sunken gorge. A stone causeway passes between flared columns. The Caves and Frequency controls affect their size and occurrence.

The nine cave biomes are Moss Hollows, Opal Galleries, Rime Vaults, Fungal Depths, Crystal Caverns, Subterranean Lakes, Forgotten Forest, Frozen Abyss and Magma Fissures.

At 100% **Ore yield**, the cave generator repeats the Y −64 through 63 ore distribution every 128 blocks below Y −64. Each band rolls its own veins. All nine biomes can contain coal, iron, copper, gold, redstone, lapis, diamonds and emeralds. A large open cavern leaves less rock for veins.

**Modded ores** allows compatible veins such as Create zinc. **Modded caves** allows additional cave biomes. The integrated Nether uses its own ore placement and the five vanilla Nether biomes.

### Faults and surface openings

**Openings** controls where deep faults can break through dry land as cracks or sinkholes. Choose **Off**, **Rare**, **Occasional** (default) or **Frequent**. For underground faults only, select **Off**. Setting **Geology → Faults** to zero disables both faults and their openings.

Approach cracks from the side. A distant preview can show solid ground until the nearby chunk loads.

### Integrated Nether

With **Integrated Nether** on, the default Nether starts at Y −1777 and reaches the world floor at Y −2032. Choose 256 to 512 layers in steps of 64 to move the entrance higher. Turn the option off to travel by portal to the separate Nether.

The new lava rifts follow winding paths beneath the five Nether biomes. Look for magma along the lava shore and piers supporting the crossings. The existing vault, lava sea and volcanism controls shape these features. The rifts stay clear of the entrance and world floor.

## Commands

Commands require permission level 2. Run `/terra locate biome` for a clickable prompt. Type a space after `biome` and press Tab to choose a biome or tag. Use `/terra locate biome terra:crystal_caverns` for Crystal Caverns, `/terra locate biome minecraft:plains` for plains or `/terra locate biome #minecraft:is_ocean` for an ocean. The search uses the current dimension and Minecraft’s standard search limits.

On Terra Profunda terrain, direct player calls through both `/locate biome` and `/terra locate biome` return a search confirmation. You can move while the search runs. Distances refer to your position at submission. The server admits one search per player, up to eight in total. Disconnecting, reloading data or stopping the server clears pending work. Run the command again after a reload if needed.

The console, command blocks and commands that capture results still receive the distance immediately on completion. These calls remain synchronous and can still delay a tick. Use the direct player command when exploring.

With structures enabled, run `/terra locate fortress` or `/terra locate bastion` in the integrated Overworld. For the separate Nether, enter that dimension and use `/locate structure`.

## In game

Open **Esc → Terra Profunda** or **Mods → Terra Profunda → Config**. On narrow screens, look for **TP** in the pause menu. Select **Done** in each submenu and again on the parent screen. Client preferences live in `config/terra-client.toml`. Server integration files use the `terra-` prefix in `config/`.

The upper controls adjust ocean depth, darkness and sounds. Under **View & atmosphere**, select **Vertical distance**, **Fog distance**, **Wind & weather** or **Distant Horizons**. On smaller screens the title replaces the illustrated banner. The controls stay in the same order.

- **Ocean visibility** changes how much of the ocean you see from above.
- **Dive fade** darkens open water gradually from 24 to 224 blocks below sea level. Light sources, Night Vision and Conduit Power help you see.
- **Deep calls** adds occasional ambient sounds at least 160 blocks down. Adjust **Ambient/Environment** volume or enable subtitles.
- **Vertical distance** starts at **Renderer default**. A manual limit uses 16-block sections and cannot exceed your horizontal distance. With Sodium 0.8.15 and a nonzero limit, **Extra shaft depth** extends the view below you. The far-right setting includes all loaded columns and costs more memory.
- **Distant Horizons** controls distant previews and local generation work. See [performance settings and troubleshooting](PERFORMANCE.md).

### Fog distance

Open **Fog distance** and choose **Underground caves** or **Integrated Nether**. Each has two sliders.

1. Move **Distance** right to choose where fog becomes opaque, up to 512 blocks in steps of four. The visible terrain range limits the effective distance. Move fully left for **Vanilla**, which lets Minecraft choose the distance and disables the start slider.
2. Choose where the fade starts as a percentage of the effective distance. At 160 blocks, 25% starts the fade at 40 blocks and 75% starts it at 120 blocks.
3. Select **Done** on both screens. **Defaults** on the fog screen resets both regions to Vanilla.

With both distances customized, the fade changes gradually over the last 64 blocks above the integrated Nether. Each region keeps its own color. Dry enclosed caves use black and the integrated Nether uses Nether Wastes red (`#330808`). The separate Nether, water and lava retain their own fog behavior.

## Building from source

Start with the 7.4.2 source archive or Git tag `v7.4.2`. You’ll need Python 3 and a JDK with `javac --release 21`. Run [build.py](build.py) from the extracted project root. Set these shell variables to local paths first.

| Variable | Path |
| --- | --- |
| `LIBS` | NeoForge 21.1.269 server `libraries` directory, including the server and universal JARs |
| `TERRA_CLIENT` | Mapped Minecraft 1.21.1 client JAR ending in `-srg.jar` |
| `NEOFORGE_CLIENT` | Matching `neoforge-21.1.269-client.jar` |
| `TERRA_DH` | Distant Horizons 3.5.0 NeoForge JAR for Minecraft 1.21.1 |

```bash
python3 build.py "$LIBS" --client "$TERRA_CLIENT" \
  --patched-client "$NEOFORGE_CLIENT" --dh "$TERRA_DH"
```

The output is `build/terra-profunda-1.21.1-7.4.2.jar`. The build needs Distant Horizons to compile the integration. Players can run the mod without it.

[Verify the JAR and run the checks](VERIFICATION.md) · [Project overview](README.md)
