# Changelog

All notable changes to NeroCoasters are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.0.2-alpha.1] - 2026-12-27

### Added

- **Track Nodes and the Track Wrench.** Place nodes and join them with the wrench: smooth steel track runs through
  them, up to 64 blocks between two nodes and 4,000 blocks in a ride. Join the last node to the first to close the
  circuit.
- **Steel Track.** One for each block of track; four iron ingots make sixteen. A change to the track costs or gives
  back only the difference.
- **Node settings.** A stretch can be plain track, a station, a chain lift or brakes. A node can be steered by
  heading, pitch and lean, far enough for loops, and the ride leans into its curves by itself.
- **Steel Cars.** Use one on a station to add a car, up to eight to a train. A car seats four, and the lap bars stay
  down until the train is back.
- **Three ways to send a train:** with riders, by hand or non-stop.
- **Power Inlet and Ride Generator.** A ride runs on Neroland energy from an inlet within 16 blocks of its station.
  The generator burns furnace fuel. Without power the lift, the brakes and the station hold the train.
- **Control Desk.** Sends the train, opens and closes the ride, takes a car off, has an emergency stop, and sends the
  train on a redstone signal. It shows the train's speed and what the test lap measured: length, time, top speed and
  hardest force.
- **Repairs.** A broken block of track closes the ride until it is mended with Steel Track.
- `/nerocoasters gallery` and `gallery clear`: a finished show ride for operators in creative mode.
- **An exhibit in the Nero Mods Demo world** (Minecraft 26.3 and newer): a steel coaster with a lift hill and a loop,
  its machines and signs that explain them.
- `/nerocoasters privacy export`: everything the mod keeps about you.
- Recipes for every item, with recipe book unlocks, and wiki pages for the first ride.

### Changed

- Requires Neroland Core 1.39.0.

### Privacy

- The ride store keeps the game UUID of each ride's owner and the ride's name until the ride is removed or the
  player's data is erased. Who rode is never recorded.

## [0.0.1-alpha.1] - 2026-12-27

### Added

- The first version of NeroCoasters: a mod that loads on Minecraft 1.20 to 26.4.1 for NeoForge, Forge and Fabric, with
  its creative tab, logo and settings file. It adds no blocks or items yet.
- Requires Neroland Core 1.38.1.
