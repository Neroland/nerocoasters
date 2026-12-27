# Your first ride

This page takes you from an iron mine to sitting in your own coaster. You need iron, sticks, redstone, a little
copper, some wool and a furnace.

![A finished first ride](images/first-ride-overview.jpg)

## 1. Craft the parts

| Item | Recipe (3 by 3 grid, row by row) | Makes |
|------|----------------------------------|-------|
| Steel Track | iron, empty, iron / stick, stick, stick / iron, empty, iron | 16 |
| Track Node | empty, iron, empty / iron, redstone, iron / empty, iron, empty | 4 |
| Track Wrench | iron, empty, iron / empty, iron, empty / empty, stick, empty | 1 |
| Steel Car | iron, wool, iron / iron, iron, iron / iron nugget, empty, iron nugget | 1 |
| Power Inlet | iron, copper, iron / copper, redstone block, copper / iron, copper, iron | 1 |
| Ride Generator | iron, iron, iron / iron, furnace, iron / copper, redstone, copper | 1 |
| Control Desk | lever, glass pane, stone button / iron, redstone, iron / iron, empty, iron | 1 |

One Steel Track is one block of track, and four iron ingots make sixteen. A first ride of about 300 blocks costs
about 75 iron ingots for the track.

All recipes show up in the recipe book once you hold an iron ingot or a Steel Track.

## 2. Mark out the ride with Track Nodes

![A Track Node](images/first-ride-track-node.png)

Place Track Nodes where the track should go: the track runs through every node in a smooth curve. Two nodes that
follow each other can be at most 64 blocks apart. Start simple:

1. Two nodes in a straight, level line on the ground. This will be the station.
2. A node a little further on, then one high up: this is the hill the train is pulled up.
3. A few more nodes for the drop and a turn or two back to the first node.

## 3. Lay the track

![The Track Wrench](images/first-ride-track-wrench.png)

1. Hold the Track Wrench and use it on the first node, then on the next. Track is laid between them and the Steel
   Track it takes is removed from your inventory.
2. Carry on from the end of the track to the next node, all the way round.
3. Use the wrench on the last node and then on the first one to close the circuit. The game tells you
   "Circuit closed."

If you run out, the game tells you how much more Steel Track you need.

## 4. Set the station and the lift

Use a Track Node with an empty hand to open its settings. Each node decides what the track that leaves it is:

1. On the first node of your straight, level stretch pick **Station**.
2. On the node at the foot of the hill pick **Chain Lift**. The lift pulls the train up to the next node.

![The settings of a Track Node](images/first-ride-node-screen.jpg)

A station and a lift have to be straight. See [Track and nodes](Track-and-Nodes.md) for everything else a node can do.

## 5. Power it

1. Place a **Power Inlet** within 16 blocks of the station's node.
2. Place a **Ride Generator** right beside the inlet and put furnace fuel in it, for example coal.

Any other source of Neroland energy can feed the inlet too. See [Trains and power](Trains-and-Power.md).

## 6. Add a car and ride

1. Use a **Steel Car** on the station's Track Node. Use more to make the train longer, as long as the station is long
   enough.
2. Place a **Control Desk** within 16 blocks of the station if you want to send the train yourself or stop it in an
   emergency. See [Control Desk](Control-Desk.md).
3. Use the car to sit in it. A car seats four. Soon after the first rider sits down the bars lock and the train
   leaves.

![The view from the front seat at the top of the lift](images/first-ride-front-seat.jpg)

You look along the track when you sit down, and you can look around freely during the ride. The bars stay down until the train is back in the station.

## If the ride does not start

The ride tells you what it is missing:

| Message | What to do |
|---------|------------|
| The track is not a closed circuit yet | Join the last node to the first with the wrench. |
| It needs a station | Set a straight, level stretch to Station. |
| It needs a car | Use a Steel Car on the station's node. |
| The train would stop half way | Make the lift higher, or the hills after it lower. |
| The track is broken | Use Steel Track near the gap to repair it. |
| Closed | Open the ride on the Control Desk. |
| No power | Fuel the generator, or bring energy to the Power Inlet. |
