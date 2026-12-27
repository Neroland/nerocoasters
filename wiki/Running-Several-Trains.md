# Running several trains

One ride can have up to eight trains. While one is loading, the others are out on the track, and nobody waits long.

![Three trains on one ride](images/several-trains.jpg)

## Blocks

Trains never touch, because a ride is split into **blocks** and each block holds one train. A block ends where a train can wait:

- a station
- a lift, by chain or by cable
- a Block Brake or a Holding Brake
- a drop track, a turntable or a transfer track

A train only leaves such a place when the next one is free. If it is not, the train waits, and goes on by itself as soon as it can.

One block always has to stay empty, or no train could move. So a ride can have **one train fewer than it has blocks**: a station,
a lift and two Block Brakes are four blocks, which is room for three trains.

## Add a train

- **In the Ride Designer:** set the number of trains in the Ride tab. The list of materials counts the cars of all of them.
- **On a finished ride:** open the [Control Desk](Control-Desk.md#trains) and press **+** beside the trains. It takes as many cars
  from your inventory as one train has. In creative mode they are free.

All the trains of a ride are the same length. Using a car on the station adds one to every train, so bring one for each.

**-** takes a train off and gives you its cars. The last one stays.

## Where to put Block Brakes

- Every part between two waiting places should take about the same time. Then the trains hardly ever wait.
- The brake has to be longer than the train.
- The train starts from nothing after it waited. Let the track run down behind a Block Brake, or put a Booster there.
- One just before the station is the most useful of all: a train can come in and wait while the one ahead is still loading.

A place where a train could not get going again does not count as a block.

## Put a train away

On a quiet day, store a train on a [transfer track](Moving-Track.md#transfer-track). Press **Store** on the Control Desk; the next
empty train that comes past stops there and is moved aside. **Bring back** puts it on the ride again. A stored train is still there after
the world is closed.

## When something goes wrong

- The emergency stop holds every train.
- Without power, every train stops at the next place that can hold it.
- A broken block closes the ride for all of them.
- When you rebuild a ride with fewer blocks, the trains that no longer fit come back as items.

## For servers

Two settings in `config/nerocoasters.properties` set how much one ride may have: `mostTrains` and `mostCars`, both 8 unless you
change them.
