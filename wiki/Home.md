# NeroCoasters

![A lime steel coaster with a train in its loop](https://raw.githubusercontent.com/Neroland/nerocoasters/main/art/logo/nerocoasters_logo_400.png)

NeroCoasters is the roller coaster mod of the Neroland mod family, built on Neroland Core.

**Current version: 0.3.0-beta.1.** Pick one of eight kinds of coaster, plan it in the Ride Designer, test it with a ghost train, and let the Builder Cart
build it from your materials. Then give it power and take the front seat.

![A train of lime cars leaving the station](images/first-ride-train.jpg)

## Pages

- [Your first ride](Your-First-Ride.md): step by step from crafting to riding.
- [Ride Designer](Ride-Designer.md): plan a ride, test it and see what it costs.
- [Coaster families](Coaster-Families.md): the eight kinds of track and train, their recipes and paint.
- [Ride elements](Ride-Elements.md): every part, from the lift hill to the cobra roll.
- [Builder Cart](Builder-Cart.md): building block by block, and repairs.
- [Track and nodes](Track-and-Nodes.md): laying track by hand, node settings, loops, breaking and repairing.
- [Trains and power](Trains-and-Power.md): cars, how a train leaves, the Power Inlet and the Ride Generator.
- [Moving track](Moving-Track.md): launches, cable lifts, drop tracks, turntables, transfer tracks and spurs.
- [Running several trains](Running-Several-Trains.md): blocks, and up to eight trains on one ride.
- [Control Desk](Control-Desk.md): sending trains, storing them, the emergency stop and redstone.
- [Demo world](Demo-World.md): a small ride of every kind, moving track and a big one with a loop.
- [Commands](Commands.md): the privacy export and the gallery rides.

## Requirements

- Minecraft 1.20 to 26.4.1 on NeoForge (1.20.2 and later), Forge (all but 1.20.5) or Fabric with Fabric API.
- Neroland Core 1.39.0 or later.

## Configuration

`config/nerocoasters.properties` holds the settings:

| Setting | Default | What it does |
|---------|---------|--------------|
| `telemetryEnabled` | `true` | Allows anonymous crash reports. This version has nowhere to send them, so none leave your computer. |
| `builderBlocksPerSecond` | `4` | How many blocks a Builder Cart lays in a second, from 1 to 40. The server decides. |
| `mostTrains` | `8` | The most trains one ride may have, from 1 to 8. The server decides. |
| `mostCars` | `8` | The most cars one train may have, from 1 to 8. Some families allow fewer. The server decides. |

## Privacy

NeroCoasters keeps one thing about players: who owns each ride. It never records who rode. See the
[privacy notice](https://github.com/Neroland/nerocoasters/blob/main/PRIVACY.md).
