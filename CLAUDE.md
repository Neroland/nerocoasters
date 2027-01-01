# NeroCoasters — agent guide

> Distribution: uploads go to CurseForge and GitHub Releases only. Do not add references to any other mod-hosting platform.

NeroCoasters is the roller coaster mod of the Neroland mod family, built on **Neroland Core**: free-form track, trains,
stations and the park around them. It never duplicates a sibling: item transport by rail is NeroLogistics' Freight Trains,
and energy, the Field Repair Kit, batteries and the HUD notification stack are Core's.

**Status: 1.2.0** (`mod_version`; Core pin 1.42.0): the Ride Designer, the Builder Cart and eight coaster families
(Steel, Mine Train, Timber, Spinner, Inverted, Wing, Single Rail, Mag), each with its own track, supports, train and limits,
and paint for all of them. A Ride Designer edits
a ride's *plan* from twenty-seven parts or a ready-made ride, shows it as a ghost, sends a ghost train round it, rates it and
lists its materials. A docked Builder Cart then builds the plan block by block from the designer's stock and mends
breaks (Auto Repair). Building by hand still works: Track Nodes joined with the Track Wrench
carry smooth track (one Steel, Timber, Alloy or Starsteel Track a block); a node's settings make a stretch a station, a lift, brakes or moving track and
steer it by heading, pitch and lean. Cars form trains that players ride, up to eight on one ride, kept apart by blocks. A ride runs on Neroland energy from a
Power Inlet (the Ride Generator burns furnace fuel) and is run from a Control Desk. A broken node, track or support closes the
ride until it is mended. A park stands around it: gates and tickets, ropes, a sign, sensors and effects, a camera and its booth,
operators, mob riders, blueprints and share codes (`command/ParkCorner` shows them all, in the gallery and the demo plot). Four flat rides (Carousel, Sky Wheel, Star Flyer, Drop Tower) need no track: one base block, a frame of Steel Supports set by the cart, and
moving parts drawn by the client. It works with the other Nero mods, none of them needed (see "Other Nero mods" below). `/nerocoasters gallery` builds a show ride and a small one of every family
(`command/FamilyRow`), three with moving track (`command/MovingRow`) and the four flat rides (`command/FlatRow`), all shared with the demo plot, and plans another (`gallery build` sends the cart), `demo/NeroCoastersDemoModule` is the exhibit in Core's Nero
Mods Demo world (`>=26.3` only) and `/nerocoasters privacy export` shows a player's own rows. Telemetry goes to the NeroCoasters Sentry project (EU).

The rules of the ride code:

- **The server decides.** Track, trains, power, materials and ownership live on the server (`server/`, `ride/`). A
  client is sent a ride's nodes and now and then where its train is (`network/RidePayloads`), and repeats the same sums
  in between; it never decides anything.
- **`track/` and `physics/` are pure Java.** No Minecraft class, so the server, the client and the unit tests work out
  the same shape and the same motion. Keep them that way.
- **The ride store names only a ride's owner and operators** (`ride/RideStore`, through Core's `SavedDataRecovery`): UUIDs and the
  ride's name, erased and exported by `data/CoasterData`. Never who rode, and no player in a log line. The one packet with names is
  the desk's list of operators, resolved for the owner's own open screen and kept nowhere.
- **A plan is never the ride.** `design.RidePlan` is immutable and every edit makes a new one, so undo is a list of old
  plans (64 deep, session memory). The ride that stands changes only when a build starts. `design.PlanReport` (path,
  materials, test run, ratings, problems) is worked out away from the server thread.
- **One block at a time.** Building and mending are the same work: starting a build puts the plan's missing blocks into
  the ride's broken blocks and the cart lays them, supports of a spot before its track. Land
  claims (Core `ClaimChecks`) are asked for every block still to be laid when a player starts or resumes a build; Auto
  Repair does not ask, because it only puts back what stood there. A block is taken from stock as it is laid, and never
  makes the server load a chunk; the cart waits instead and keeps its place in the save. A free (creative) build takes no
  stock, but for blocks somebody broke after they were laid (`Ride.owed`), or breaking them would give material away.
