# Track and nodes

A ride is a row of **Track Nodes** with track running through them in one smooth curve. You never place the track
itself: you place nodes, join them with the **Track Wrench**, and the game draws the track and fills the blocks it
passes through.

This page is about building by hand. The [Ride Designer](Ride-Designer.md) puts a ride together from ready-made parts and
uses the same Track Nodes, so you can start in one and carry on in the other.

![A Track Node](images/first-ride-track-node.png) ![A Track Node with track through it](images/first-ride-track-node-linked.png)

## Laying track

- Use the wrench on a node, then on the node the track should run to. Using it on the same node again lets go.
- Two joined nodes can be at most 64 blocks apart, and a whole ride at most 4,000 blocks long.
- Track can only be joined at the two ends of a ride. To close the circuit, join the last node to the first; a circuit
  needs at least three nodes.
- Each block of track costs one **Steel Track** from your inventory, or one Timber, Alloy or Starsteel Track. What you
  hold decides, and it decides which [family](Coaster-Families.md) the ride can be. One ride uses one kind of track. When a change makes the track longer or shorter,
  you pay or get back only the difference. In creative mode track is free.
- The blocks the track passes through must be free, and you must be allowed to build there. If something is in the
  way, the game tells you where.

![Steel Track](images/first-ride-steel-track.png) ![Timber Track](images/timber-track.png) ![Alloy Track](images/alloy-track.png) ![Starsteel Track](images/starsteel-track.png)

## Node settings

Use a node with an empty hand to open its settings. Only the ride's owner and server operators can change them.

### Section

The section is what the track from this node to the next one does:

| Section | What it does |
|---------|--------------|
| Track | Plain track. The train rolls freely. |
| Station | The train stops here and riders get in and out. It must be straight. |
| Chain Lift | Pulls the train up at a steady speed. It must be straight. |
| Brakes | Slows the train down. |
| Cable Lift | Pulls the train up fast. It must be straight. |
| Magnetic Launch | Throws the train forward. |
| Booster | Rolls a slow train on. |
| Block Brake | Holds a train while another one is ahead. |
| Holding Brake | Stops every train for a few seconds. |
| Drop Track | Falls with the train on it. |
| Turntable | Turns with the train on it. |
| Transfer Track | Takes trains off the ride and puts them back. |
| Spur | The end of a dead end. The train leaves it backwards. |

Click the section's name to choose. Some have a number too, such as the speed of a Magnetic Launch or the depth of a Drop Track.
[Moving track](Moving-Track.md) explains them all.

Without power lifts, brakes and the station all hold the train where it is.

### Steering

A node normally lets the track find its own way through. Switch **Steer** on to set the way yourself:

- **Turn** turns the track left and right.
- **Slope** points it up or down. Past 90 degrees the track is upside down.
- **Lean** tilts the track to the side. Left alone, the ride leans into every curve by itself so riders are pressed
  into their seats and not to the side.

![The settings of a Track Node](images/first-ride-node-screen.jpg)

Each angle moves in steps of 1, 5 or 15 degrees.

A loop is five steered nodes in a circle with a slope of 0, 90, 180, 270 and 360 degrees. Set each node a little to the
side of the one before it, so the track passes beside itself at the bottom.

![A loop in the demo world](images/demo-loop.jpg)

### Reverse

**Reverse ride** turns the whole ride around, so the train runs the other way.

## Breaking and repairing

- Breaking a Track Node removes the track on both sides of it and drops the track that was in it. On a ride with a
  Ride Designer the track stays, and the node only has to be put back.
- A broken block of track closes the ride: the train is held and the status is "The track is broken". The broken
  block drops its item.
- To repair, use the ride's own kind of track within 6 blocks of the gap. Each use mends the nearest broken block and
  takes one. A missing node takes a Track Node, and a missing support a Steel Support or, on wooden track, a Timber
  Support. Neroland Core's Field Repair Kit mends
  any of them.
- A docked [Builder Cart](Builder-Cart.md#repairs) can do the repairs for you.
- Track cannot be changed while riders are out on the ride.

## Who may change a ride

The player who laid the first track owns the ride. The owner and server operators may change it. A ride without an
owner can be changed by anyone who may build there.

Other players cannot break its nodes, track, supports, Ride Designer or base. Explosions still can, so keep creepers
away.
