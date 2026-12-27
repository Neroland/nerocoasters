# Moving track

Some stretches of track do more than carry a train. They pull it, throw it, hold it, or move themselves with the train on
them.

![Three small rides that show every moving piece](images/moving-track.jpg)

There are two ways to get one:

- In the [Ride Designer](Ride-Designer.md), add its card.
- On a ride you build by hand, use a Track Node with an empty hand and pick what the track from there on does. The number
  below it sets the speed, the time, the depth or the angle.

None of them needs an item of its own: each is made of the ride's own track. They work on every
[family](Coaster-Families.md), and all but the spur need [power](Trains-and-Power.md#power).

## Pieces that drive a train

### Cable Lift

![A cable lift](images/moving-cable.jpg)

A rope pulls the train up, much faster than a chain and just as safely: the train never rolls back. Set it from 6 to 20 blocks a
second; 12 is usual. It has to be straight.

### Launch

![A launch](images/moving-launch.jpg)

Magnets throw the train forward. Set the speed it should leave with, from 8 to 60 blocks a second; 24 is usual. A fast launch needs
a long stretch, and energy: it uses more than anything else on a ride.

### Booster

![A booster](images/moving-booster.jpg)

Drive wheels take hold of a slow train and roll it on, from 3 to 25 blocks a second; 8 is usual. Good behind a block brake, a
turntable or anywhere a train would crawl.

## Pieces that hold a train

### Block Brake

![A block brake](images/moving-block.jpg)

Lets a train through while the track ahead is free, and stops it while another train is there. It is what makes room for more trains:
see [Running several trains](Running-Several-Trains.md).

### Holding Brake

![A holding brake](images/moving-pause.jpg)

Stops every train for 1 to 30 seconds; 3 is usual. Put one at the edge of a drop and let the riders look down.

## Pieces that move themselves

The train stops on the piece, the piece moves with everybody on it, and the train rolls on. When the train is gone, the piece goes back
for the next one. The piece has to be straight, level and at least as long as the train.

### Drop Track

![A drop track](images/moving-drop.jpg)

Falls 2 to 30 blocks inside its frame; 6 is usual. The track goes on at the bottom.

### Turntable

![A turntable](images/moving-turntable.jpg)

Turns up to 135 degrees to the left or the right; 90 is usual. The track goes on the way it points then.

### Transfer Track

![A transfer track](images/moving-transfer.jpg)

A sled with two lanes. It takes a train off the ride, four blocks to the side, and its second lane closes the gap, so the other trains
run on. Store and bring back trains from the [Control Desk](Control-Desk.md#trains). Until you do, a train just passes over it.

## Spur

![A spur](images/moving-spur.jpg)

A dead end with a switch. The train runs up the spur, rolls back down, and the switch leads it on another way, now with its last car in
front. A second spur turns it round again.

To build one by hand, the node where the track splits comes first, then the node at the end of the spur, set to **Spur**. The next node
is where the ride goes on, back from the split. The spur has to be longer than the train, and high enough that the train
does not hit the buffer at the end.

## Room to move

- Everything a moving piece passes on its way has to be free, on both sides of a transfer track too. Nothing can be built there later.
- Supports keep clear of it by themselves.
- After a drop track, a turntable or a block brake a train starts from nothing. Go on with a Booster, a Launch or a way down.
- Leave a few blocks of Brakes between a Block Brake and a drop track or turntable.
- Every block can break and be [repaired](Builder-Cart.md#repairs) like any other track.
- If the power runs out, a piece stops where it is with its train and carries on when the power is back.

## See them run

The [gallery](Commands.md) and the [demo world](Demo-World.md) have three small rides with every piece on this page. In the
Ride Designer, these ready-made rides use them:

| Ride | What to look at |
|------|-----------------|
| Rebound | A launch up a spur, then the whole ride backwards |
| Rush Hour | Three trains with block brakes |
| Trapdoor | A drop track and a launch out of it |
| Crazy Corners | A turntable high up |
| Night Shift | A transfer track with room for a stored train |
