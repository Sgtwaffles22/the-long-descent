![Terra Profunda](docs/banner.png)

# <img src="docs/mod-icon.png" alt="" width="36" height="36"> Terra Profunda 7.4.2

*From the highest peaks to the darkest depths.*

Climb from a river valley to a snowy summit at **Y 500**. Dive to a sandy trench floor at **Y −1728**, then follow the caves into the Nether without a portal. Terra Profunda brings all three journeys into one Overworld.

**[Download 7.4.2 (JAR)](https://github.com/Sgtwaffles22/terra-profunda/releases/download/v7.4.2/terra-profunda-1.21.1-7.4.2.jar)** · [Release notes](https://github.com/Sgtwaffles22/terra-profunda/releases/tag/v7.4.2) · [Source ZIP](https://github.com/Sgtwaffles22/terra-profunda/releases/download/v7.4.2/terra-profunda-7.4.2-source.zip) · [SHA-256 checksums](https://github.com/Sgtwaffles22/terra-profunda/releases/download/v7.4.2/SHA256SUMS.txt)

**Minecraft Java Edition 1.21.1** · **Java 21** · **NeoForge 21.1.x** (tested with 21.1.269)

> [!IMPORTANT]
> **Coming from 4.1.16 or another pre-7.x version?** Start a new world in a separate instance. The 7.x series uses the `terra` mod and registry IDs. Keep older saves on the version that created them. Existing 7.x worlds keep their saved terrain settings.

## Start a world

1. Close Minecraft and put the 7.4.2 JAR in your instance’s `mods` folder. For multiplayer, use the same version on the server and clients.
2. Open **Create New World → World → World Type** and choose a terrain style.
3. Pick **Large Oceans** for wider seas or keep standard oceans. Turn **Integrated Nether** on to reach it through the caves, or off to keep it in a separate dimension.

| World type | Surface | Build limit | World floor |
| --- | --- | ---: | ---: |
| Ascension | Five mountain styles, with Classic Peaks selected by default | Y 767 | Y −2032 |
| Terra Profunda | Standard peaks | Y 319 | Y −2032 |

For **Ascension with Large Oceans and the integrated Nether** on a new server, set `level-type=terra:ascension_large` in `server.properties`. [All eight server presets](GUIDE.md#server-presets)

## Explore

- **High Peaks.** Open **Advanced Terrain Settings → Mountain settings** to choose Classic Peaks, Grand, Rolling, Balanced or Alpine. Use the **Living Atlas** to preview your seed. [Try a summit and a river tunnel](GUIDE.md#high-peaks)
- **Oceans.** Choose Vanilla, Deep or Hadal depth independently of ocean size. Deep water darkens as you descend. Light sources, Night Vision and Conduit Power help. [Ocean depths and trenches](GUIDE.md#oceans-and-trenches)
- **Caves.** Explore nine cave biomes, from Moss Hollows to Magma Fissures. Look for underground rivers, stone bridges and crystal chambers. [Landmarks on seed 0](GUIDE.md#a-seed-to-explore)
- **Integrated Nether.** With the default 256 layers, the Nether starts at Y −1777. Follow lava channels under arches and across natural bridges. [Nether settings](GUIDE.md#integrated-nether)

Open **Esc → Terra Profunda** for fog, wind, ocean visibility and distant terrain controls. Cave fog and integrated Nether fog have independent distance settings. [Client settings](GUIDE.md#in-game)

## Ocean shelves in 7.4.2

New **Deep** and **Hadal** worlds remove small islands that rise on steep underwater pillars. The generator follows each island across chunk boundaries, keeping shallow banks and land connected to the coast. Distant Horizons uses the same shoreline check for its previews. Existing worlds keep their original terrain rules.

[How islands are selected](GUIDE.md#ocean-islands) · [Island checks](VERIFICATION.md#ocean-shelves-in-742)

## Server performance

With cheats or permission level 2, try `/terra locate biome terra:high_peaks` in a new Ascension world. You can keep moving while the server searches. The result includes clickable coordinates and the distance from your starting point.

Direct player searches through `/locate biome` and `/terra locate biome` use a background worker for High Peaks and a shared tick budget for other biomes. Console and scripted searches remain synchronous. Dedicated servers can temporarily slow distant generation after a teleport or a slow tick.

[Commands](GUIDE.md#commands) · [Server tuning](PERFORMANCE.md#dedicated-servers-in-741) · [Test results and limitations](VERIFICATION.md#server-checks-in-741)

## Optional integrations

**Distant Horizons 3.5.0** adds distant previews. Terra Profunda preserves your chosen render distance and restores underwater detail when you dive. **Sodium 0.8.15** enables the **Extra shaft depth** control.

Terra Profunda includes its Terra Core utilities and provides the `terra.api.v1` world API. Bellwake, Abandoned Mines and Create are optional. No separate Terra Core JAR is required.

[Player guide](GUIDE.md) · [Build from source](GUIDE.md#building-from-source) · [Developer API](docs/Terra-Core-v1.md) · [Performance](PERFORMANCE.md) · [Run the checks](VERIFICATION.md#automated-checks) · [Report an issue](https://github.com/Sgtwaffles22/terra-profunda/issues)
