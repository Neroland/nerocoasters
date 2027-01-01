# Changelog

All notable changes to NeroCoasters are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.3.0] - 2027-01-01

Requires Neroland Core 1.42.0 or newer.

### Added

- A company can run your ride: on the Control Desk's Park tab the owner chooses whether guests pay them or one of their companies, for
  tickets and for photos. This needs a mod with player companies, such as NeroEconomy.

### Changed

- The server and its players need the same version of NeroCoasters from this release on.
- Built against newer NeoForge versions for Minecraft 26.3 and 26.4.1.

## [1.2.0] - 2027-01-01

Requires Neroland Core 1.42.0 or newer.

### Added

- Finished rides, and coaster rides that go upside down, count towards NeroTrophies' Trophy Seasons: two season challenges.

### Changed

- Built against Neroland Core 1.42.0 and Nerospace 2.25.3.

### Fixed

- Errors that only follow from another mod's failed start are no longer sent as crash reports.
- For contributors: `tools/launch.py`, which the Run, Debug and Server tasks use, also starts on Python 3.8.

## [1.1.1] - 2026-12-30

Requires Neroland Core 1.41.0 or newer.

### Fixed

- Forge: a hopper or pipe under a Ride Generator no longer pulls out its fuel. It takes only empty buckets, as on Fabric
  and NeoForge.

### Changed

- Built against Neroland Core 1.41.0, Nerospace 2.25.0, and newer Forge versions for Minecraft 1.21.1, 1.21.11, 26.1.2, 26.2,
  26.3 and 26.4.1 and NeoForge for 1.21.1.

## [1.1.0] - 2026-12-28

Requires Neroland Core 1.39.2 or newer.

### Changed

- **Block textures have new shading.** Blocks are a little brighter, most of all in the middle tones. Every block keeps its
  own colours. The screen of the Control Desk is unchanged, and so are items, and the track, supports, trains and moving parts a ride draws itself.
- For contributors: block textures are finished by `tools/neroland_style.py` (`--check`), which `tools/gen_textures.py` uses as it
  writes them.

## [1.0.0] - 2026-12-27

The first release of NeroCoasters, for Minecraft 1.20 to 26.4.1 on NeoForge, Forge and Fabric. It needs Neroland Core 1.39.0 or
newer. Links with the other Nero mods are optional.

### Track, trains and power

- **Track Nodes and the Track Wrench.** Place nodes and join them with the wrench: smooth steel track runs through
  them, up to 64 blocks between two nodes and 4,000 blocks in a ride. Join the last node to the first to close the
  circuit.
- **Steel Track.** One for each block of track; four iron ingots make sixteen. A change to the track costs or gives
  back only the difference.
- **Node settings.** A stretch can be plain track, a station, a chain lift or brakes. A node can be steered by
  heading, pitch and lean, far enough for loops, and the ride leans into its curves by itself.
- **Steel Cars.** Use one on a station to add a car, up to eight to a train. A car seats four, and the lap bars stay
  down until the train is back.
- **Easy to get on.** At a station your screen shows what to press, what a seat costs and when the ride starts, and green
  arrows point at the free seats. Use a car, or the track of the station, to sit down. When the ride does not run it says
  why. The setting Boarding help turns this off.
- **Solid rides.** Track, supports and standing trains are solid, and a moving train pushes players and mobs aside.
- **Three ways to send a train:** with riders, by hand or non-stop.
- **Power Inlet and Ride Generator.** A ride runs on Neroland energy from an inlet within 16 blocks of its station.
  The generator burns furnace fuel. Without power the lift, the brakes and the station hold the train.
- **Control Desk.** Sends the train, opens and closes the ride, takes a car off, has an emergency stop, and sends the
  train on a redstone signal. It shows the train's speed and what the test lap measured: length, time, top speed and
  hardest force.
- **Your ride is safe from other players.** Only the owner, and server operators, can break its nodes, track and supports, its Ride
  Designer and the base of a flat ride.
- **Repairs.** A broken block of track closes the ride until it is mended with Steel Track.

### The Ride Designer and the Builder Cart

