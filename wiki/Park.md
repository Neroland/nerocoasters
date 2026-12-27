# Park

![A small park beside a coaster](images/park-overview.jpg)

A coaster is more fun with a park around it. Gates and ropes lead your guests to the train, a sign tells them what they
are in for, lights and flames go off as the train passes, and a camera catches their faces.

## The blocks

| | Block | What it is for |
|-|-------|----------------|
| ![Entrance Gate](images/entrance-gate.png) | Entrance Gate | A turnstile that sells the ticket and lets a guest through. See [Gates and tickets](Gates-and-Tickets.md). |
| ![Exit Gate](images/exit-gate.png) | Exit Gate | Lets riders out, and nobody in. |
| ![Queue Fence](images/queue-fence.png) | Queue Fence | Posts and ropes for the waiting line. |
| ![Ride Sign](images/ride-sign.png) | Ride Sign | The ride's name, ratings, price and wait. |
| ![Track Sensor](images/track-sensor.png) | Track Sensor | A redstone signal while a train passes. See [Sensors and effects](Sensors-and-Effects.md). |
| ![Fog Jet](images/fog-jet.png) | Fog Jet, Flame Jet, Confetti Cannon, Show Light and Ride Speaker | The show, started by redstone. |
| ![Ride Camera](images/ride-camera.png) | Ride Camera | Takes a picture of every rider. See [On-ride photos](On-Ride-Photos.md). |
| ![Photo Booth](images/photo-booth.png) | Photo Booth | Where riders pick their pictures up. |

There is more to ride than coasters, too: see [Flat rides](Flat-Rides.md).

You don't have to connect anything. Every one of them serves the ride nearest to it, up to 32 blocks away. The Track
Sensor and the Ride Camera look for the nearest track instead, up to 6 blocks away.

## A good first park

1. Build a ride. [Your first ride](Your-First-Ride.md) shows how.
2. Put an **Entrance Gate** and an **Exit Gate** beside the station. You walk up to the front of both; the back looks at
   the ride. Close the gaps with a wall or with **Queue Fence**.
3. Lay a line of Queue Fence in front of the entrance.
4. Stand a **Ride Sign** at the start of the line.
5. Put a **Track Sensor** beside the first drop, a few **effects** next to it, and join them with redstone.
6. Put a **Ride Camera** at the steepest place, looking at the track, and a **Photo Booth** beside the exit.
7. On the Control Desk, open the **Park** tab. Name the ride, set a price and let your friends help run the ride. See
   [Control Desk](Control-Desk.md#the-park-tab).

## The Ride Sign

![A Ride Sign](images/park-sign.jpg)

The sign shows the ride's name, its kind, its excitement, intensity and nausea from 0 to 10, the price and how long the
wait is. It also says when the ride is closed or broken. It keeps itself up to date, and shows its text on the front.

## Guests who are not players

![Villagers on a coaster](images/park-villagers.jpg)

Villagers and small animals can ride too.

- **By lead.** Lead an animal to the train and use a car. It gets in.
- **By themselves.** Switch on "Mobs may ride" in the desk's Park tab. Villagers and wandering traders within
  12 blocks then walk to a train that is boarding and has free seats. Small animals get in when they are pushed against a
  car.

They get off by themselves after a round, and don't get on again for a minute. They pay nothing. They take a seat, but
are not counted as guests.

Pigs, sheep, chickens, cows, mooshrooms, goats, wolves, cats, ocelots, foxes, rabbits, frogs and armadillos fit in a car.
Pack makers can change both lists with the entity type tags `nerocoasters:guests` and `nerocoasters:passengers`; a mob has
to be at most one block wide and two high.

## Recipes

| Item | Recipe (3 by 3 grid, row by row) | Makes |
|------|----------------------------------|-------|
| Entrance Gate | gold nugget, redstone, gold nugget / iron, iron bars, iron / iron, empty, iron | 1 |
| Exit Gate | iron nugget, redstone, iron nugget / iron, iron bars, iron / iron, empty, iron | 1 |
| Queue Fence | iron, string, iron / iron, empty, iron | 8 |
| Ride Sign | iron, glowstone dust, iron / iron, redstone, iron / iron nugget, empty, iron nugget | 1 |

The recipes of the other blocks are on their own pages.
