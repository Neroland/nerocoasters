# Your first ride

This page takes you from an iron mine to sitting in your own coaster. The easy way is the **Ride Designer**: pick a
ready-made ride, bring the materials and watch the **Builder Cart** build it.

![A finished first ride](images/first-ride-overview.jpg)

## 1. Craft the parts

You need iron, sticks, redstone, paper, glass, a chest, a piston, a little copper, some wool and a furnace.

| Item | Recipe (3 by 3 grid, row by row) | Makes |
|------|----------------------------------|-------|
| Ride Designer | paper, glass pane, paper / iron, redstone, iron / iron, chest, iron | 1 |
| Builder Cart | iron, iron, piston / chest, redstone, iron / iron nugget, empty, iron nugget | 1 |
| Steel Track | iron, empty, iron / stick, stick, stick / iron, empty, iron | 16 |
| Track Node | empty, iron, empty / iron, redstone, iron / empty, iron, empty | 4 |
| Steel Support | iron nugget, iron, iron nugget / empty, iron, empty / iron nugget, iron, iron nugget | 16 |
| Steel Car | iron, wool, iron / iron, iron, iron / iron nugget, empty, iron nugget | 1 |
| Power Inlet | iron, copper, iron / copper, redstone block, copper / iron, copper, iron | 1 |
| Ride Generator | iron, iron, iron / iron, furnace, iron / copper, redstone, copper | 1 |
| Control Desk | lever, glass pane, stone button / iron, redstone, iron / iron, empty, iron | 1 |

This page builds a steel coaster. There are seven more kinds, some of them cheaper and some much grander: see
[Coaster families](Coaster-Families.md).

One Steel Track is one block of track, and four iron ingots make sixteen. Do not craft all of it yet: the designer tells
you how much the ride needs.

The recipes on this page show up in the recipe book once you have held an iron ingot and a Steel Track.

## 2. Plan the ride

![A Ride Designer](images/ride-designer.png)

1. Find a wide, open place and put the Ride Designer at its edge, facing you.
2. Use it and pick **First Flight**. The ride appears in the world as a ghost.
3. Walk around it. If something is in the way, clear it, or take the designer to a better place and start again.
4. Press **Test** and watch the ghost train go round.

![A planned ride as a ghost](images/ride-designer-ghost.jpg)

You can change the plan as much as you like; it costs nothing. The [Ride Designer](Ride-Designer.md) page explains
everything on its screen.

## 3. Build it

![A Builder Cart](images/builder-cart.png)

1. Look at the list of materials in the designer and put the Track Nodes, Steel Track and Steel Supports into it, or into
   a chest beside it.
2. Use the Builder Cart on the designer to dock it at the station.
3. Press **Build**. The cart drives along the track and lays it block by block.

If something runs out, the cart waits and tells you what it needs. Fireworks go up when the ride is finished. More about it:
[Builder Cart](Builder-Cart.md).

![A Builder Cart laying track](images/builder-cart-building.jpg)

## 4. Power it

1. Place a **Power Inlet** within 16 blocks of the station.
2. Place a **Ride Generator** right beside the inlet and put furnace fuel in it, for example coal.

Any other source of Neroland energy can feed the inlet too. See [Trains and power](Trains-and-Power.md).

## 5. Add a car and ride

1. Use a **Steel Car** on the station's track. Use more to make the train longer, as long as the station is long enough.
2. Place a **Control Desk** within 16 blocks of the station if you want to send the train yourself or stop it in an
   emergency. See [Control Desk](Control-Desk.md).
3. Walk up to the train: your screen shows what to press and arrows point at the free seats. Use a car to sit in it. A car seats four. Soon after the first rider sits down the bars lock and the train
   leaves.

![The view from the front seat at the top of the lift](images/first-ride-front-seat.jpg)

You look along the track when you sit down, and you can look around freely during the ride. The bars stay down until the
train is back in the station.

## Build one by hand

You can also lay every piece yourself. You need a **Track Wrench** (iron, empty, iron / empty, iron, empty / empty, stick,
empty), Track Nodes and Steel Track, and no designer.

![The Track Wrench](images/first-ride-track-wrench.png)

1. Place two Track Nodes in a straight, level line. This will be the station.
2. Place a node a little further on and one high up: this is the hill the train is pulled up. Add a few more for the drop
   and a turn or two back to the first node. Two nodes that follow each other can be at most 64 blocks apart.
3. Use the Track Wrench on the first node and then on the next, all the way round, and at last from the last node to the
   first. The game tells you "Circuit closed."
4. Use the first node with an empty hand and pick **Station**. On the node at the foot of the hill pick **Chain Lift**.
5. Power it and add a car, as above.

![The settings of a Track Node](images/first-ride-node-screen.jpg)

See [Track and nodes](Track-and-Nodes.md) for everything a node can do.

## If the ride does not start

The ride tells you what it is missing:

| Message | What to do |
|---------|------------|
| The track is not a closed circuit yet | Add Way home in the designer, or join the last node to the first with the wrench. |
| It needs a station | Set a straight, level stretch to Station. |
| It needs a car | Use a Steel Car on the station, or the car that belongs to your track. |
| The train would stop half way | Make the lift higher, or the hills after it lower. |
| The track is broken | Put the missing block back. See [repairs](Builder-Cart.md#repairs). |
| Closed | Open the ride on the Control Desk. |
| No power | Fuel the generator, or bring energy to the Power Inlet. |
