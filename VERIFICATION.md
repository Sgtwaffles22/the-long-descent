# Terra Profunda 7.4.2 · Local verification

[Build instructions](GUIDE.md#building-from-source) · [Performance guide](PERFORMANCE.md)

Download the JAR, the named source ZIP and `SHA256SUMS.txt` from the [7.4.2 release](https://github.com/Sgtwaffles22/terra-profunda/releases/tag/v7.4.2). Run `sha256sum -c SHA256SUMS.txt` in that directory before extracting the source. The checksums cover the two named assets. GitHub generates its own source archives separately.

## Ocean shelves in 7.4.2

Create a fresh Ascension world with Classic Peaks, standard ocean size, Hadal depth, Integrated Nether and numeric seed `0`. Run each Java fixture on the server thread in a disposable world. The test covers 25 finished chunks from X −464 to −385 and Z −1520 to −1441. Use a fresh world for each chunk order.

- [ShelfIsletProbe](tests/ShelfIsletProbe.java) checks 6,400 positions. Call `verify(level, true, false)` for forward order and `verify(level, true, true)` for reverse order. The sample includes 234 native land columns. In 7.4.1, 205 positions were dry at Y 62. In new 7.4.2 worlds, all 234 candidates gave way to water. No solid pillars remained above the predicted floor, no gaps interrupted the water and no blocks protruded from Y 63 to 79.
- For a compatibility check, load the 7.4.1 Ascension preset with no `shelf_islets` field and call `verify(level, false, false)`. The original 205 dry positions should remain.
- [ShelfBoundaryProbe](tests/ShelfBoundaryProbe.java) controls seabed depth around a 202-column island. Call `verify(level)`. It checks 23 versus 24 blocks of uniform depth, 37 versus 40 steep neighbours out of 80, and a single island column with 15 versus 16 blocks of predicted depth. It checks both search directions, repeat lookups and preview decisions.
- [ShelfPreviewProbe](tests/ShelfPreviewProbe.java) runs with Distant Horizons 3.5.0 on a dedicated server. Call `verify(level)`. Its rough height finder reported no dry positions in the 80 × 80 area and no differences on a reverse pass. This checks height queries before rendering. It does not measure frame rate or inspect an existing LOD cache.

### Additional regression checks

A separate 80 × 80 test area covered two islands with 1,096 and 123 native land columns over predicted depths of 20–40 blocks. Of those, 1,063 positions were dry at Y 62 in 7.4.1. No dry positions remained in new Hadal worlds with either Ascension or standard Terra Profunda. Ascension with Deep depth also had open water. With Vanilla depth, the 7.4.1 and 7.4.2 runs matched at all 6,400 positions and retained the original 1,063 dry positions.

The saved 7.4.1 terrain rules preserved the waterline and ocean floor at all 6,400 positions. A mainland control kept all 5,120 original floor heights and land or water classifications. The older generation 14 check preserved its 61,440-sample fingerprint. The 27-chunk worker test matched 7.4.1 across blocks, biome cells and profile samples.

The separate Large Oceans coast test matched 8,961 preview samples at three detail levels. The [deep island](tests/DeepIsletProbe.java) and [iceberg](tests/FrozenIslandTest.java) controls retained their expected 2,339 submerged columns and 4,742 ice blocks respectively.

## Server checks in 7.4.1

Tests used separate Minecraft 1.21.1 worlds on NeoForge 21.1.269. The route uses seed `-5502766999847365717` and `terra:ascension_large`. All measurements were made in isolated test worlds.

### High Peaks command

From X −652.5, Y 104, Z −2135.5, the reference result was X 595, Y 360, Z 488 at 2,916 blocks. The 7.4.0 console search on this route took **4408.66 ms** in the first isolated run. It invoked the same synchronous Minecraft locator used by players. 7.4.1 completed the synchronous console search in **825.33 ms** on the final test route. The player tests checked both command names, a biome tag, permissions, command callbacks, duplicate requests and disconnect cancellation. Lookups ran on a fresh server with a simulated player. The dedicated run also loaded DH 3.5.0.

- locate biome terra:high_peaks submitMs=7.358 pollMaxMs=4.980 totalMs=944.095 polls=174 The nearest terra:high_peaks is at [595, 360, 488] (2916 blocks away)
- terra locate biome terra:high_peaks submitMs=0.907 pollMaxMs=0.500 totalMs=474.124 polls=93 The nearest terra:high_peaks is at [595, 360, 488] (2916 blocks away)

In the command harness, pollMaxMs is the longest call to the result handler while polling at five-millisecond intervals. It does not measure a full game tick. The separate dedicated server ran the full command dispatcher and normal server ticks.

- command returned in 11.096 ms [Searching for terra:high_peaks…]
- response after 10 ticks, 499.07 ms elapsed, longest tick interval 51.32 ms, [Searching for terra:high_peaks…, The nearest terra:high_peaks is at [595, 360, 488] (2916 blocks away)]

The tests measure elapsed time on this machine. They do not predict AMP CPU utilization or multiplayer latency. Minecraft's locator log can include time spent waiting for a background result. Only the time on the main thread blocks simulation.

### Terrain and threading

[WorkerParity](tests/WorkerParity.java) hashed every block and sampled every biome cell through carving in 27 chunks total, in three 3×3 squares. The results matched across 7.4.0 and 7.4.1. This covered **19,353,600 blocks and 302,400 biome cells**. Four workers also revisited 49,152 mountain profiles in different orders and matched the sequential reference. The block SHA-256 was `7b0cf8b05902d7d23116a3eae51849a122ad181fb437a7b70ee0fb26440afcce`.

The generation 14 saved preset also retained its fingerprint across 12,288 profiles and 61,440 biome samples. Four further chunk-boundary checks on coast, river and summit seeds matched the 7.4.0 fingerprints. The three preview detail levels matched their reference queries. The world data, assets, Terra API and embedded Terra Core entries were identical in the two JARs.

[ServerRoute](tests/ServerRoute.java) requests full chunks at three destinations. First loads took seconds, while immediately repeating a loaded request took less than a millisecond. In the final run the first requests took 3.39, 2.82 and 6.60 seconds, respectively, at X/Z pairs (−653, −2136), (−3056, −1120) and (5616, 6496). A chunk request does not reproduce a player teleport with network and simulation work. No consistent reduction in first-load latency was established. Do not infer a speedup from individual timings.

Full chunks include feature placement. The final build matched the 7.4.0 run labeled 740c across all three decorated chunks (2,150,400 block states), including the integrated Nether. Some final decorations varied between trials, including a clay and moss patch that also varied between repeated 7.4.0 runs. A basalt and magma patch differed in the integrated Nether in some comparisons. The more extensive 27-chunk comparison stops at carving to separate terrain from variable decoration order.

### Dedicated server

[BudgetCheck](tests/BudgetCheck.java) tests sustained pressure, a single stall, interrupted recovery, gradual recovery and reset. [DhServerProbe](tests/DhServerProbe.java) checks that DH 3.5.0 loaded the queue hook, the server selected the right level and a simulated long teleport lowered the task limit, then exercises both recovery steps. [Real](tests/Real.java) dispatches the search during server ticks. The dedicated run used four DH workers, a 50% runtime setting, surface-only mode and a 128-chunk request cap. The client LOD radius remains 256. No connected clients were streaming distant terrain, so this does not establish live DH throughput.

## High Peaks in 7.4.0

[InlandProbe](tests/InlandProbe.java) compared generation 14 and 15 using Classic Peaks and seed `-5502766999847365717`. It sampled five areas on a 16-block grid. The near-water count includes columns where either mountain profile rose above Y 63 and a river or ocean biome occurred 48 blocks away in at least one cardinal direction. These are mountain predictions. Native Minecraft terrain and structures can be taller.

| Check | Standard oceans | Large Oceans |
| --- | ---: | ---: |
| Samples | 32,805 | 32,805 |
| Near-water samples | 1,116 | 1,909 |
| Near-water samples above Y 90, old → new | 204 → 0 | 286 → 0 |
| Highest near-water profile, old → new | Y 129 → 79 | Y 119 → 79 |
| All samples at or above Y 256, old → new | 2,112 → 1,660 | 597 → 297 |
| New summit biome samples | 522 | 64 |
| Highest loaded test point | 5600, 424, 6480 | 5616, 391, 6496 |

The two loaded summits matched the altitude predictions and reported `terra:high_peaks`. The locate command found the biome from a starting point 384 blocks east of each summit. These targeted tests do not predict the frequency of peaks across all seeds. The gentler approaches reduce the area of high terrain, especially on narrow land between waterways.

The [saved preset check](tests/SavedPeaks.java) compared 12,288 mountain profiles and 61,440 biome samples using the same generation 14 preset on 7.3.2 and 7.4.0. The fingerprints matched. The older preset excluded High Peaks from its possible biomes.

Both river tunnels retained daylight at both ends. All 49 open-channel checks passed. The coastal survey of 2,304 columns reached Y 76 with a largest adjacent step of nine blocks. The deep-ocean island test below also passed on generation 15 with no dry columns left at the reported site.

## Deep ocean islands in 7.3.2

[DeepIsletProbe](tests/DeepIsletProbe.java) uses Ascension with Large Oceans, Classic Peaks and the integrated Nether on seed `6901414750796505798`. The 30 full chunks span X −512 through −417 and Z 272 through 351. The survey finds 2,339 native land columns before the ocean pass, including overhangs and separate tiny patches. The shallowest predicted floor beneath them is Y −1028.

| Build | Terrain generation | Dry blocks at Y 62 | Native columns selected for removal |
| --- | ---: | ---: | ---: |
| 7.3.1 | 13 | 2,280 | 7 |
| 7.3.2 with the saved 7.3.1 preset | 13 | 2,280 | 7 |
| 7.3.2, forward chunk order | 14 | 0 | 2,339 |
| 7.3.2, reverse chunk order | 14 | 0 | 2,339 |

Both generation 14 runs found air from Y 63 through 79 across the test area. For the former land columns, each predicted floor was solid and no motion-blocking material remained between the floor and Y 62. These were local NeoForge runs in fresh worlds. The saved preset check loads the earlier preset data into a temporary world.

### Frozen ocean control in 7.3.2

On seed `8327111898828278124`, the [frozen island check](tests/FrozenIslandTest.java) produced identical results on Ascension Large Oceans with 7.3.1 and 7.3.2. Both builds had 41 locations with predicted floor at Y 0 or higher, compared with 58 in the historical test. All 690 native land locations were submerged or covered by ice. The finished area had 4,742 packed and blue ice blocks with matching positions and materials (fingerprint `5753253530299444113`). A separate coast check found zero mismatches in 8,450 preview samples across three levels of detail.

## River tunnels in 7.3.1

The four Ascension presets used generation 13 in 7.3.1. Standard Terra Profunda keeps generation 11. [RiverTunnelProbe](tests/RiverTunnelProbe.java) checks the connected roof and the river beneath it in two isolated NeoForge worlds. After decoration, it searches for a continuous three-block-wide route through the tunnel with at least three air blocks above the water and access to daylight. See the [test locations](GUIDE.md#river-tunnels).

| Ocean setting | Roof columns | Chunks | Clearance above water | Height and preview samples | Longest axis between daylight points |
| --- | ---: | ---: | --- | ---: | ---: |
| Standard | 900 | 9 | 5–10 blocks | 53 | 48 blocks |
| Large | 1,204 | 10 | 5–10 blocks | 77 | 68 blocks |

On a 32-block grid, both ocean settings passed the 263,169-point scan and the return trip to the original crossing. All 17 saved terrain fingerprints matched 7.3.0 across generations 9–12. The ordinary river control retained its 49 open samples.

These are checks of the generated blocks. Player-built obstructions, later freezing and other mods can change a route.

## Classic Peaks tests in 7.3.0

The 7.3.0 Ascension presets opted into generation 12. [HighlandsProbe](tests/HighlandsProbe.java) exercises every style and checks that the later landform and habitat overlays are absent. [StoredRanges](tests/StoredRanges.java) fingerprints prior styles using the previous feature settings. [GrandProbe](tests/GrandProbe.java) samples standard and Large Oceans in independent server runs.

The local 7.3.0 run sampled 263,169 mountain profiles per ocean mode, on a 32-block grid from −8192 to +8192 on both axes. The following counts compare adjacent pairs differing by more than 80 blocks, with heights below sea level clamped to 63. These profiles exclude native terrain and decorations.

| Ocean size | 7.2.0 Grand | 7.3.0 Classic Peaks | Pairs tested |
| --- | ---: | ---: | ---: |
| Standard | 2,995 | 106 | 525,312 |
| Large | 2,709 | 2 | 525,312 |

The highest sampled profiles in Classic Peaks reached Y 422 and Y 393 respectively. The available peak limit remains Y 500. Different seeds can produce different results.

Across separate river, summit and coast tests, the terrain checks found 49 open channel samples, no isolated blocks in the sampled summit and no mismatches in 9,216 summit and 8,450 bank preview comparisons. All 12 saved profile fingerprints matched the 7.2.0 baseline across generations 9 through 11.

For the visual comparison, use seed `0` and normal oceans. In spectator mode, run `/tp @s 5190 427 11404 -103 4`. The historical images come from separate worlds created with their original JARs.

## Automated checks

Run `python3 tests/ascension.py` after building to check the eight selectable combinations and their dimension types, including the available height profiles, all 13 biome translation keys, sound files and subtitles.

Run these Bash commands on Linux from the root of the extracted source ZIP. Use Java 21 and a compiler that supports `--release 21`. Set `JAR` to the absolute path of the downloaded mod or use the build output shown here.

### Terrain and scheduling

```bash
JAR=build/terra-profunda-1.21.1-7.4.2.jar
set -e
mkdir -p build/checks
javac --release 21 -proc:none -cp "$JAR" -d build/checks \
  tests/{BudgetCheck,SculptedFields,RiverCourseTest,ShelfTest,PreviewEdgesTest,GapTest,IdlePreviewTest,RecoveryTest,TravelTest,LocalLoadTest}.java
for check in terra.BudgetCheck terra.SculptedFields terra.RiverCourseTest terra.ShelfTest PreviewEdgesTest GapTest IdlePreviewTest RecoveryTest TravelTest LocalLoadTest; do
  java -cp "build/checks:$JAR" "$check"
done
```

**ShelfTest** checks that smoothing lowers isolated peaks while preserving coasts, slopes and flat floors. **LocalLoadTest** checks heap limits, missing chunks and recovery. **PreviewEdgesTest** checks isolated, connected, diagonal and mixed-size previews at positive and negative coordinates. The remaining checks exercise nearby gaps, idle previews, queue pressure, travel, long ticks and recovery.

### Distant Horizons integration

Keep `JAR` set. Set `TERRA_DH` and `LIBS` as described in the [build instructions](GUIDE.md#building-from-source). Use the libraries from a NeoForge 21.1.269 server and the DH 3.5.0 JAR.

```bash
set -e
CP="$JAR:$TERRA_DH:$(find "$LIBS" -name '*.jar' -print | paste -sd: -)"
mkdir -p build/checks
javac --release 21 -proc:none -cp "$CP" -d build/checks \
  tests/{ErosionTest,PreviewNeighborsTest,OrderProbe,EdgeProbe,VerticalMergeProbe}.java
for check in terra.ErosionTest PreviewNeighborsTest OrderProbe EdgeProbe VerticalMergeProbe; do
  java -cp "build/checks:$CP" "$check"
done
```

A successful run exits with status zero. **PreviewNeighborsTest** is silent on success. The other probes print summaries. These fifteen programs run without a Minecraft client. Other files under [tests](tests/) require a game or a separate test harness.

### Local results

The local checks use the 7.1.4 JAR and NeoForge 21.1.269.

| Probe | Result |
| --- | --- |
| **OrderProbe** | All 2,000 mixed queues matched the reference request order. |
| **EdgeProbe** | Passed 8,192 tile-bound checks. The spawn replay retained 64 of 81 tiles and covered all 205,861 requested positions. |
| **VerticalMergeProbe** | Matched DH output for 8,192 mixed columns and 8,192 tall columns. Also passed 2,048 layout checks involving ties, span changes, light, color and material. |

The spawn replay measures which tiles qualify for a request. A live world can fill at a different rate depending on server load, movement and existing data.

The [client checks](tests/client/) also cover fog defaults, independent distances, fade limits, Nether color, saved preferences and pause-menu layout. They require the mapped Minecraft client and its libraries.

## In-game checklist

Use a disposable **Ascension** world. These checks cover behavior that the standalone programs cannot show.

- **Ascension** — Use seed `0` with standard oceans and the integrated Nether. Check the summit at X −2937, Y 500, Z −11742, the highland forest at X 5728, Z 12000, the lake at X −4128, Z 10128 and the waterfall at X −4144, Y 208, Z 9740. Verify block placement at Y 767 after reopening the world. Y 768 should reject placement.
- **Wind** — Compare the open air at Y 180, Y 225 and Y 500. Step under a solid roof, then return to open sky. Mute wind, press **Done**, reopen the settings and check the saved value.
- **Weather** — In a disposable creative world, use `/weather thunder` on the summit. Check for blowing snow, move under a roof, then return outside. Use `/weather clear` to check clearer air. Compare clouds on and off at Y 192, Y 328 and Y 464.
- **World Type** — Select **Terra Profunda**, enable Large Oceans, disable Integrated Nether and open Advanced Terrain Settings. Return with Done and switch to Ascension. Its own controls should still show standard oceans with the integrated Nether. Switch back to confirm the first draft remains intact. Verify that Terra Profunda accepts blocks through Y 319.
- **Terrain** — Compare the basin and trench heights with the [depth table](GUIDE.md#oceans-and-trenches). Sample away from slopes, structures and vents.
- **Diving** — View a deep ocean from above, then dive. Check that the distant depth limit lifts underwater. Test **Dive fade** separately with and without Night Vision.
- **Caves** — Look up from an enclosed dry cave with DH enabled. Check for surface colors showing through the dark fade, then return to open air.
- **Fog controls** — Open **Esc → Terra Profunda → Fog distance**. Change one region and check that the other setting stays unchanged. Confirm black fog in a dry enclosed cave and dark red fog in the integrated Nether.
- **Distant terrain** — Follow the [five-minute comparison](PERFORMANCE.md#compare-two-runs). Record what is visible beyond Minecraft’s view distance as well as the overlay readings.

When [reporting an issue](https://github.com/Sgtwaffles22/terra-profunda/issues), include the seed, coordinates, terrain settings, installed versions and steps to reproduce. For visual issues, include a screenshot and say whether disabling DH rendering changes the result.

## 7.1.4 Preview checks

The preview worker keeps Minecraft’s aquifer calculation within one chunk. Fine samples track four independent points per interpolation cell. Coarse samples reuse complete solid intervals when checking whether rock is supported. The client uses the same terrain, DH settings and world presets. The only functional changes outside preview work are in the local heap recovery logic.

### Allocation and height parity

All three NeoForge 21.1.269 runs produced the same 24,576 results on seed `8701097335672406833` with Ascension, Rolling and Large Oceans. The SHA-256 of each 98,304-byte height file was `096f9879add34740586e0353d322193cf564563f5b9b4357e31a056b4ac2e4d4`. See [ColdGrid](tests/ColdGrid.java) and the 7.1.3 instructions below to run the same fixed grids and 64 travel strips.

| Cumulative server-thread allocations | 7.1.2 | 7.1.3 | 7.1.4 |
| --- | ---: | ---: | ---: |
| Fixed grids | 6,745.17 MiB | 5,648.12 MiB | 5,183.87 MiB |
| Travel strips | 8,321.26 MiB | 6,668.08 MiB | 6,238.98 MiB |
| Both | 15,066.44 MiB | 12,316.19 MiB | 11,422.85 MiB |

The new code allocated 7.3% less in total than 7.1.3. On the finest grid alone, allocation was nearly unchanged. These counters include temporary objects. They cannot establish peak memory use or in-game speed. Machine load varied during the comparison, so elapsed times from these three sessions are unsuitable for estimating speedup. The preview classes in the measured and packaged 7.1.4 builds are byte-identical. The packaged build keeps the earlier client sampling schedule, including checks immediately after a teleport.

### Fine-grid repeat test

[FineRepeat](tests/FineRepeat.java) samples the same 4,096 fine-grid positions per pass. Each server performs two warmups and five measured repetitions, creating a new grid each time. The median thread CPU time was 747.8 ms with 7.1.3 and 956.8 ms with 7.1.4. Median thread allocation was 154.14 and 152.45 MiB respectively. All passes agreed on fingerprint `9ce6be36c93fcb68`. Separate server runs remain sensitive to host load.

For a second comparison, two fresh servers ran the same test concurrently, one per build. Each completed three batches with the same height fingerprint. The batch medians for 7.1.3 were 1324.5, 1243.7, 1245.8 ms of thread CPU time. For 7.1.4 they were 1088.6, 1027.8, 1012.5 ms. The two test setups disagree on which build was faster, so fine-grid speed is inconclusive.

### Flight test

The isolated Minecraft clients used a virtual software renderer, a 30 FPS cap, 854 × 480 window, 12-chunk Minecraft distance and 256-chunk DH distance. Each used a new Large Oceans world on seed `-5760616096343410048` with Create, Sodium, Bellwake and Abandoned Mines. A test-only spectator moved east from X −694 to −294 at Y 185, Z −777, one block per server tick after 400 warmup ticks. Timings below are in milliseconds.

| Version | Sample | Count | Median | 95th | 99th | Maximum | Over 50 ms |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 7.1.3 | server | 400 | 3.98 | 18.78 | 36.49 | 60.95 | 1 |
| 7.1.3 | frame | 455 | 38.94 | 77.35 | 109.50 | 163.97 | 107 |
| 7.1.4 | server | 400 | 2.68 | 15.96 | 35.26 | 46.92 | 0 |
| 7.1.4 | frame | 566 | 33.77 | 55.66 | 67.39 | 82.13 | 38 |

DH reported 0% horizon coverage with work in the render or file queue at the end of both short flights. Neither run measured time to fill the horizon. The two flights ran under different background load. Use these numbers to inspect spikes only. They do not predict GPU performance or DH completion time.

### Regression checks

- [SeamProbe](tests/SeamProbe.java) compares four chunks around each of four corners after preview queries. The sites cover the highlands, shallow shelf, narrow desert coast and riverbank. The 7.1.3 and 7.1.4 block fingerprints matched across 11,468,800 positions from Y −2032 through 767 at the carving stage. The unraised desert coast had no overlapping mountain queries, so its check used generated blocks. The other sites had 1,990 overlapping height checks.
- The 2,304-column coast sample peaked at Y 76. The prior river problem area passed 49 open-channel checks. All three mountain styles had zero isolated pillars. The sampled summit had 50,090 solid blocks and no isolated rock. Cross-chunk support and ungrounded water tests passed.
- [PreviewGridProbe](tests/PreviewGridProbe.java) matched 9,216 heights in reverse traversal and 384 nested, off-grid and clipped calls. [PreviewBankProbe](tests/PreviewBankProbe.java) matched 16,627 heights on two Large Oceans seeds and 10,724 in standard Ascension with the installed companion versions.
- [LocalLoadTest](tests/LocalLoadTest.java) checks 100 recovery cycles, interruptions, invalid readings and independent chunk pressure. The client tests include queue recovery, render output, travel and delayed requests.
- With Create 6.0.10, Bellwake 1.7.1-beta.13 and Abandoned Mines 1.4.0-beta.23.3, the API tests matched 10,000 hashes, 128 ocean-floor predictions and 49 mine surveys between versions.
- All 405 JAR entries outside the four changed classes and version metadata matched 7.1.3 exactly. These include presets, height limits, client rendering, public API, embedded Terra Core and DH mixins.

## 7.1.3 Preview checks

### Results from two fresh worlds

The two servers ran sequentially, 7.1.3 first, on Java 21 and NeoForge 21.1.269. Both used three active processors, a 4 GiB heap, seed `8701097335672406833`, Rolling and Large Oceans. Each performed the same three fixed grids followed by a simulated travel route. The test called the preview code on the server thread without a live DH renderer. All 24,576 heights matched byte for byte.

| Workload | 7.1.2 elapsed | 7.1.3 elapsed | 7.1.2 thread CPU | 7.1.3 thread CPU | 7.1.2 allocated | 7.1.3 allocated |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 2-block spacing | 1.40 s | 1.54 s | 1.22 s | 1.40 s | 227.02 MiB | 228.20 MiB |
| 4-block spacing | 14.05 s | 6.96 s | 12.19 s | 6.82 s | 3,124.77 MiB | 2,528.64 MiB |
| 8-block spacing | 12.50 s | 7.59 s | 11.85 s | 7.48 s | 3,518.91 MiB | 2,890.96 MiB |
| All fixed grids | 27.95 s | 16.10 s | 25.26 s | 15.70 s | 6,870.70 MiB | 5,647.80 MiB |
| Simulated travel | 23.12 s | 17.50 s | 22.74 s | 17.25 s | 8,477.05 MiB | 6,669.44 MiB |

The 2-block grid took 0.15 s longer and allocated about 1 MiB more. The three grids cover different terrain, so these figures cannot isolate the effect of spacing. System load varied across runs. In an earlier test, the same 7.1.2 fixed grids took 17.91 s. Treat elapsed times as observations from this pair. Allocations include temporary objects and do not measure the peak heap. Combined allocation fell by 19.7%.

The travel test advances one chunk per batch for 64 batches. It covers 12,288 positions, with a new preview grid for every strip. Median batch time went from 287 to 231 ms, the 95th percentile from 695 to 510 ms and the maximum from 776 to 639 ms. These are whole batches of synchronous queries. A live client would need a separate test for frame times, tick latency and time to fill the horizon at 256 chunks.

To repeat with a NeoForge test harness, invoke [ColdGrid.run(level)](tests/ColdGrid.java) on the server thread. Use a fresh world for each build. Set `RES` to an absolute output directory, `ROUTE=1` and `COLD` to a different output name on each run. Compare the two binary files using `cmp`. Each is 98,304 bytes with SHA-256 `096f9879add34740586e0353d322193cf564563f5b9b4357e31a056b4ac2e4d4`.

### Regression checks

- [PreviewGridProbe](tests/PreviewGridProbe.java) matched 9,216 regular queries in reverse order. The shelf at X 328, Z 1400 still returned Y 63. Cache collisions 512 blocks apart and 384 nested, off-grid and clipped checks passed.
- [PreviewBankProbe](tests/PreviewBankProbe.java) compared 7,177 samples on seed `0` and 9,450 on seed `-5760616096343410048` in Large Oceans. All agreed with the normal generator.
- A separate standard-ocean Ascension world on seed `0` matched all 10,724 bank samples with Create 6.0.10, Bellwake 1.7.1-beta.11.9 and Abandoned Mines 1.4.0-beta.23.1 loaded. This test used copies of those three installed mods in an isolated server.
- The API comparison used Create 6.0.10, Bellwake 1.7.1-beta.13 and Abandoned Mines 1.4.0-beta.23.3. The 7.1.2 and 7.1.3 servers agreed on 10,000 hashes, 128 ocean floor predictions and 49 mine surveys.
- All 406 JAR entries outside the three edited classes and version metadata matched 7.1.2 byte for byte, including public API classes, client code, embedded utilities, presets and DH scheduling. The embedded source check passed.

## 7.1.2 Preview checks

The measured JAR differed from 7.1.1 only in the preview grid class and version metadata. The packaged JAR also includes the Terra Core MIT notice as a resource and in the five embedded source files. The added comments shifted line numbers. A comparison with `javap` confirmed identical helper instructions, constants and signatures. Every other measured entry matched the packaged build byte for byte. The public API, ocean dive events, world generation and DH scheduling are unchanged.

### Cold height queries

Two fresh NeoForge 21.1.269 servers ran sequentially on Java 21, with a 4 GiB heap and three active processors. The 7.1.2 run went first. Each sampled 4,096 positions per spacing in Ascension with Large Oceans, Rolling and seed `8701097335672406833`. Both used grouped queries. No profiling recorder was active for these two runs.

| Spacing | 7.1.1 elapsed | 7.1.2 elapsed | 7.1.1 thread CPU | 7.1.2 thread CPU | 7.1.1 allocated | 7.1.2 allocated |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 2 blocks | 1.26 s | 1.01 s | 1.23 s | 0.99 s | 335.87 MiB | 228.95 MiB |
| 4 blocks | 14.55 s | 7.98 s | 14.21 s | 7.87 s | 6,342.82 MiB | 3,124.78 MiB |
| 8 blocks | 14.47 s | 8.92 s | 13.73 s | 8.81 s | 5,629.60 MiB | 3,518.63 MiB |
| Total | 30.28 s | 17.91 s | 29.17 s | 17.66 s | 12,308.28 MiB | 6,872.36 MiB |

All 12,288 results matched byte for byte. Allocation counts include short-lived objects on the server thread. They do not measure peak heap use. This is one paired run on a specific workload. It does not establish a change in FPS, TPS or the time to fill a 256-chunk horizon.

Run `testmod.ColdGrid.run(level)` with the supplied test source on the server thread in a separate fresh world per build. Set `RES` to an absolute output folder and `COLD` to `base711` or `final712`. Compare the two binary files using `cmp`. Both SHA-256 values were `85b6730342820e275a9cd09882f8a00390b5585c101238e16c0838abf7e31f20`.

### Terrain parity and integration

- `testmod.PreviewGridProbe.verify(level)` on the same seed matched 9,216 full queries in reverse order. It also checked the shallow shelf at X 328, Z 1400 and forced collisions between tiles 512 blocks apart.
- `testmod.PreviewBankProbe.verify(level)` searched each quadrant for low ridges and compared the preview with the regular surface query. Seed `-5760616096343410048` matched all 9,450 sampled heights. Seed `0` matched all 7,177. These samples included 7,069 results from Y 66 through 72.
- The Terra Core comparison used Create 6.0.10, Bellwake 1.7.1-beta.13 and Abandoned Mines 1.4.0-beta.23.3. Both runs agreed on 10,000 hashes, 128 ocean-floor predictions and 49 mine surveys. The embedded library synchronization check passed.

## 7.0.0 Namespace and command checks

Run `testmod.TerraCommandProbe.verify(level)` on the server thread in a fresh Ascension world. On seed `-5760616096343410048` with Large Oceans enabled, both `/terra locate biome terra:moss_hollows` and the vanilla search found the biome at X 0, Y −256, Z 0. The probe checked permissions, the bare command, the three structure branches, 12 biome suggestions and an invalid biome. The coastal check passed for 2,304 columns with a maximum height of Y 76.

The isolated client loaded a new world with DH 3.5.0 set to 256, Sodium, Create, Bellwake 1.7.1-beta.11.8 and Create Abandoned Mines 1.4.0-beta.23. Bellwake still looks for the previous mod ID and class names. Its optional integration needs a separate update.

The following results describe earlier builds. Use separate worlds for those versions.

## 6.3.1 Coastal previews

In a fresh local Ascension world with Large Oceans, Rolling and seed `-5760616096343410048`, view the coast from X −664, Y 88, Z −746. Use DH 3.5.0 at 256 chunks and Minecraft at 12. In 6.3.0, a tan rectangle appeared beyond the beach with DH enabled, disappeared with rendering disabled and returned after restoring it. In 6.3.1 the wall was absent in both above-water views and remained absent after restoring DH. The 2,304-column block check reached Y 76 with a maximum step of nine. Both former pillar columns ended at Y 62.

During local startup above water, the new draw filter checks nearby uploads on a 17 × 17 grid of 64-block cells. Disconnected patches can show sky until neighboring previews arrive. The guard requires both the surface preview phase and the ocean floor limit. Diving bypasses it. No world data, generation queue or view distance is changed by the filter.

### Height sampling

Run `testmod.ColdGrid.run(level)` on the server thread in two fresh Ascension worlds with Large Oceans, Rolling and seed `8701097335672406833`. Set `RES` to the same writable output directory. Use `COLD=control` for normal surface queries and `COLD=candidate` for grouped queries. Compare the output files with `cmp control.bin candidate.bin`. Run `testmod.PreviewGridProbe.verify(level)` separately for reverse traversal across additional sites.

All 12,288 heights matched byte for byte. The reverse traversal also matched all 9,216 heights, including 2,769 samples at or below Y 64. The separate shallow shelf regression at X 328, Z 1400 returned Y 63 on both paths. The grid uses the regular lookup for water and the first eight-block band above it. Both paths used the same terrain model in separate server processes.

| Sample spacing | Regular lookup | Preview grid |
| --- | ---: | ---: |
| 2 blocks | 20.93 s | 1.07 s |
| 4 blocks | 18.66 s | 12.34 s |
| 8 blocks | 13.76 s | 11.82 s |
| Total | 53.35 s | 25.23 s |

Each row covers 4,096 queries. This is one cold run per path with different background loads. An isolated client was closing during the start of the control run. These timings only measure the query workload. The live preview counter stayed at zero during the first 20 seconds of the isolated client test. These results cannot establish a change in horizon completion time, frame rate or server tick rate.

## 6.3.0 The Erosion Update

Create a fresh Ascension world with Large Oceans, default Rolling and seed `-5760616096343410048`. Run `ShoreProbe.verify(level)` on the server thread. The generation 10 model predicted Y 286 at X −653, Z −733. A saved chunk had water at Y 62 one block west. The new model removed the false uplift across the 336 × 336 survey. The 48 × 48 check of generated blocks reached Y 76 with a maximum adjacent step of nine. Both columns at the reported boundary ended at Y 62. The original save was read only.

On seed zero, the 776,161-point terrain survey reached Y 500. The stream check covered 1,388 wet columns with waterfalls and 1,338 without them at both peak limits. All four combinations passed the bank checks. The default course also matched generated blocks, base columns and heights. The standalone erosion check traces 64 spring paths and checks the lower and upper height envelopes.

The 640 × 640 river valley on seed `8701097335672406833` had no steps above ten blocks in 101,761 Rolling comparisons. The number of positions with steps of at least five blocks fell from 1,128 in 6.2.0 to 943. The additional summit samples on seeds `1234` and `-3388` include glacier drops. No isolated spires were detected in any of the nine style and seed combinations. These tests sample specific regions.

The 6.3.0 underground test matched all five 6.2.0 batch hashes across 65,024,000 sampled blocks in 125 chunks. A separate run with the saved 6.1.0 presets matched both the 4,096-height sum and underground hashes.

In isolated NeoForge clients running DH at 256, both versions matched all 1,445 sampled surface heights. The first 6,400-query grid took 31.86 seconds in 6.2.0 and 40.30 seconds in 6.3.0. The median of the last five cached passes took 0.257 and 0.179 milliseconds respectively. These single trials used software rendering with different concurrent workloads. The progress counter registered zero distant positions in both 90-second stationary windows. The measurements do not establish a difference in live horizon fill rate.

## 6.2.0 The Rolling Highlands Update

The 6.2.0 presets used generation 10. Select Large Oceans and keep the default mountain settings. On the server thread, run `HighlandsProbe.verify(level, x, z)` at the centers below. The probe checks all three style codecs, repeats samples in reverse order, counts sharp steps and isolated high points, then checks connected rock in the summit chunk before decoration. It samples every two blocks and compares the east and south neighbors of each interior point. The table counts positions with a height difference greater than ten blocks among 36,100 comparisons per style. This includes intentional glacier and waterfall drops.

| Seed | Center X, Z | Rolling | Balanced | Alpine |
| --- | --- | ---: | ---: | ---: |
| 8701097335672406833 | 448, 992 | 0 | 0 | 0 |
| 1234 | −1696, 992 | 23 | 156 | 1,363 |
| −3388 | 3296, 3104 | 17 | 150 | 604 |

The survey found no isolated high points more than six blocks above all four neighbors. The three Rolling summit chunks contained no disconnected interior rock. This test treats contact with a chunk side or the base of the survey as potential support.

On the first seed, run `RollingProbe.verify(level, 448, 992)` for the wider 640 × 640 valley. Generation 9 reproduced the recorded 6.1.2 signature for surface heights and landforms. Rolling had zero steps greater than ten blocks across 101,761 comparisons, with a maximum step of seven. The first crossings of Y 80 and Y 250 at X 600 were 156 blocks apart, compared with 140 in 6.1.2 and 40 in 6.1.0. These measurements describe the mountain model before the native surface and decorations.

The seed-zero survey reached Y 500. The outlet checks passed at Y 256 and Y 500 with waterfalls both enabled and disabled. The isolated client used a 256-chunk DH distance. Its rough height finder matched all 1,445 sampled Minecraft surface heights. The tile reuse check covers nested passes, collisions and clearing between passes. These are accuracy checks. No live generation speed was measured.

## 6.1.2 Rolling mountains

The 6.1.2 presets selected generation 9. The Ascension survey uses the same climate sampler for the saved 6.1.0 model and the new mountain model. For a 640 × 640 valley, call `RollingProbe.verify(level, centerX, centerZ)` on the server thread with a known steep river fixture. It compares each sample with the samples two blocks east and south. Count a location once if either elevation difference exceeds ten blocks. The test also checks that the valley has both a low corridor and substantial mountain relief.

- In the Large Oceans regression valley the generation 7 mountain model had 9,501 steep steps out of 101,761 positions. Generation 9 had none. This count measures the mountain profile before Minecraft applies its own base terrain, open water and decoration.
- The highest point in the valley model fell from Y 363 to Y 285. Along one north–south section the first crossings of Y 80 and Y 250 were 40 blocks apart in 6.1.0 and 140 blocks apart in 6.1.2.
- The first rolling draft still left tall banks next to small native pools. The revised version checked the shallow lowlands independently. At the 14,568 water-level positions in the draft survey the maximum predicted mountain height fell from Y 182 to Y 74. A fresh Minecraft base height check of 3,860 columns included a 42 × 36 sample grid around the narrow channel. The maximum step there dropped from 122 to 6 blocks. Native terrain can still contain steep banks.
- A separate seed-zero Ascension survey of 776,161 columns reached Y 500. Reversing the sampling order over 65,536 columns reproduced the same profile checksum.
- The inlet test checked 1,308 wet columns with 11 falling columns and no leaks. Peak limits of Y 256 and Y 500 passed with waterfalls on and off.
- With Distant Horizons set to 256 chunks, all 1,445 sampled rough heights in the valley matched the Minecraft base height query.
- Reloading the 6.1.0 preset data with the 6.1.2 code preserved the aggregate over 4,096 height queries and the five cumulative checksums covering 65,024,000 underground blocks.

## 6.1.1 River refinements

The 6.1.1 presets selected generation 8. The standalone `RiverCourseTest` checks 1,296 combinations of slope, reach count and falls. It checks the two spillways and the endpoints of each course. For the in-game checks, run `testmod.RiverProbe.verify(level)` on the server thread of a fresh default Ascension world with numeric seed 0.

- The outlet near X −672, Z 912 had 1,308 wet columns and 11 falling columns. The test compared the playable block states at the carver stage with the base columns from the bed through the first air block. It checked the water level against the surface height and probed adjacent banks.
- The profile checks also cover Y 256 and Y 500 peak limits with waterfalls on and off. With falls off there were 1,258 wet columns and no falling columns. All four configurations passed the bank checks.
- The DH client at a 256-chunk radius matched all 1,308 stream levels. In a separate grid check the largest difference from the base surface was zero across 2,561 sampled positions. The grid and river overlap.
- The cave survey found a connected 89-block bridge span. The mountain survey found 46 dry bank recesses and matching profile checksums in forward and reverse order.
- The cross-sections run from X −762 to −592 at three-block intervals. At Z 910 the largest height change between samples dropped from 115 to 21 blocks after blending the banks into the coastline. Across seven transects the largest change was 30 blocks.
- With 6.1.0 preset data loaded into 6.1.1, the height sum across 4,096 columns and the five running checksums covering 65,024,000 underground blocks matched the 6.1.0 JAR.
- This regression follows one surveyed course. Other seeds can have different underlying terrain and water.

## 6.1.0 Sculpted Earth

Run `testmod.SculptedProbe.verify(level)` on the server thread of a disposable Ascension world with numeric seed 0 and default settings. The checks exercise generation 7.

- The forward and reverse surveys agreed over 65,536 mountain columns. The new bed height differed from generation 6 at 52,811 of them. The sample peak reached Y 486.
- The river survey found 83 dry recesses with intact roofs. The outlet test covered 1,758 wet columns and found no leaks.
- The chamber test found 458 bridge columns with air above and below the deck. The connected rock spanned 89 blocks.
- The shelf test checked 1,089 monotone ramps with fixed endpoints. In a separate frozen ocean sample, 65 of 810 ice columns grew deeper while all 810 tops stayed at their original heights.
- The NeoForge client rendered ten screens. DH’s surface lookup matched the generator’s base height across 2,272 samples at eight sites, including X −5063, Z 566. The check compares height lookups before decoration.
- With the 6.0.1 preset data and 6.1.0 code, the height sum for 4,096 columns and all five batch checksums for 65,024,000 blocks below Y 0 matched the original 6.0.1 run. This comparison used disposable worlds.

## 6.0.1 Menu redesign

A disposable NeoForge client opened the main settings screen, fog, wind, vertical distance, Distant Horizons, advanced terrain, mountain settings, terrain preview, Living Atlas and the world type selector. The visual checks used a 1280 × 720 window at GUI scales 2 and 3. The client loaded Sodium, Distant Horizons, Create, Bellwake and Abandoned Mines.

The widget checks cover the main settings, fog and weather screens at 320 pixels wide across eight heights from 180 to 360. The dropdown test checks the parent screen, depth clear and panel drawing order. The packaged terrain generator, world data resources and DH integration match the 6.0.0 JAR byte for byte.

## 6.0.0 A Living Planet

Run `testmod.PlanetProbe.verify(level)` and `testmod.UntamedProbe.verify(level)` inside a disposable NeoForge server with numeric seed 0, default Ascension settings, standard oceans and the integrated Nether. The probe classes under `tests/` are test sources only.

- The surface survey sampled 776,161 columns. The stream near X −672, Z 912 contained 1,752 wet columns, 11 steep drops and 15 inlet edges. No bordering dry column was lower than the tested margin.
- The deep sample found lake water, falling water, dark oak logs, amethyst, obsidian and falling lava. The mountain survey checked the Y 500 cap and the four independent landform groups.
- A 5.5.0 preset fixture reproduced the previous five cumulative hashes and final underground hash across 125 chunks and 65,024,000 blocks. This is a sampled regression check. No player save was used.
- The river regression checked 49 channel sites. The frozen coast comparison checked 810 columns, including 203 formerly obstructed positions. The other 607 columns matched the reference and the ice tops stayed at their original heights.
- The isolated NeoForge client compared DH and Minecraft surface heights at 1,471 feature positions. The maximum difference was zero. The UI tests checked atlas layouts at three screen heights, draft isolation and the settings codec.

## 5.5.0 The Infernal Frontier

Use a disposable Ascension world with seed 0, default mountains, standard oceans and Integrated Nether. The NeoForge test harness runs `testmod.UntamedProbe.verify(level)` and `testmod.FrontierProbe.verify(level)` on the server thread. Both probes are included under `tests/`. The second probe checks a gallery crossing, three seabed profiles, a lava channel in the integrated Nether and a shelf island.

- A scan of 564,001 surface positions found no ocean peak over Y 100. A separate survey of 13,243 wet columns found no low banks and recorded 13 steep drops.
- The ocean sample found 565 basin points, 6 trench floor points and 48 wall points. Water sat immediately over sand at all three test sites.
- With the separate Nether selected, the same Overworld chunk had zero lava positions at Y −1952.
- The 5.5.0 generator loaded in a test fixture with 5.1.0 preset data reproduced all five cumulative underground checksums across 125 chunks and 65,024,000 block positions. The same test with new 5.5.0 presets produced a different result as expected.
- The gallery section contained 106 air blocks and five solid blocks at the crossing. In the integrated Nether test chunk, lava covered 226 of 256 positions at Y −1952.
- The earlier regression seeds passed all 49 channel checks and preserved all 810 ice heights. All 203 former iceberg pillars were absent.
- DH rough heights matched the generator for 1,115 sampled columns across four sites at a configured distance of 256 chunks. Live generation speed depends on the client and world.

## 5.1.0 The Untamed Earth

[UntamedProbe](tests/UntamedProbe.java) runs inside a disposable NeoForge test server with a seed 0 default Ascension world. It checks the saved profile, disabled and reduced-height settings, terrain materials and openings. The test samples 332,929 positions and compares real blocks to base columns at selected landmarks. It checks neighboring heights at both the lava channel and glacial lake.

On seed 0 the four independent settings each produced only their own group when set to 100% with the others off. The server verified water at Y 59 through Y 62 under the arch. The glacial lake and caldera checks covered 2,342 basin columns. A separate server scan found no low bank among 14,514 wet samples. Y 767 survived serialization and the build limit rejected Y 768.

Distant Horizons 3.5.0 matched 826 sampled surface heights in the three regions at a configured distance of 256 chunks. Five cumulative checksums below Y 0 matched 5.0.10 over 125 chunks after carving. This covers 65,024,000 positions and excludes later decorations.

For a visual check, visit the [sample sites](GUIDE.md#a-seed-to-explore) from above and allow the surrounding chunks to load. Check the water beneath the arch and the transition from the glacier to its lake. In an older world the four new controls should have no effect on unexplored chunks.

## 5.0.10 Natural Valleys

- Run `testmod.NaturalValleysProbe.verify(level)` on a fresh seed 0 Ascension world with standard oceans. The 65,536 profiles matched in forward and reverse order. In the sampled lower slopes the count of eastward steps of at least four blocks fell from 1,621 to 1,325. The sample includes 2,140 low rocky columns. The cache test reuses surface and floor readings, evicts them with coordinates 64 blocks away and checks the original readings again.
- The same seed reached Y 500 at X −5023, Z 558. A rock bridge at X −8780, Y 350, Z 358 had an intact deck with air beneath it. Use `testmod.WildHighlandsProbe.verify(level)` for the bridge and saved terrain profiles.
- Repeat the 5.0.9 Large Oceans river check below. The same 6,319 wet columns remain. All 16 natural overhangs match the control site by position and material. None of the 49 wet transect samples had a mountain cap.
- On seed 0, the Y 256 custom peak and Y 500 default both reached their configured height. The server serialized 175 vertical sections, preserved a block at Y 767 through a chunk write and read, and rejected placement at Y 768. The alpine basin survey counted 11,805 water columns, with no adjacent dry bank lower than the test threshold. The flowing waterfall at X −4144, Z 9740 and icefall at X −4115, Z 9993 passed their column checks.
- In a separate NeoForge client with DH at 256, 30 points along the reported river stayed within the river preview threshold. All 95 sampled steep slopes matched surface height queries and were stable on repeated lookup. These checks used Sodium, Create, Bellwake and Abandoned Mines. The client logged a 3.5-second server delay during startup while other tests ran.
- The five cumulative underground checksums matched 5.0.9 across 125 chunks and 65,024,000 positions after carving. This excludes later features. The Large Oceans coastal test also passed for the 203 previously affected iceberg columns, all 607 unaffected samples and the 3,132 previously detached positions.

## 5.0.9 Riverbanks

- Use a new Ascension world with Large Oceans and seed `-8251797806874049641`. From X 446, Y 62, Z 221, face the bank at X 438, Z 238. Expect water at Y 62 with air at Y 63 and 64.
- Run `testmod.RiverBankProbe.verify(level)` in that world. Across X 384–495 and Z 208–287, 6,319 columns contained water at Y 62 in both versions. The number covered by solid blocks at Y 63 fell from 3,040 to 16. Those 16 matched the coordinates and materials in the standard Terra Profunda world with Large Oceans. All 49 sampled wet columns along the transect passed both height checks. A separate client run checked 30 DH preview heights.
- On seed 0 with standard oceans, 97 of 237 samples in a former low pool had underlying water at Y 62. The revised course leaves the valley open. A different outlet at X −1216, Z −5440 contained water at Y 107. Both flowing falls and icefalls generated. The saved 5.0.8 profile retained its glacial lake at X −4080, Z 10224.
- All five cumulative block checksums below Y 0 matched 5.0.8 through carving across 125 chunks on seed 0. The comparison covered 65,024,000 positions from Y −2032 through −1, before features and decorations.

## 5.0.8 Stability and terrain cleanup

- Run `testmod.WildHighlandsProbe.verify(level)` on seed 0 with default Ascension. Among 43,852 shared foothill edges, 460 height changes reached four blocks or more, down from 498 with saved 5.0.7 options. A bridge at X −9359, Y 424, Z 526 retained air under a solid deck. The lake at X −4080, Z 10224 remained at Y 314. The test for saved 5.0.6 settings returned Y 288.
- The summit reached Y 500. The server saved and read a block at Y 767 and rejected Y 768. All five below-zero block-state checksums matched 5.0.7 through carving in 125 chunks on seed 0. This covers 65,024,000 positions at Y −2032 through −1. It excludes later features and decorations.
- Run `testmod.CoastPreviewProbe.verify(level)` in Ascension with Large Oceans on the seed in the test. It checks a 512 × 512 area at four-block intervals and revisits the elevated columns in reverse. The 6,340 land heights matched the 5.0.7 reference signature with 29 corrections.
- The separate coastal regression checked 3,132 formerly detached positions in base columns and generated terrain. None retained an isolated rock block. All 203 previously affected iceberg columns reached the intended seabed. The other 607 sampled columns and all 810 ice top readings matched the pre-fix reference.
- In an isolated NeoForge client with DH at 256, the preview matched 2,046 sampled highland heights above Y 220 and the summit chunk matched all 256 modeled heights. The weather test exercised blowing snow, avalanche and glacier sounds, shelter and short trips around the summit.
- `LocalLoadTest` simulates high heap use, delayed nearby chunks, recovery, world reset and the limit on new retrievals. The client run did not exhaust memory. See [performance notes](PERFORMANCE.md#local-memory-check) for test limits.

## 5.0.7 Wild Highlands

In the seed 0 server survey, the summit reached Y 500 and the world retained 175 sections. The lake survey found no open banks among 25,999 wet columns. The bridge at X −10325, Y 356, Z 913 had a solid deck above open air. The rough DH finder agreed with 2,050 sampled highland columns. The summit chunk matched the terrain model in all 256 columns.

In the separate Large Oceans regression, all 3,132 previously detached positions were clear on regeneration. In the 810-column iceberg survey, 203 incorrect pillars returned to the intended seabed. The other 607 columns and all ice top heights were unchanged. Some of the submerged ice extended farther down once the rock was gone.

- Call `testmod.WildHighlandsProbe.verify(level)` from a disposable NeoForge server test on seed 0 with default Ascension options. It checks the saved 5.0.6 settings, the glacial lake at X −4080, Z 10224, scree support and a bridge over an air gap.
- Check the lake at Y 314 in a new world. The 5.0.6 model still puts the water at Y 288. Check spillways with waterfalls on and off, then lower the snow line to see the frozen upper cascade.
- For Large Oceans, check elevated stone on both sides of chunk boundaries before and after surface decoration. For submerged icebergs, compare the first solid block below the ice with the expected local shelf depth. Preserve attached land and ice.
- On a snow-covered summit, check for a distant avalanche and a smooth transition into and out of a whiteout. Move under a roof to check that outdoor effects stop. Switch particles to Minimal and clouds off to suppress drifting snow and mist.

## 5.0.6 Living Mountains

- The test server accepted and serialized a block at Y 767 and rejected placement at Y 768. The lake survey found no broken banks among 18,553 water columns.
- A seed 0 comparison with 5.0.5 matched all five block checksums after carving across 125 chunks. The sample covers 65,024,000 positions from Y −2032 through −1. A separate 4,096-column check retained the previous Ascension height signature.
- In a fresh Ascension world with seed 0, check the arch near X −10715, Y 271, Z 820, the meadow at X −10694, Y 193, Z 991 and the glacier fissure at X −10613, Y 343, Z 748. The cold-waterfall check uses a custom snow line of Y 180 at X −4114, Y 266, Z 9993.
- In the isolated client, the summit chunk matched all 256 modeled heights. The test advanced the storm and sound timers to check whiteout intensity and the rockfall event. Adding blue ice triggered the glacier sound. A solid roof stopped the squall and outdoor sound and activated sheltered wind. With DH configured to disable vanilla fog, the shader still reached full fog at about 30.5 blocks during the 65% whiteout. The test used a virtual audio output.
- The menu tests check independent sliders, saved values and the storm fade. Check **Done** on both screens and confirm **Cancel** discards a draft.

## 5.0.5 wind checks

Minecraft decoded all four looping sounds and four gusts. The client tests check 3,001 blend positions, including the transition into storm wind. At most two loops play together, with a separate channel for the occasional gust.

## 5.0.4 wind checks

A disposable NeoForge client using an Ascension dimension and a flat test floor ran with DH at 256 and distant generation off. The loop was silent at camera Y 189, reached 0.12 volume at Y 226 and 0.32 at Y 501 on the same channel. A test timer triggered a gust over the breeze. Both stopped under a roof and underwater. The loop resumed on return to exposed air. OpenAL used a silent output device for the automated checks.

Minecraft decoded the 18-second breeze and 8-second gust. The client tests also cover the Y 200 default, gain through Y 767, mute, custom thresholds, volume and configuration persistence.

## 5.0.3 mountain checks

The disposable Ascension client used seed 0, with DH at 256 chunks. Its rough height finder matched the model at 2,048 sampled columns above Y 220. The summit chunk matched all 256 modeled heights. The client reached full snow intensity in a thunderstorm on a frozen peak and cleared wind and blowing snow under a solid roof. Minecraft decoded the eight-second wind effect and loaded its subtitle.

A server test placed a block at Y 767, serialized and reloaded its chunk, and rejected placement at Y 768. A survey around an alpine lake found no exposed bank gaps among 18,553 wet columns. A second seed with Large Oceans passed the same check across 19,330 wet columns. The earlier 5.0.2 generator kept the same summit and the same aggregate over 4,096 height queries.