- **The Ride Designer.** Plan a ride from ready-made parts and see it in the world as a see-through ghost, and small on
  the designer's table. Your ride stays as it is until you build the plan. Every change can be undone and done again, up
  to 64 steps back.
- **Eighteen parts** to put a ride together: station, lift hill, drop, straight, turn, overbank, airtime hill, top hat,
  helix, loop, corkscrew, zero-g roll, heartline roll, Immelmann, dive loop, cobra roll, brakes and a way home that closes
  the circuit. Each has a size, and Fit picks the one that suits the train's speed.
- **Ready-made rides** to start from: First Flight, Loop and Screw, and Sky Serpent.
- **Test runs.** A ghost train goes round the plan. The rails show what riders feel, from floating to heavy, and the
  designer names what is wrong and where.
- **Ratings** for excitement, intensity and nausea.
- **The Builder Cart.** Dock it at a station and it builds the plan block by block from the materials in the designer or in
  containers beside it. When something is missing or in the way it says so, waits and carries on by itself. In creative
  mode building is free and can be finished at once.
- **Fireworks** along the ride when it is finished.
- **Steel Supports.** The designer places them under the track; they also work as pillars in your own buildings.
- **Auto Repair.** A docked Builder Cart drives to each break and mends it from stock. A ride that was open opens again
  after an empty test lap.
- A server setting for the Builder Cart's pace: `builderBlocksPerSecond` (default 4, from 1 to 40).
- **Mend it by hand.** Use the matching item on a broken Track Node or support, or Neroland Core's Field Repair Kit on any part.

### Eight kinds of coaster

- **Eight kinds of coaster.** Steel, Mine Train, Timber, Spinner, Inverted, Wing, Single Rail and Mag, each with its own
  track, supports, train, sound and limits. None of them is locked.
- **New track.** Timber Track from planks and iron nuggets, Alloy Track with Nero Alloy and Starsteel Track with Starsteel.
- **Seven more cars:** Mine Train Car, Timber Car, Spinner Car, Inverted Car, Wing Car, Single Rail Car and Mag Car. The car you
  put on a ride decides its family, and it has to match the track.
- **Timber Supports** hold up wooden track in a lattice of trestles, and look good under your own bridges.
- **Trains that hang.** On an Inverted coaster riders sit under the track, and the supports stand beside it and reach over.
- **Tubs that turn.** A Spinner's tubs swing round in the curves, with two riders looking back.
- **Paint.** The track, the supports and the cars can each have one of 16 colours, in the Ride Designer or on the Control Desk
  of a finished ride. Paint is free.
- **The family in the Ride Designer.** Pick it, change it later, and see what it cannot do. Every family has a ready-made ride.

### Launches, moving track and several trains

- **Track that drives a train.** Launches, fast cable lifts and boosters.
- **Track that moves.** A drop track falls with the train on it, a turntable turns it, and a transfer track takes a train off the ride and
  puts it back.
- **Spurs.** A dead end with a switch: the train runs in, and goes on backwards.
- **Several trains.** Up to eight on one ride. Block brakes keep them apart, and each goes on by itself when the track ahead is free.
- **Holding brakes** that stop a train for a few seconds, just before the drop.
- **Nine more parts** in the Ride Designer, and the same choices on every Track Node, with a number for speed, time, depth or angle.
- **Trains on the Control Desk.** Add one, take one off, store one, bring it back, and see where each of them is.
- **Five more ready-made rides:** Rebound, Rush Hour, Trapdoor, Crazy Corners and Night Shift.
- Sounds for launches, cables, boosters, block brakes and moving track.
- Server settings for the most trains on a ride and the most cars in a train: `mostTrains` and `mostCars` (both 8).

### The park

- **Gates and queues.** An Entrance Gate with a turnstile, an Exit Gate that opens for whoever comes from the ride, and Queue Fence
  with ropes that joins up by itself.
- **Tickets.** Set a price on the Control Desk. Guests see it, take a ticket and pay as the train leaves. This needs a mod that keeps
  credits; without one every ride is free.
