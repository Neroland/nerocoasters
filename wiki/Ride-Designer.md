# Ride Designer

![A Ride Designer](images/ride-designer.png)

The Ride Designer is a drafting table for roller coasters. You put a ride together from ready-made parts, see it in the
world as a ghost, test it, and only then have the [Builder Cart](Builder-Cart.md) build it from your materials.

![A planned ride as a ghost](images/ride-designer-ghost.jpg)

## Open it

Place the designer and use it. It works on one ride:

- the ride it already belongs to, or else
- the ride with the nearest station, up to 16 blocks away, if no other designer works on it, or else
- a new ride, as soon as you press **Start with a station** or pick a ready-made ride.

A new ride starts with a station in front of the designer.

Everything you change is only a plan. The ride that stands stays as it is, and can be ridden, until you press **Build**.
The plan is shown in the world as a see-through ghost, and small on the designer's table.

![The Ride Designer's screen](images/ride-designer-screen.jpg)

## Presets

The quickest way to a coaster is to start from one of these. There is at least one for every [family](Coaster-Families.md). You can change it before you build it, like any other plan.

| Ride | What it is like |
|------|-----------------|
| First Flight | A gentle ride with a lift, a drop and hills. A good one to start with. |
| Loop and Screw | A loop and a corkscrew for riders who like to go over. |
| Sky Serpent | Tall, fast and long. Bring plenty of track. |
| Runaway Lode | A Mine Train that winds down through its turns. |
| Timber Ridge | A Timber coaster with one airtime hill after another. |
| Whirligig | A Spinner with plenty of turns. |
| Night Talon | An Inverted coaster with a loop, a roll and a corkscrew. |
| Sky Manta | A Wing coaster that starts with a dive loop. |
| Razor Line | A Single Rail coaster with sharp hills and rolls. |
| Star Glider | A Mag coaster, the tallest and fastest of them all. |
| Rebound | A Mag coaster launched up a dead end. The rest of the ride goes backwards. |
| Rush Hour | A Timber coaster with three trains and block brakes between them. |
| Trapdoor | A Mine Train that stops, falls with its track and is launched away. |
| Crazy Corners | Three Spinner trains and a turntable at the top. |
| Night Shift | Two Steel trains, and a transfer track to put one away. |

## Your own rides again

Save a plan on a **Ride Blueprint** or copy it as a **share code**, and load it in any other Ride Designer. It comes in like a
ready-made ride. See [Blueprints and share codes](Blueprints-and-Share-Codes.md).

## Family and paint

Pick one of the eight [families](Coaster-Families.md) for the ride. It decides the track, the train and what the ride can
do. You can change it later: the plan keeps its shape, and the designer shows what the new family cannot do. Cards that a
family cannot do, such as a Loop on a Mine Train, are greyed out.

Building another family over a ride that stands lays its track anew.

The track, the supports and the cars can each be painted in one of 16 colours or keep the family's own. The ghost shows
the paint at once.

## Add parts

1. Pick a card, such as Lift hill, Loop or Turn. [Ride elements](Ride-Elements.md) explains every one.
2. Set its size, and left or right for the parts that turn. **Fit** picks the size that suits the speed the train
   arrives with.
3. Press **Add**. The part goes on the end of the track.
4. Finish with **Brakes** and then **Way home**, which lays the track back to the station and closes the circuit.

Every change can be undone and done again, up to 64 steps back. The steps are forgotten when the server restarts; the
plan itself is kept.

## Adjust a node

Pick a Track Node of the plan to change it by hand. You can move it one block at a time, steer it, lean it, make its
stretch a station, a lift, brakes or [moving track](Moving-Track.md), put a new node after it, or delete it. The settings are the same as on a Track
Node in the world; see [Track and nodes](Track-and-Nodes.md#node-settings).

A node of a plan does not have to be in the middle of a block, but two nodes cannot share one.

## Trains

Set how many cars a train has and how many trains there are. The ride needs a free block for every train but the first; Block Brakes
make more. See [Running several trains](Running-Several-Trains.md).

## Test it

**Test** sends a ghost train round the plan. The colour of the ghost's rails tells you what riders will feel:

| Colour | What riders feel |
|--------|------------------|
| Blue | Floating |
| White or grey | About their normal weight |
| Amber | Heavy, near 4 G |
| Red | Very heavy, 5 G or more |
| Dark grey | The train does not get here |

The screen shows the ride's excitement, intensity and nausea from 0 to 10, its length, height, top speed, time and
strongest forces, and the most important problem with the node it is near. On a world with another gravity it also shows that, because
the test uses it. See [Other Nero mods](Other-Nero-Mods.md#other-worlds).

![A test run on a plan](images/ride-designer-test.jpg)

### Problems

| Problem | What to do |
|---------|------------|
| The track is not closed yet | Add Way home. You can already build what you have. |
| The ride needs a station | Make a straight, level stretch a station. |
| The train stops | Make the lift higher, or the part where it stops smaller. |
| Too much force into the seat | A warning. Make the part bigger or arrive slower. Fit helps. |
| Riders are thrown up hard | A warning. Make the hill bigger. |
| Too much force to the side | A warning. Let the track lean by itself, or make the turn wider. |
| This train can't go upside down | Take the loop or roll out, or pick another family. |
| Too tall for this family | Bring the track down, or pick another family. |
| No room for the riders | A warning. Leave more space beside or under the track. |
| Something is in the way | Clear the place, or move the track. |
| The track runs into itself | Move one of the two stretches. |
| The ride is too long | A ride can have at most 4,000 blocks of track. |
| The track leaves the world | Bring it down, or up. |
| Protected land | Somebody else's claim is in the way. Move the track. |
| The train is longer than the station | Use fewer cars. |
| The block is too short | Make the brake longer than the train, or use fewer cars. |
| Too many trains | Take one off, or add a Block Brake. |
| The spur is too short | Make the spur longer, or use fewer cars. |
| The train hits the buffer | Make the spur higher, or arrive slower. |
| The moving piece is too short | Make it at least as long as the train. |
| The moving piece is not lined up | It has to lie level, with straight track before and after it. |
| The launch is too short | A warning. The train leaves slower than you set. Make the launch longer. |
| Some of the ground isn't loaded | A warning. Go closer, and the plan is checked there. |

A warning never stops you. A blocked place, a family that cannot do what is planned, a crossing, a ride that is too long, the edge of the world and protected land
do: the plan cannot be built until they are put right.

## Materials

The designer lists what the plan needs, what you have and what is missing.

| Item | How many |
|------|----------|
| Track Node | One for each node |
| Track of the ride's family | One for each block of track |
| Supports of the ride's family | One for each block of support |
| Cars of the ride's family | As many as one train has, for each train |

Put them into the designer's 18 slots, or into chests and other containers that touch it. Hoppers and pipes can fill the
designer from every side, but take nothing out of it.

Wooden track stands on Timber Supports, every other kind on Steel Supports.

![A Steel Support](images/steel-support.png) ![A Timber Support](images/timber-support.png)

**Supports** are placed for you wherever the track needs one and the way down to the ground is free. Switch them off for a
ride that floats. Both kinds also make good pillars for your own buildings.

## Build it

Dock a [Builder Cart](Builder-Cart.md) and press **Build**. Blocks of the old ride that the plan no longer needs are
taken up first and go back into stock.

If you change your mind, **Discard plan** throws the plan away. What stands stays.

## Who can use it

The ride's owner and server operators. The people who [help run the ride](Control-Desk.md#operators) cannot change its track. A ride without an owner can be changed by anyone who may build there. Everybody
else can look at the numbers.

You can still build by hand with Track Nodes and the Track Wrench. See [Track and nodes](Track-and-Nodes.md).

## Recipe

| Item | Recipe (3 by 3 grid, row by row) | Makes |
|------|----------------------------------|-------|
| Ride Designer | paper, glass pane, paper / iron, redstone, iron / iron, chest, iron | 1 |
| Steel Support | iron nugget, iron, iron nugget / empty, iron, empty / iron nugget, iron, iron nugget | 16 |
