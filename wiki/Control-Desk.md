# Control Desk

![A Control Desk](images/first-ride-control-desk.png) ![A Control Desk with a redstone signal](images/first-ride-control-desk-powered.png)

The Control Desk runs the ride whose station is nearest, up to 16 blocks from the station's Track Node. It faces the
player who places it.

## Its screen

Use the desk to open it. Everyone can read it; the buttons work for the ride's owner and server operators.

![The Control Desk's screen](images/first-ride-desk-screen.jpg)

| Button | What it does |
|--------|--------------|
| Send | Sends the train that is waiting out of the station. This is how a ride set to "By hand" starts. On a closed ride it still works, for a test run. |
| Emergency stop | Stops every train where it is, also with riders aboard, who can then get off. Press it again and they carry on. |
| Open / Close | A closed ride sends no train by itself or by redstone. |
| When the train leaves | By hand, with riders or non-stop. See [Trains and power](Trains-and-Power.md#when-the-train-leaves). |
| Paint | Paints the track, the supports and the cars of the finished ride, each in one of 16 colours or back in the family's own. See [Paint](Coaster-Families.md#paint). |
| Take a car off | Takes the last car off every train and gives them to you. Not while riders are out on the ride. |

## Trains

| Button | What it does |
|--------|--------------|
| + | Puts another train on the ride, from cars in your inventory. The ride needs a free block for it. |
| - | Takes a train off and gives you its cars. The last one stays, and so does one with riders. |
| Store | Puts the next empty train away on a [transfer track](Moving-Track.md#transfer-track). Press it again to change your mind. |
| Bring back | Puts a stored train back on the ride. |

A line below shows the ride's blocks, and in which one each train is. See [Running several trains](Running-Several-Trains.md).

## Readings

The readings show the ride's status, its cars and riders, the train's speed and the energy stored. Below them is what
the test lap measured: the length of the track, the time for a lap, the top speed and the hardest force in G. Riders
feel 1 G standing still; much over 5 G is a rough ride.

## While the ride is being built or repaired

The desk holds the train while blocks are missing. With a docked [Builder Cart](Builder-Cart.md#repairs) and Auto Repair on,
a ride that was open opens again by itself after an empty test lap.

## Redstone

A redstone signal into the desk sends the train of an open ride. The desk lights up while it has a signal. Put a
button or a pressure plate beside it for your riders, or wire it to a clock.

## Recipe

Lever, glass pane, stone button / iron ingot, redstone, iron ingot / iron ingot, empty, iron ingot.
