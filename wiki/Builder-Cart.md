# Builder Cart

![A Builder Cart](images/builder-cart.png)

The Builder Cart builds what you planned in the [Ride Designer](Ride-Designer.md), one block at a time, and keeps the ride
in repair.

![A Builder Cart laying track](images/builder-cart-building.jpg)

## Build a ride

1. Plan a ride in the Ride Designer.
2. Use the Builder Cart on the ride's station, or on the designer. It docks there.
3. Put Track Nodes, track and supports of the ride's [family](Coaster-Families.md) into the designer or into containers that touch it.
4. Press **Build**.

The cart starts at the station and drives along the track. At each spot it puts up the supports first and then the track.
It takes each block from stock as it lays it, so you can start with half the materials and bring the rest later.

The cart lays 4 blocks a second. Servers can change that with `builderBlocksPerSecond`, from 1 to 40.

When the last block is laid, fireworks go up along the ride.

![Fireworks over a finished ride](images/builder-cart-fireworks.jpg)

## Build a flat ride

A [flat ride](Flat-Rides.md) has no designer. Use the cart on the ride's base, put Steel Supports into the base and press **Build** there. The
cart sets the frame, and the wheel, seats or canopy appear when it is whole. Repairs work the same way: switch them on at the base.

## When it waits

| It waits because | What to do |
|------------------|------------|
| A material is missing | Put it into the designer. The screen says what it needs. |
| Something is in the way | Clear the place. |
| That part of the world is not loaded | Go closer. The cart keeps its place. |

It carries on by itself as soon as it can, also after the server restarts.

**Stop** ends the build and keeps what is standing. Press Build to go on.

## Creative mode

In creative mode building costs nothing, and **Finish now** lays every block that is loaded at once.

A block that somebody breaks while the cart is still building costs material again. The cart lays the rest first and then
waits for it.

## Repairs

A missing block of track, a Track Node or a support closes the ride at once. Riders are kept in their seats and the train
is held until everything is whole again.

There are two ways to mend it:

- **By hand.** Use the missing item near the gap: the ride's own track, a Track Node for a node, a Steel or Timber
  Support for a support. Neroland Core's Field Repair Kit mends any of them.
- **By itself.** Leave the Builder Cart docked and switch **Auto Repair** on in the Ride Designer. The cart drives to each
  break and mends it from the materials in stock. If the ride was open, an empty train makes a test lap and then the ride
  opens again.

Keep some track, Track Nodes and supports in the designer so the cart has something to work with.

![A Builder Cart repairing a gap](images/builder-cart-repair.jpg)

On a ride with a Ride Designer a broken Track Node is a repair like any other. On a ride without one, breaking a node still
removes the track on both sides of it.

## Take it back

Press **Take cart** in the Ride Designer to get the Builder Cart back.

## Recipe

Iron ingot, iron ingot, piston / chest, redstone, iron ingot / iron nugget, empty, iron nugget.