- **Ride Signs** with the name, ratings, price and wait of a ride.
- **Two more ways to send a train:** on a timer, or when it is full.
- **Operators.** Let up to 16 friends run your ride. They can't change its track.
- **Villagers and animals ride too.** Lead them to the train, or let them come by themselves.
- **Track Sensors** that give a redstone signal as a train passes, and its speed through a comparator.
- **A show around the ride:** Fog Jets, Flame Jets, Confetti Cannons, Show Lights in 16 colours and Ride Speakers with eight tunes.
- **On-ride photos.** A Ride Camera takes a picture of every rider, and a Photo Booth hands it out.
- **A ride panel** with speed, G-force, height and airtime, and arms that go up while you hold Space.
- **Comfort settings:** a level horizon, a softer roll, no wider view at speed and reduced effects.
- **Ride Blueprints and share codes** to keep a ride, build it again or give it to a friend.
- `/nerocoasters-client settings` opens your own ride settings.
- Server settings `ticketsEnabled`, `maxTicketPrice` and `mobRiders`.

### Flat rides

- **Flat rides.** Four rides that need no track, each in three sizes: a Carousel, a Sky Wheel with cabins for four, a Star Flyer
  with chairs on chains, and a Drop Tower.
- **One block to start with.** Place the base, pick a size, fill it with Steel Supports, and a Builder Cart puts the ride up.
- **Part of the park.** Gates, tickets, Ride Signs, the Control Desk, operators, villagers and animals work with them as with a coaster.
- **Safe without power.** A ride that runs dry slows down and holds everybody in their seats, and a falling carriage is always caught.
- An organ tune for the Carousel, and sounds for the motors, the drop and the magnets.

### With the other Nero mods

- **Coasters on other planets.** With Nerospace, a ride uses the gravity of the world it stands in, and the Ride Designer tests a plan with it.
- **Music on board.** Pick one of eight tunes for a ride on the Control Desk's Music tab, or copy your own song from a NeroNotes Custom Disk.
- **Your own song on a Ride Speaker.** Use a Custom Disk on it.
- **Photos can cost credits.** Set a price on the Park tab. The desk also shows what a ride has taken in.
- **Rides on the map.** With NeroMaps, you see your own rides everywhere and other rides within 128 blocks, with their track, ratings, price and wait.
- **Your rides in the companion app.** See how they are doing, open and close them, and hear when one breaks down.
- **A Fairground for NeroColonies,** in three levels, that lifts a colony's morale.
- **A chapter of 17 quests** for NeroQuests, Park Life, and **ten trophies** for NeroTrophies.
- **Track Sensors with a chosen strength.** Set a signal from 1 to 15, so that every sensor can start its own scene on a NeroDecor Chroma Hub.
- A setting for how loud you hear the music on board, and the server setting `linkModuleEnabled`.

### Also in this release

- **Quick to draw.** The parts of the track and the trains that face away from you are skipped, so a big coaster, or a park full of
  them, stays light on your computer.
- `/nerocoasters gallery` and `gallery clear`: a show park for operators in creative mode, with every coaster, the moving track, the
  park and the flat rides. It needs about 125 by 120 free blocks. `gallery build` sets a Builder Cart to work.
- An exhibit in the Nero Mods Demo world (Minecraft 26.3 and newer): a steel coaster with a loop, moving track, a small park, a Sky
  Wheel and a Carousel.
- Recipes for every item, with recipe book unlocks, and a wiki with a page for every part of the mod.

### Privacy

- A ride keeps the game UUID of its owner and of the operators the owner chooses, and its name. All of it is exported with
  `/nerocoasters privacy export`, and it goes when the ride is removed or the player's data is erased.
- Who rode is never recorded. A ride counts its runs, guests and takings, and never who they were or who paid.
- Tickets and pictures are kept in memory only, for 10 minutes. A Ride Photo carries your name only if you choose that.
- A song copied into a ride keeps its notes, not who wrote it. The map and the companion app never show who owns a ride.
- Milestones for quests and trophies are kept by Neroland Core: that you reached one, never on which ride.
- Crash reports are anonymous and hold no personal data. Turn them off with `telemetryEnabled=false` in
  `config/nerocoasters.properties`.
