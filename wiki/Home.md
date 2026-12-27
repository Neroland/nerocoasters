# NeroCoasters

![A lime steel coaster with a train in its loop](https://raw.githubusercontent.com/Neroland/nerocoasters/main/art/logo/nerocoasters_logo_400.png)

NeroCoasters is the roller coaster mod of the Neroland mod family, built on Neroland Core.

**Current version: 0.6.0-beta.1.** Pick one of eight kinds of coaster, plan it in the Ride Designer, test it with a ghost train, and let the Builder Cart
build it from your materials. Give it power, take the front seat, and open a park around it with a Sky Wheel, a Drop Tower and more.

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
- [Flat rides](Flat-Rides.md): the Carousel, the Sky Wheel, the Star Flyer and the Drop Tower.
- [Park](Park.md): signs, gates, a waiting line and a show around your ride, and villagers who ride along.
- [Gates and tickets](Gates-and-Tickets.md): letting guests in and out, and selling tickets.
- [Sensors and effects](Sensors-and-Effects.md): fog, flames, confetti, lights and music as the train passes.
- [On-ride photos](On-Ride-Photos.md): the Ride Camera and the Photo Booth.
- [Riding](Riding.md): what you see on a ride, arms up, and settings for sensitive stomachs.
- [Blueprints and share codes](Blueprints-and-Share-Codes.md): keep a ride, build it again or give it to a friend.
- [Other Nero mods](Other-Nero-Mods.md): other planets' gravity, credits, your own music, light shows, maps, a colony Fairground, quests and trophies.
- [Demo world](Demo-World.md): a small ride of every kind, moving track, a Sky Wheel, a Carousel and a big coaster with a loop and a small park.
- [Commands](Commands.md): the privacy export and the gallery rides.

## Requirements

- Minecraft 1.20 to 26.4.1 on NeoForge (1.20.2 and later), Forge (all but 1.20.5) or Fabric with Fabric API.
- Neroland Core 1.39.0 or later.

## Configuration

`config/nerocoasters.properties` holds the settings:

| Setting | Default | What it does |
|---------|---------|--------------|
| `telemetryEnabled` | `true` | Allows anonymous crash reports, with no personal data. Set it to `false` to turn them off. |
| `builderBlocksPerSecond` | `4` | How many blocks a Builder Cart lays in a second, from 1 to 40. The server decides. |
| `mostTrains` | `8` | The most trains one ride may have, from 1 to 8. The server decides. |
| `mostCars` | `8` | The most cars one train may have, from 1 to 8. Some families allow fewer. The server decides. |
| `ticketsEnabled` | `true` | Whether rides and photos can cost credits. The server decides. |
| `maxTicketPrice` | `1000` | The highest price of a ticket or a photo, up to 10,000 credits. The server decides. |
| `mobRiders` | `true` | Whether villagers and small animals can ride. The server decides. |
| `linkModuleEnabled` | `true` | Whether the [companion app](Other-Nero-Mods.md#the-companion-app) may show players their own rides. The server decides. |

What you see on a ride is set on your own computer. See [Riding](Riding.md#comfort).

## Privacy

NeroCoasters keeps who owns each ride and who helps run it. It never records who rode. See the
[privacy notice](https://github.com/Neroland/nerocoasters/blob/main/PRIVACY.md).