- **Nodes of a designed ride are repaired, not cut.** Breaking a node cuts the track only on a ride without a designer.
- **A family is data.** `ride.Family` holds a family's material, most cars, seats, limits, needed room and forces; code asks it
  and never tests for a family by name where a value will do. `ride.Livery` is a ride's family and the paint of its track,
  supports and cars (0 = the family's own colours, else dye number + 1). By hand, the track laid decides the first family
  (`Material.first`) and the first car settles it; a car must match the ride's material. Better families cost better
  materials, and none is ever locked.
- **A new family needs** its car item in `tools/content.py`, texts (with `demo.nerocoasters.<id>.*`), a car, track and support
  look, a sound (`ModSounds.rolling`), a ready-made ride and a wiki section. `FamilyRowTest` rides it and checks its lane.
- **Who may do what.** `TrackWork.mayRun` (owner, server operators, the ride's operators, at most 16) covers the run buttons, the price and
  repairs; `mayEdit` (no operators) covers the track, the designer, the operator list and taking a ride down.
- **The park finds its ride by itself.** Every park block serves the nearest ride within 32 blocks, a Track Sensor and a Ride
  Camera the nearest track within 6. A sensor has its own signal strength, 1 to 15. `FACING` of gates, sign and booth looks at the guests, of sensor and camera at the track; effects face six ways.
- **Getting on.** Every way on goes through `server/Boarding`: a click on a car, on station track or, for guests, on a station's node. It also
  tells whoever is at a station or seated there what they can do (`ride.Guide`, only to them, only on a change), which `client/BoardingHud` shows.
- **Solid.** Track and supports have collision. A car is solid only while it stands along the grid (`CarEntity.solid`), because its box is upright; otherwise
  `SeatPlaces.aside` pushes: mobs on the server, the player on their own client. Nobody is set down on track.
- **Tickets and photos are session memory** (`server/Tickets`, `server/PhotoBook`), never saved, logged or shown to anybody else. The price is
  shown before a ticket is taken, and it is paid only when the train leaves with its holder aboard, through Core's
  `CurrencyApi`. Never find out who pays by who stands nearest. A `ride.Photo` has a name only when its rider asked for it.
- **A mob on board is never lost**, whatever ends the ride: unload, crash, stop or demolition. `nerocoasters:guests` come by themselves,
  `nerocoasters:passengers` by lead or push; both are generated tags.
- **Effects are looks.** They follow their redstone signal, hurt nothing and set nothing on fire. A light or flame changes at most three
  times a second, and "Reduced effects" makes it steady.
- **A blueprint and a share code hold a plan and a name**, no author, place or owner (`design/PlanCode`). A code comes from a stranger: cap every size
  while reading it, and answer a bad one with a message.
- **Moving track.** What a stretch does is its node's `track.Section` plus a number (0 = the usual one). Drops, turntables and transfer
  tracks are `track.Mover`s: the path is laid as if they had moved, so it jumps at a seam, and everything that places a car, a rider or
  a sound asks `Mover.place` and `turn` with the piece's phase. A `track.Spur` is ridden twice, the second time with the last car leading
  (`TrainMotion.turns` odd). Blocks a piece passes on its way must stay free and get no support.
- **Several trains.** `ride.Traffic` (pure) runs them from `ride.Hold` to `ride.Hold`; a train leaves one only when the next is free, so there is
  always one hold more than trains. A hold it could not leave from rest is `RideTrack.weak()` and does not count. A ride's car items are cars
  times trains in every bill and give-back. Keep a few blocks between a waiting place and a mover.
- **A new section needs** its entry in `Section` (append), a look, a glyph, a card (`Part`), texts, a sound if it makes one, a place in
  `MovingRow` (`MovingRowTest` checks that all are shown) and in the wiki page Moving-Track.
- **Flat rides.** A ride has nodes or a `flat.Flat` (kind, size, base, front), never both: anything that takes a ride's first node has to ask
  `Ride.flat()` first. The base stands at the front edge and faces the guests, the ride stands behind it. `flat/` is pure Java, and where
  everything is follows from `FlatProgram` and the synced clock alone, so the server and the client agree; the program ends where it began. The
  frame is the ride's supports, and nothing moves or boards until it is whole. No power slows a ride down and holds everybody; a falling
  carriage is always caught. The wheel does not stop at the platform and boards cabin by cabin at the bottom; the others are sent like a train.
- **A new flat ride needs** its `FlatKind` (append), program, places and renderer, a base block with model, recipe and tags in `tools/content.py`,
  texts, a place in `FlatRow` (`FlatRowTest`) and in the wiki page Flat-Rides, whose table of supports and room is counted from `Flat`.
- **Enum orders are saved and sent.** `Section`, `Family`, `FlatKind`, `Part`, `Problem`, `CartState` and `Dispatch` are append only.
- **A new park block needs** its model, recipe and tags in `tools/content.py`, texts, a place in `ParkCorner` (`ParkCornerTest`) and in the wiki page Park.
- **Who is paid.** `Park.company` is an account from Core's `economy.Businesses`, chosen by the owner alone (`DeskMenu.BUTTON_PAYEE`,
  not operators and not server operators) and dropped with the owner. Pay `Businesses.payee(owner, company)`, never the field itself.
  Only the owner is sent the company's name; never tell a guest, and never put it in a log, the map or the link module.
- **Prices.** `ride.Park` holds the price of a seat and of a photo and the takings, a sum and never who paid. A photo is paid for when it is taken from the
  booth, never for more than it cost when it was shot.
- **`ride.Works` holds no player**: plan, supports, build state and the cart, all world data. Undo steps, the ghost and
  test results are never saved.
- **Limits:** 4,000 blocks a ride, twenty running trains under 0.5 ms a tick, and no mesh built per frame.
- **Never put `noSave()` on the car's entity type.** Minecraft refuses to let anyone ride such a type. The car keeps
  itself out of the save instead (`shouldBeSaved`).
- **Assets and data are generated.** Edit `tools/content.py`, then run `tools/gen_textures.py` and
  `tools/gen_resources.py` (both have `--check`); never edit their output by hand. `resources/AssetsTest` lists every
  block and item id and fails on a missing file.
- **Block textures are finished by `tools/neroland_style.py`** (the same file in every Nero mod; `--check`). `gen_textures.py` writes
  them through its `save_block`. It keeps every pixel's colour and only changes shading, and skips natural blocks by name; never run a
  hue change over a block. After a texture change, run `tools/preview_models.py` to redraw the wiki pictures.

## Other Nero mods

- **Gravity** comes only from `server.WorldGravity`, a share of Earth's from 0.05 to 3, asked at the station or the base now and then and followed only while
  nobody is out. Everything that works out a motion takes it from the ride's run (`RideRun.gravity`), also the designer's test. `compat/nerospace`: the façade
  `NerospaceCompat` and `NerospaceBridge`, the only class that names Nerospace (its `api` package); a failure turns it off for the session.
- **Music.** `music.Music` is what a ride plays, `music.Song` a copied song: at most 2,000 notes, no title and no composer. `compat/MusicDisk` knows
  a NeroNotes Custom Disk by its ids only, and `music.SongReader` reads its score and trusts nothing in it. `music.Voice` and `SongReader.Said` are append only.
- **Map and companion app.** Both read `park.RideView`, whose owner and operators only decide who may see it and are never sent. The map has two layers, because
  Core gives a layer one rule: `rides` (owner and operators, everywhere) and `rides_nearby` (within 128 blocks). Never a train's place, an owner or a guest. The link module
  (`link/`, contract in `USING-NEROLINK.md`) goes last in init and sends no place; raise `RideLinkModule.SCHEMA_VERSION` when a section changes its shape.
- **Milestones** (`progression/CoasterMilestones`, files in `data/nerocoasters/neroland_gates/`) are records for quests and trophies: written, never read to allow anything, and
  the UUID goes only into `ProgressionGates.open`. `progression/GuestCount` fires `nerocoasters:guests_carried` with a dimension id as its scope. Quest packs read the ids: never rename one.
- **Deeds** (`progression/RideDeeds`) go to Core each time a player finishes a ride, never on a show ride; an id is never renamed. NeroTrophies' season
  challenges over them are data in `data/nerocoasters/neroland_seasons/` (`SeasonDataTest`).
- **Quests and trophies** are data only: the chapter `park_life` in `data/nerocoasters/neroquests/`, `neroland_trophies/` and the collection `theme_park`.
  `progression/QuestPackTest` checks them. No quest depends on a gate that a server setting or another mod can keep shut.
- **Fairground for NeroColonies** (1.0.0 or later), data only: three blueprint levels and a morale file (2, 3 and 4), written by `tools/gen_colony_blueprints.py`
  (stdlib only; `--check`); then run `python3 ../nerocolonies/tools/check_blueprints.py --mod nerocoasters
  common/src/main/resources/data/nerocoasters/nerocolonies/blueprints`. Edit the Python, never the JSON. `colony/ColonyBlueprintsTest` checks it. The only blocks of ours in it are supports (`ride=false`),
  Queue Fences and Show Lights; never a Track Node, a flat ride's base, a gate, a sign, a machine or anything else with a block entity or an owner.

## Repository layout

| Path | What lives there |
|------|------------------|
| `common/src/main/java/za/co/neroland/nerocoasters/` | Loader-agnostic code (vanilla + Core APIs only, no loader imports) |
| `common/src/main/resources/` | Shared assets, lang, mixin config, `pack.mcmeta`, mod-list logo. Blockstates, models, item definitions, textures, loot tables, recipes, unlocks and tags are generated |
| `common/src/main/resources-26.3/` | The loot tables in the format of Minecraft 26.3 and newer (the base copy is the older format) |
| `common/src/test/java/` | Plain-JVM JUnit 5 tests, run in every NeoForge cell |
| `fabric/`, `forge/`, `neoforge/` | One branch per loader: entry points, platform and network implementations, manifest templates |
| `tools/` | `ecj.prefs` (analyzer settings), `gen_logo.py` (the logo and its animation; `--gif`), `content.py` (every id, element model, recipe and tag, as data), `gen_textures.py` (paints the 16x16 textures; Pillow, `--check`), `neroland_style.py` (the shared shading of block textures; Pillow, `--check`), `gen_resources.py` (writes the JSON; stdlib, `--check`), `gen_colony_blueprints.py` (the NeroColonies Fairground; stdlib, `--check`), `preview_models.py` (draws the models into `wiki/images/`; Pillow and numpy), the Gradle MCP server |
| `art/` | Logo outputs, the website / CurseForge descriptions, and the captured `gallery/` and `demo/` pictures |
| `wiki/` | Player-facing wiki pages, published to the public GitHub wiki |

Common packages so far:

| Package | What lives there |
|---------|------------------|
| (root) | `NeroCoastersCommon`: `MOD_ID`, `LOGGER`, the numbered `init()` and the server lifecycle hooks |
| `platform` | `PlatformInfo` (loader facts), `NetworkPlatform` (per-loader payload send) and `Services` (resolved once during init) |
| `network` | `CoasterNetwork` (channel `nerocoasters:main`, payloads declared once, loaders register them), `RidePayloads` (clientbound: a ride's track, supports and broken blocks, then only the blocks laid or broken since, where its train is, forget a ride, a designer's plan and its test, the Builder Cart, a finished ride, a ride's music and a speaker's song; no player in any of them), `ClientSink` (where clientbound payloads land; common code never touches client classes) |
| `config` | `NeroCoastersConfig` (Core `ConfigSchema`, file `config/nerocoasters.properties`; `telemetryEnabled`, and the server keys `builderBlocksPerSecond`, 1 to 40, `mostTrains` and `mostCars`, 1 to 8, `ticketsEnabled`, `maxTicketPrice`, `mobRiders` and `linkModuleEnabled`) |
| `telemetry` | `NeroCoastersTelemetry` (opt-out Sentry, EU DSN), `SentryLogAppender`, `ForeignMixinFailure` |
| `menu` | `MenuOpener` (the only way any NeroCoasters GUI is opened), `NodeMenu` (a Track Node's settings: section, steering, reverse), `DeskMenu` (a Control Desk's readings as data slots and its buttons, with the Park and Music tabs), `PhotoBoothMenu` (the viewer's own photos), `GeneratorMenu` (fuel slot and energy), `ClickLimit` (12 actions a second), `DesignerData` (the designer screen's slot and button numbers), `Halves` (an int as two data slots). Every button is checked again on the server: who may run or edit, reach, rate |
| `registry` | `ModBlocks`, `ModItems`, `ModBlockEntities`, `ModEntities`, `ModSounds`, `ModMenus`, `ModDataComponents` (a blueprint's plan and a photo; a tag below 1.20.5), `ModCreativeTab` (id `nerocoasters`, title `itemGroup.nerocoasters`), all through Core's `RegistrationProvider` |
| `design` | Pure Java: `Part` (the cards), `Elements` (a part and a size to nodes, and the size that fits a speed), `RidePlan`, `PlanCode` (a plan as a share code), `Presets` (the ready-made rides), `Supports` (where they stand), `PlanReport` and `Problem` (what a test found) |
| `track` | Pure Java: `TrackNode`, `Section` (what a stretch does), `Mover` and `Spur` (above), `TrackShape` and `TrackPath` (the smooth curve through the nodes, sampled), `TrackChain` (reversing and splitting a row of nodes), `TrackCells` and `Cell` (the blocks a track passes through), `Support` (a support block and the track it carries), `Vec` |
| `physics` | Pure Java: `RideForces` (gravity, rolling resistance, drag, the train's length), `TrainMotion` (one step of the train), `TestRun` (a lap that tells whether the train gets round and how the track should lean), `Force`, `Rating` (excitement, intensity, nausea) |
| `flat` | Pure Java: `FlatKind` (a kind's sizes, seats, energy and ratings), `Flat` (one ride: its frame, the blocks it sweeps, its cabins), `FlatProgram` (what it does, second by second), `FlatPlaces` (where every seat is), `FlatClock` (its time, slowed by a power cut) |
| `ride` | `Ride` (owner, name, nodes, sections, cars, dispatch, broken blocks), `Park` (operators, price, timer, mobs, photo price, totals), `Photo` (one picture as numbers), `RideStore` (the one `SavedData`), `RideTrack` (a ride's worked-out track; the most cars and trains it can have), `Hold` and `Traffic` (above), `TrainState`, `RideStatus`, `Dispatch`, `Family` and `Livery` (above), `Material` (the four kinds of track), `Spin` (how a Spinner's tubs turn), `CarPlaces` (where the seats are), `Missing` (what changed about the broken blocks), `Works` and `CartState` (what a designer adds to a ride: plan, supports, build and cart) |
| `server` | `FlatWork` (a flat ride's base, size, demolition and show rides) and `FlatRun` (its running side), `TrackWork` (the wrench, materials, repairs, cars, who may edit), `RideRun` (one ride's running side) with `RideTrains` (boarding, sending, power use, emergency stop, sync), `RidePower` (the inlet and desk that serve a station within 16 blocks), `Tickets`, `PhotoBook`, `MobRiders`, `WorldGravity`, `RideServer` (the tick and the server's start and stop) |
| `block` | `TrackNodeBlock` (`linked`, `waterlogged`), `TrackPieceBlock` (invisible: the ride draws the track), `FlatBaseBlock` (the bases of the four flat rides, `facing`), and the facing machines `power_inlet` (`lit`), `ride_generator` (`lit`), `control_desk` (`powered`) and `ride_designer`; `SupportBlock` for `steel_support` and `timber_support` (`ride`: true when a ride owns and draws it; `waterlogged`); `RideGateBlock` (both gates: `open`), `QueueFenceBlock`, `RideSignBlock`, `TrackSensorBlock` and `RideCameraBlock` (`powered`), `PhotoBoothBlock`, `EffectBlock` (`powered`, six ways) with `ShowLightBlock` (`color`) and `RideSpeakerBlock`; `PowerInletBlockEntity`, `RideGeneratorBlockEntity` with `Burner` (furnace fuel) and the shared `PoweredMachine` |
| `item` | `RideTool` (Track Wrench and the four kinds of track), `CarItem` (one for each family), `BlueprintItem`, `PhotoItem`, `RideBlockItem`, `Tooltips` |
| `entity` | `CarEntity` (a car riders sit in; placed along the track by the ride, never moved by itself) |
| `data` | `CoasterData` (Core `PlayerDataErasure` eraser and `PlayerDataExport` section over the ride store, `backupNow` after erasing) |
| `command` | `CoasterCommands` (`/nerocoasters privacy export` for everyone), `GalleryCommands` and the pure `GalleryLayout`, `FamilyRow` (a small circuit for each family, in lanes of 12 by 32) and `MovingRow` (three with every moving piece, on 96 by 18), `FlatRow` (the flat rides at their smallest, each with a desk and a sign, on 66 by 16), `ParkCorner` (every park block at the big ride's station) (`gallery`, `gallery build`, `gallery clear`: operators in creative) |
| `demo` | `DemoLayout` (pure: the exhibit's nodes and places, 96 by 96, the most Core allows, with the path along the middle; `DemoLayoutTest` checks the lap and its forces) and `NeroCoastersDemoModule` |
| `progression` | `CoasterMilestones` (the player record gates) and `GuestCount` (the threshold channel) |
| `music` | Plain Java: `Music`, `Song`, `SongReader`, `Voice` and `Beat` (when a note sounds) |
| `park` | `RideView` (a ride as the map and the app see it), `ServerRides` (reads them), `RideHandles` (a ride's handle for the app, new at every server start), `RideWatch` (what broke, was repaired or built), `RideIntegrations` (init step 5 and the server hooks) |
| `map` | `NeroCoastersMapLayers` over `NeroCoastersMapSource`, `TrackLine` (a track from above with few points) |
| `link` | The NeroLink module, schema 1: `RideLinkModule`, `RideLinkSnapshots` (`rides`), `RideLinkActions` (`open`, `close`), `RideLinkEvents` |
| `compat` | Small stand-ins for vanilla helpers that older Minecraft lines lack; `MusicDisk` and `nerospace` (above) |
| `client` | Client only: `CoasterClient` (the sink, screens, the client tick), `ClientRides`, `ClientRide` and `ClientTrain` (the rides sent, each train and moving piece carried on between syncs), `RideRenderer` (track and trains), `RideCamera` (the rider's view follows the car; whoever sits down looks ahead), `RideView`, `RideSounds`, `RideHud` (the rider's panel), `BoardingHud` (what to press at a station), `RideKeys`, `RideSettings` (comfort settings, `config/nerocoasters-client.properties`, never sent; opened by the mod list, a key or `/nerocoasters-client settings`, never a client root `nerocoasters`) |
| `client.mesh` | Pure geometry: `TrackMesh` / `TrackModel` (rails, spine and ties by section), `CarMesh`, `Mesh`, `Skin` (texture places), `ViewCone` (culling) |
| `client.screen` | `PanelScreen` (the flat base) with `NodeScreen`, `DeskScreen` and its pages, `GeneratorScreen`; `Flat` and `TextFit` helpers |
| `mixin` | `EntityMixin` (a guest on a ride never suffocates in a block their seat passes), `PlayerMixin` (the lap bar: no sneaking out of a moving train), `PlayerListMixin` (a rider who leaves the server gets off at the station first), `ServerPlayerGameModeMixin` (only who may change a ride breaks its blocks by hand); `mixin.client`: `CameraMixin` and `GameRendererMixin` (the rider's view), `LevelRendererMixin` (draws the rides), `LivingEntityRendererMixin` and `LivingEntityRenderStateMixin` (riders lean and turn over with their car) |

## Build

Stonecutter produces 60 cells, the same matrix as Neroland Core: Fabric on every `mc_versions` line (1.20 through
1.20.6, 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1), Forge on all
but 1.20.5 (no Forge release exists for it), and NeoForge from 1.20.2. Source is written for 26.x (26.4.1 is the main target); older lines use `//?` blocks,
`legacyRenames` in `stonecutter.gradle.kts` or `common/src/main/resources-<mc>` overlays. Java 25 for 26.x, Java 21
bytecode for 1.20.5-1.21.x, Java 17 for 1.20-1.20.4.

Every build script is Kotlin DSL: `settings.gradle.kts`, `stonecutter.gradle.kts` (the real root script; there is no
root `build.gradle.kts`) and each loader's `build.gradle.kts`, which is the central script for all of its nodes.

The scripts apply the `za.co.neroland.*` convention plugins from
[neroland-gradle](https://github.com/Neroland/neroland-gradle) (`settings`, `controller`, `neoforge`, `forge`, `fabric`)
and hold only what this mod does differently, through the `neroland { }` extension. Change shared build behaviour in
neroland-gradle, not here; plugin and loader-tool versions are pinned there.

Never run a plain `build`: the root `:fabric`, `:forge` and `:neoforge` projects are vestigial containers. Build
the cells explicitly, 26.x first, then 1.21.11 down to 1.20:

```text
./gradlew :neoforge:26.4.1:build :fabric:26.4.1:build :forge:26.4.1:build \
          :neoforge:26.3:build :fabric:26.3:build :forge:26.3:build ...
./gradlew :fabric:26.4.1:ecjCheck
```

All 60 cells must build and `:fabric:26.4.1:ecjCheck` must pass at every gate. `ecjCheck` runs the Eclipse
analyzer with `tools/ecj.prefs` (the same settings VS Code uses) and fails only on errors. Any unit tests in
`common/src/test/java` run as part of every NeoForge cell build.

Server GameTests (a built ride, boarding, two laps, repairs) live in `neoforge/src/gametest` and run with
`./gradlew :neoforge:26.4.1:runGameTestServer`. The client game tests live in `fabric/src/gametest`:
`:fabric:26.4.1:runClientGameTest` rides a full lap, `captureGallery` writes `art/gallery/` from `gallery_shots.json` and
`captureDemo` photographs the exhibit from `demo_shots.json`. All of them are dev-only and opt-in. After a change to
track, trains, a machine, the gallery or the exhibit, run the captures and look at the pictures.

Neroland Core is resolved from `mavenLocal()` or GitHub Packages; see [USING-CORE.md](USING-CORE.md).

## Ground rules

- **POPIA/GDPR.** The one player-keyed store is the ride store: a ride's owner and operators (UUIDs) and its name, until the ride is
  removed, the owner takes an operator off or their data is erased (plans, supports and builds on it are world data); exported by `/nerocoasters privacy export` and Core's export. Never who rode it; tickets and photos live in memory only.
  Any further player-keyed store needs an owner decision and lands with its erasure, export, retention and `PRIVACY.md` entry in
  the same change. Logs, telemetry, alerts and pushes carry no personal data: no UUIDs, names, coordinates or free text.
- **Neroland Core is the only hard dependency.** No sibling mod in any manifest and no reflection into a sibling.
  Siblings are reached through Core's APIs and buses, optional tags (`"required": false`) and their public APIs behind
  `isModLoaded` plus a `compat/*` façade guarded against `LinkageError`.
- **Server-authoritative everything.** Track, trains, power, materials and ownership resolve on the server. Never use
  nearest-player lookups for ownership or recipients. Every client-to-server payload is validated against the sender and
  rate-limited.
- **Shared content goes in Core.** Anything another Nero mod could use (ores, tools, generic parts) belongs in Neroland
  Core, with its own model rather than a vanilla one.
- **English only for new text**, and every string lives in the lang file. No datagen: JSON is hand-authored or
  produced by Python tools in `tools/`.

## Conventions

- **Core floor is derived, never hardcoded.** `nerolandcore_version_range: "[${nerolandcoreVersion},2.0)"` in
  the NeoForge and Forge builds, `">=${nerolandcore_version} <2.0.0"` in `fabric.mod.json`. Pin
  `nerolandcore_version` to a tagged Core release.
- **Every `SavedData` goes through Core's `SavedDataRecovery`.** A corrupt `.dat` must never become a repeating
  crash. Use Core's guard, never a local copy.
- **Player data routes through Core's `PlayerDataErasure`** (POPIA/GDPR): minimise it, set retention limits,
  support export, erasure and opt-out.
- **Own network channel `nerocoasters:main`** (`network/CoasterNetwork`); never add to Core's network registry.
- **Platform seam.** Loader facts come from `Services.PLATFORM`, resolved during init and never lazily on a tick
  path.
- **Numbered init.** `NeroCoastersCommon.init()` runs fixed, numbered steps; new work fills the reserved slot.
- **One `MenuOpener` for every GUI.** Never call `Player#openMenu` directly.
- **On-screen notices go through Core's shared HUD notification stack** (`NeroNotifications`).
- **Block-entity renderers cull by distance and frustum** and never return a blanket `true` from `shouldRender`.
- **Item highlight tags** (`neroland:highlight/*`) on every item.
- **Gallery.** The operator-only `/nerocoasters gallery` (`build`, `clear`) builds a show ride with a small park, the rows beside it and plans one for the cart; update it in the
  same change as every later block, item or ride feature.
- **Config through Core's `ConfigSchema`** (`config/nerocoasters.properties`).
- **Opt-out Sentry telemetry** with no personal data. The DSN is a compile-time constant in
  `NeroCoastersTelemetry`; it is the NeroCoasters project (EU ingest). Keep the placeholder guard so a fork that
  blanks the DSN stays silent.
- **`publish.yml` rules.** Direct-curl CurseForge upload with `max-parallel: 1` and the 4-attempt 5xx retry
  loop. The CurseForge project id is the `CURSEFORGE_PROJECT_ID` secret (not created yet). No automatic
  dependency-update workflow.
- **Own creative tab** (`registry/ModCreativeTab`, id `nerocoasters`, title `itemGroup.nerocoasters`). Never add
  items to Core's tab.
- **Never commit, tag or push.** Leave version control to the owner.
- **The wiki is public.** Everything under `wiki/` is published as is; keep private planning material out of it
  and out of the repository. `wiki.yml` runs a guard that fails on such references.
- **`CLAUDE.md` and `AGENTS.md` stay byte-identical.** Update `wiki/`, `CHANGELOG.md` and `PRIVACY.md` in the
  same change as the feature.

## Translation workflow

English is the source language for new and changed text. Community translations are intended to be contributed through Weblate; other-language translations are not required when implementing a feature. Preserve existing translations. This supersedes older instructions that require translating every change.
