# Terra Profunda 7.4.2 · Performance

[Player guide](GUIDE.md) · [Run the checks](VERIFICATION.md#automated-checks) · [Report an issue](https://github.com/Sgtwaffles22/terra-profunda/issues)

For a long view with less work near spawn, keep your preferred Distant Horizons (DH) distance, start with **Detail radius 25%** and leave **Adaptive work** on. At 256 chunks, that allows detailed generation out to 64 chunks after startup. Surface previews can still extend to the full 256.

Fresh Ascension worlds use 175 vertical sections per chunk. The standard Terra Profunda preset uses 147. It keeps the native Overworld noise span and adds rock above the existing surface only where the range rises above it. High mountain chunks require more block work than lowlands. Compare like-for-like routes and allow for initial generation on arrival.

## Ocean shelf survey in 7.4.2

The survey reads seeded heights near sea level without requesting adjacent chunks. It counts each wet border column once and stops when it finds land outside the ocean biome, shallow ground, a high point or an oversized patch. Shelf decisions use the existing worker caches. The shelf limit is 2,048 connected land columns and the prior deep-water limit is unchanged.

Distant Horizons can overestimate dry land at the waterline. For eligible ocean samples the preview checks the native height before showing a low island. This leaves the distance, worker budget, underwater detail and ordinary submerged height estimates alone. [Verification](VERIFICATION.md#ocean-shelves-in-742)

## Dedicated servers in 7.4.1

**Player biome searches.** High Peaks checks the same 6,400-block search radius, 32-block horizontal stride and 64-block vertical stride as Minecraft. A single lower-priority worker checks only possible summit heights and computes one mountain profile per column. The worker reads the seeded sampler without requesting chunks. The server delivers the result. Other player biome searches share a two-millisecond budget per tick, checked between columns. One expensive column can exceed that budget. Console and scripted results remain synchronous.

**Distant Horizons 3.5.0.** On a dedicated Terra Profunda Overworld, a player teleport event covering at least 32 blocks, a 75 ms tick or two consecutive 45 ms ticks temporarily limit new DH work. The server also checks gaps between ticks after subtracting 50 ms for normal pacing. With one or more generation tasks already in progress the queue waits before starting another. Existing tasks finish normally. After 40 consecutive ticks below 35 ms the cap rises to two. After 40 more it returns to DH's normal policy. DH's own health checks and limits still apply.

This leaves the worker counts, runtime ratio, LOD quality and client distance unchanged. The client can stay at 256 chunks. An independent server request limit of 128 chunks still applies where configured. Background coverage can take longer while throttled. Add `-Dterra.serverAdaptive=false` to server JVM arguments to compare with native DH scheduling after a restart. Single-player keeps its existing controls.

**Worker reuse.** Generation 15 shares a bounded cache of completed mountain profiles on the four-block grid and wet/dry samples on the 16-block grid. Entries are scoped to the terrain model and climate sampler. Scratch data and partial searches remain local to each worker. Each cache has 16,384 slots. Underground density reuse gives each of the seven edge positions per tile a distinct slot within an eight-by-eight chunk window. All hits still check position and noise inputs.

**Diagnostics.** Start with `-Dterra.performanceLog=true` for ten-second summaries. The worker log totals elapsed milliseconds across terrain build, ocean and mountain passes. These totals overlap across threads. They are neither CPU time nor server tick duration. Profile hits, shore hits, density hits and DH deferrals count reuse or deferral events. Remove the flag and restart to disable logging.

**Testing advice.** Keep the original worker settings first. Compare repeated commands from the same coordinates and separate new destinations from loaded ones. Record the longest tick, time to receive coordinates and time to see usable terrain. Only then try reducing server DH workers if exploration still causes lag. A 20 TPS snapshot can hide a stall between samples.

## The Erosion Update

Each active river survey keeps a 64 × 64 array of 64-bit entries per worker and sampler. Generation 11 also uses a 256-entry row cache per survey to reuse intermediate values when sampling adjacent columns. This adds 4 KiB per survey. The coastal shelf survey is allocated only when a headland needs it. The search radius remains bounded at 320 blocks. Climate, temperature and humidity queries share one position per mountain column.

Waterfall audio samples at most twelve positions in loaded chunks every ten ticks while searching. The check pauses after a sound plays. Wind and haze reuse the existing exposure survey.

Rough DH passes reuse their climate sample arrays on the same worker. Each pass clears the samples before returning the arrays. Nested passes use separate storage. Mountain styles share the same height queries across generation, previews and the Living Atlas.

## Distant preview changes in 7.1.4

All sampling stays within the 16 × 16 chunk that owns the water calculation. The fine grid tracks four points per interpolation cell. If both points along a column have finished, it skips the corresponding interpolation. A gap at one point leaves the other points active.

At four- and eight-block spacing, the worker keeps four 64-bit words per sampled point to record solid blocks from Y 64 to 319. When a high column has a break below the surface, the support walk can reuse those layers. It still checks neighboring columns for connections. This adds up to 16 KiB of bit data at four-block spacing and 4 KiB at eight-block spacing per active pass. It retains no additional noise samplers. Thin shelves and ambiguous waterline samples continue to use regular height queries.

The distance, underground generation, ocean detail, worker counts and queue ordering are unchanged. [Performance and terrain checks](VERIFICATION.md#714-preview-checks)

## Distant preview changes in 7.1.3

The Ascension preview worker now uses one extra eight-block section in each tile to check the waterline. If a column is empty from Y 319 through 64, it checks for air at Y 63 and water at Y 62 using the same sampler. A confirmed open channel can return sea level directly when river protection is enabled and the mountain model has no island there. Other low or uncertain columns still use Minecraft’s regular height query.

At two-block spacing, a cell holds four requested columns. The worker only stops early when every one has encountered a break below its surface. For high terrain, the support check can skip a second search for a break that the preview already found. It still follows connected rock across chunk boundaries. Clipped height queries bypass the grid.

The tile limit remains 32 per pass. Only the preview calculation changed. The distance setting, underwater detail, adaptive limits and scheduling stay the same. [See the paired measurements](VERIFICATION.md#713-preview-checks).

## Distant preview changes in 7.1.2

On low banks the preview sampler can confirm solid ground from Y 64 up to a first free height of Y 66 through 72. This avoids a second scan through the full height range. If the first cell contains a gap or only one layer of ground, the worker still performs the full query. The waterline and upper terrain checks are unchanged.

Each preview pass now holds at most 32 reusable tile arrays. A tile covers one Minecraft chunk. The old cache could grow to 256 tiles and then clear them all. Each slot checks the full signed chunk coordinates before reuse. The pass belongs to one thread and one generator, and closing it restores any outer pass. This cache has no effect on the DH database or render distance.

## Distant preview changes in 6.3.1

The Ascension preview worker groups regularly spaced DH queries within a 16 × 16 area. It reuses the native noise calculation for samples two, four or eight blocks apart. The worker discards the grid at the end of each surface pass. It uses the original query at the waterline and for unsupported generator settings.

The startup guard operates only in local play while the surface preview phase and the above-water ocean floor limit are active. Each frame it looks for a connected path across nearby uploaded sections. A missing link may temporarily leave sky visible. Distant generation, uploads and detail refinement continue on their usual schedule. Diving bypasses this filter.

## Sculpted Earth

The new terrain functions sample world coordinates without requesting neighboring chunks. Where mountain and native terrain heights overlap, the DH adapter checks the generator’s surface height and caches the result. This keeps narrow waterways visible even when a rough estimate would close the valley. The first lookup can cost more in these areas. The change leaves DH’s scan limits and configured distance alone.

## A Living Planet

The Living Atlas samples 66 × 44 points in short batches. It creates no playable chunks and writes no Distant Horizons cache. The generation workers reuse climate and river surveys. The chamber network uses the existing four-block density grid. A worker skips the chamber decoration pass outside the center of each region. Shore ambience checks loaded blocks only.

The 256-chunk DH setting is a target distance. A matching height sample checks terrain accuracy. It does not measure how quickly a new world fills the horizon.

## 5.5.0 terrain costs

The generator plans the gallery and Nether shapes on the existing four-block density grid. Each gallery checks its distance from the current cell's centre before sampling the finer noise. The trench calculation skips new branches outside the fault corridor. The same terrain profile supplies playable chunks and surface height queries. The Distant Horizons distance and its scan limits stay under client control.

## Ascension surface features

Each terrain worker remembers up to 256 site surveys for its current climate sampler. The survey samples climate and river distance without requesting neighboring chunks. The inner parts of calderas and glaciers can skip the original ridge calculation where the new shape fully replaces it. The surrounding slopes blend with the existing terrain. The same surface profile drives height queries and distant previews.

## Highland terrain

In new Ascension worlds, the generator samples the valley and depth fields on a 16-block grid. The survey checks the closest points first. It stores squared distances up to 96 blocks away in 5.0.10 and 80 blocks in saved 5.0.9 worlds. The grid uses one byte per entry in addition to its coordinate key. Mountain slopes, height queries and distant previews share the same rules. A final waterline check protects narrow channels between samples. Areas that were previously high summits can now require Minecraft’s slower base height calculation. Compare similar terrain when measuring generation speed.

In 5.0.9 on seed 0, the 64 × 64 area starting at X −9084, Z 5247 changed from summit to valley. Only 36 columns qualified for the shortcut that skips the native height calculation, compared with 3,824 in the summit area starting at X −5055, Z 526. In three passes over 241 points, the median lookup time for the entire valley sample was 708 ms, including a native baseline of about 590 ms measured separately. The new summit sample took 54 ms. These are isolated height queries. They do not measure frame rate, server ticks or overall DH speed.

The mountain model shares ridge calculations across nearby columns. A bridge survey checks both banks before cutting the ravine and caches the result for that mountain cell. Large Oceans uses a separate connectivity check for elevated rock. It follows overlapping vertical bands across chunk borders and samples neighboring columns in groups of 16. Searches stop at 2,048 bands in new Natural Valleys worlds and 1,024 in earlier worlds. A search that hits the limit keeps the formation intact. This limits work on large connected mountains, though unusually large detached formations can survive.

### Repeated height lookups

For new Ascension worlds, each worker caches up to 4,096 surface and ocean floor queries and waterline checks. Coordinates, generator and random state must match. Clipped queries bypass this height cache. DH retains its own scan limits and distance. On steep terrain, some near-surface disagreements trigger an extra check against Minecraft’s terrain height.

In a 5.0.10 seed 0 test, the first pass over 241 surface heights in the valley took 901 ms. The same queries on the same worker took 0.13 and 0.06 ms in the next two passes. For comparison, the three passes with 5.0.9 took 708, 726 and 689 ms. The terrain differs between versions, and other local tests were running. This checks reuse. It does not estimate performance on a new route, overall DH generation speed or in-game frame rate.

## Mountain weather

Exposure checks reuse up to 256 column heights for five ticks. They read loaded chunks only. Eight checks twice per second estimate wind shelter and valley mist. The client skips snow outside a ten-block radius and reduces work behind the camera. Probes for glacier ice run only when a sound is due. **Minimal** particles disables the extra snow.

## Local generation under load

With Adaptive work enabled in single-player, the client checks Java heap use twice per second. Three readings at or above 85% or one at 94% trigger a slowdown. Four consecutive readings at or below 74% clear the memory limit. If the heap settles slightly higher, 20 consecutive readings at or below 80% also release it. At normal tick speed this takes about ten seconds. A higher reading restarts that count. The existing gradual recovery of the worker budget and nearby chunk checks still apply. After fast horizontal travel the client also checks the nine chunks around the camera without requesting new chunks. If the center or at least three chunks are missing, the limit stays active until three complete samples or ten seconds after movement stops.

While limited, Terra Profunda admits one DH retrieval at a time and caps the requested worker runtime share at 15%. The distance, scan limits and underwater detail stay the same. The overlay reports **heap pressure** or **loading nearby chunks**. These checks can reduce contention, but a modpack can still run short of memory.

## Local memory check

In 5.0.8, nearby requests for Large Oceans preview heights can share a native noise sampler. It tests every block from Y 64 to 319 at each grid point so even thin gaps are visible. The sampler is temporary. Only the solid intervals are cached.

Across four passes over 6,340 elevated positions, the test thread allocated an average of 2,369 MiB per pass, down from 8,442 MiB in 5.0.7. That is a 72% reduction in cumulative allocation for this specific check. These figures do not measure retained heap or total game memory. Other tests ran concurrently and CPU budgets differed, so elapsed times are unsuitable for comparing generation speeds.

The 5.0.8 client test used 8 GiB of heap, DH at 256 with Medium quality on both axes, seven Minecraft chunks, Sodium, Create, Bellwake and Abandoned Mines. Peak heap readings before and after young collections were 4,746 MiB and 3,128 MiB. The log contained one 4.35-second server delay during the initial summit visit and no memory warning. This route was shorter than the 5.0.7 test below. It does not measure full-modpack performance or long-distance exploration.

The 5.0.7 travel test used an isolated client with an 8 GiB Java heap, four DH workers, 256 DH chunks at Medium quality on both axes, seven Minecraft chunks, Sodium, Create, Bellwake and Abandoned Mines. It covered 1,760 blocks in 160-block jumps about ten seconds apart. Other isolated tests also ran on the machine.

During about 215 seconds of GC logging, peak usage observed before a young collection was 6,384 MiB. Peak usage just after a young collection was 3,324 MiB. The client logged no DH memory warning or Java out-of-memory error. The server logged six delays, and nearby chunks fell behind the jumps. This was a stress test during development. Long sessions and a full modpack may need more memory.

## Distant Horizons settings

Open **Mods → Terra Profunda → Config → Distant Horizons**. Select **Done** on both screens to save. These controls were tested with DH 3.5.0.

| Setting | What it changes |
| --- | --- |
| **CPU** | Sets a temporary worker budget in singleplayer. **DH default** gives DH control of CPU use, detail radius and travel priority. |
| **Detail radius** | Sets the maximum share of the DH radius eligible for detailed generation after startup. **Surface only** skips the detailed pass. |
| **Adaptive work** | Reduces work during travel or slow frames and server ticks. Work ramps back up as conditions improve. |
| **Statistics** | Shows FPS, local server tick time when available, and scheduling status. During managed generation, look for jobs per second and coverage. |
| **View overrides** | Enables quality profiles, texture simplification and culling options. It starts off. CPU and detail settings work independently. |
| **Hide distant ocean detail below Y 0** | Starts on. From above, it hides deep detail in distant oceans. Diving restores full depth. Land, lakes, rivers and cached terrain are unaffected. |

**Ocean culling** is a separate option under **View overrides**. It starts off. When enabled, it can suppress distant rendering deep underwater or when looking straight down over deep water. Leave it off to keep distant views while diving.

## What happens after joining

In a singleplayer deep world with a managed CPU budget, Terra Profunda gives surface previews priority while the horizon fills. Nearby gaps, outward expansion and DH’s normal requests share turns. A surface preview may lack trees, structures or small openings until more detail arrives.

At DH distances of 128 chunks or more, the scheduler can defer large tiles entirely outside both the camera and zoom target areas. It keeps a two-chunk margin and partially visible tiles. When you stay still, a missing outer tile can become eligible for a spare request after 15 seconds. DH decides whether to accept it.

With adaptive work enabled, one server tick of at least 75 ms or two consecutive ticks of at least 50 ms trigger a temporary worker runtime cap of 25% or less. The worker count and target distance stay in place. The integration leaves DH’s vertical scan limits alone.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| The view ends at Minecraft’s render distance | Confirm that DH rendering and distant generation are enabled in DH. In singleplayer, stay unpaused and still above ground. Watch whether **horizon** increases. |
| The game stutters while the view fills | Enable **Adaptive work**. Try a lower **CPU** budget or **Surface only**. Change one setting at a time. |
| Distant terrain disappears in a cave | Terra Profunda hides distant surface previews in enclosed dry caves and the integrated Nether to prevent surface colors showing through. Check the view again in open air. |
| The integrated Nether looks too hazy | Open [Fog distance](GUIDE.md#fog-distance). Set a custom Nether distance, then raise the fade start percentage to keep nearby terrain clear. |
| The seabed looks different from a boat | Dive below the surface to check full depth. To compare from above, toggle **Hide distant ocean detail below Y 0**. |
| Looking down a shaft hurts FPS | With Sodium 0.8.15, reduce **Extra shaft depth** or use **Adaptive** instead of **Full detail** for distant surfaces. |

## Compare two runs

1. Use fresh worlds with the same seed, terrain options, mod list and graphics settings. Record both render distances. For a repeatable example, use 12 chunks in Minecraft and 256 in DH.
2. Start timing when you join. Stay still above water near spawn with the game unpaused. Keep the same camera direction. Measure travel separately.
3. Record **near**, **horizon**, **jobs/s**, FPS and local server **ms/t** at one-minute intervals for five minutes. Note pauses and any **limited** periods.
4. Compare coverage at equal times. A job can cover different areas at different resolutions, so jobs per second cannot be read as chunks per second. The overlay tracks initial coverage. Check the visible horizon separately for gaps.

## Checks for 5.0.3

The [verification guide](VERIFICATION.md) covers request order, tile bounds, delayed requests, spike recovery and vertical rendering. The renderer can reuse a sort order for matching layouts while reading color, light and material from the current column. The checks compare packed output against DH. Their timings measure isolated workloads and cannot predict gameplay FPS.

## Mountain generation

New Ascension worlds reuse the ridge calculation across slopes and cache exact neighboring columns for spire checks. Above the highest possible alpine biome band the generator carries the same sky biome upward in each column. The surface preview skips shoreline corrections on raised terrain that already exceeds the native height. All three caches are scoped to the relevant world or sampler.

The client shifts the fog start on the active frame. It leaves Distant Horizons’ configured radius, fog settings and scan limits intact. Weather reads loaded chunks only.

### Local timings

Two isolated NeoForge servers used seed 0 near X −9084, Z 5247 with default Ascension mountains. Each server warmed up on 25 chunks and timed five batches of 25 fresh chunks through the carving stage. The second pass reversed the order with House of Doodles closed.

| Build | First pass | Reverse order |
| --- | ---: | ---: |
| 5.0.2 | 9.97 s | 8.25 s |
| 5.0.3 | 7.88 s | 8.09 s |

The reverse pass saved about 2% of the time. Background load varied, so the larger first difference should be treated cautiously. These tests measure generation through carving only. They cannot predict live server tick time, FPS or DH throughput.

All runs returned the same rolling checksum for 65,024,000 block states from Y −2032 through Y −1. That comparison excludes later decoration and structures.
