# Control Desk

![A Control Desk](images/first-ride-control-desk.png) ![A Control Desk with a redstone signal](images/first-ride-control-desk-powered.png)

The Control Desk runs the nearest ride, up to 16 blocks from its station's Track Node or, for a
[flat ride](Flat-Rides.md), from its base. It faces the player who places it.

## Its screen

Use the desk to open it. Everyone can read it. The buttons work for the ride's owner and server operators, and
[most of them](#operators) also for the people who help run it.

![The Control Desk's screen](images/first-ride-desk-screen.jpg)

| Button | What it does |
|--------|--------------|
| Send train | Sends the train that is waiting out of the station. This is how a ride set to "By hand" starts. On a closed ride it still works, for a test run. |
| Emergency stop | Stops every train where it is, also with riders aboard, who can then get off. Press it again and they carry on. |
| Open | A switch. A closed ride sends no train by itself or by redstone. |
| When the train leaves | By hand, with riders, non-stop, on a timer or when full. See [Trains and power](Trains-and-Power.md#when-the-train-leaves). |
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

## On a flat ride

The desk of a [flat ride](Flat-Rides.md) has no trains to look after. You start it, stop it, open and close it, choose when it
starts and set up the Park tab, just like a coaster. Its size is changed at its base.

## The Park tab

![The desk's Park tab](images/park-desk.jpg)

| Setting | What it does |
|---------|--------------|
| Name | What the ride is called. Signs, photos and blueprints show it. |
| Ticket | What a seat costs, in credits. See [Gates and tickets](Gates-and-Tickets.md#tickets). |
| Photos | What a guest pays for a photo at a Photo Booth. See [On-ride photos](On-Ride-Photos.md#what-a-photo-costs). |
| Time between trains | How long a ride set to "On a timer" waits before it sends the next train, from 15 to 600 seconds. It starts at 60. |
| Mobs may ride | Lets villagers walk to the train by themselves and small animals hop in. See [Park](Park.md#guests-who-are-not-players). |
| Operators | The people who help run the ride. |
| Paid to | Whether you or one of your companies gets the credits. Only the owner of a ride who has a company sees it. |

Hold Shift or Ctrl for bigger steps. The page also shows three totals: how often a train has left with riders, how many guests they were, and the
credits they paid for tickets and photos. Nobody's name is with them.

### Operators

The owner can let up to 16 others help. Pick somebody from the list of players who stand near the desk, and press the X behind a
name to take them off again. Only the owner and server operators see the names.

| | Owner | Operator | Everyone else |
|-|-------|----------|---------------|
| Read the desk | Yes | Yes | Yes |
| Send, stop, open and close, and choose when the train leaves | Yes | Yes | No |
| Set the prices and the time between trains, let mobs ride and switch repairs on | Yes | Yes | No |
| Ride for free | Yes | Yes | No |
| Rename the ride, pick the music, paint it, add or take off cars and trains, change the track, use the Ride Designer or take the ride down | Yes | No | No |
| Choose the operators | Yes | No | No |
| Choose who is paid | Yes | No | No |

Server operators can do everything the owner can, except choose who is paid.

### Letting a company run your ride

![The Park tab of a ride whose guests pay a company](images/park-desk-company.jpg)

With a mod that has player companies, such as NeroEconomy, guests can pay your company instead of you. Press the button at the
bottom of the Park tab: it goes from you to each company you may collect credits for, and back to you.

- It counts for tickets and for photos, from the next one that is paid.
- Only you see which company it is. Guests see the same prices as before.
- If the company closes, or you may no longer collect for it, the credits go to you again.
- The ride stays yours. The company only gets the credits.

## The Music tab

![The Music tab: eight tunes, and a slot for a Custom Disk](images/desk-music.jpg)

Here you pick what plays on board. The music starts when the ride leaves and stops when it is back, and everybody on a train
hears the same. Within 24 blocks of a train, people beside the track hear it too.

| Choice | What plays |
|--------|------------|
| Off | Nothing. A new coaster starts out like this. |
| Organ | The [Carousel](Flat-Rides.md#carousel)'s own fairground organ. Only a Carousel has it, and it starts out with it. |
| Waltz, Fanfare, Hills, Countdown, Evening, Gallop, Stars, Last level | One of the eight tunes the Ride Speaker knows, over and over. |
| Disk song | The song you copied from a Custom Disk of NeroNotes. |

To use a song of your own, put the Custom Disk in the slot and press **Copy song**. The ride keeps the notes and you keep the
disk. More about it in [Other Nero mods](Other-Nero-Mods.md#your-own-music).

Every player sets how loud they hear it in their own [ride settings](Riding.md#comfort).

## Readings

The readings show the ride's status, its cars and riders, the train's speed and the energy stored. Below them is what
the test lap measured: the length of the track, the time for a lap, the top speed and the hardest force in G. Riders
feel 1 G standing still; much over 5 G is a rough ride.

## While the ride is being built or repaired

The desk holds the train while blocks are missing. With a docked [Builder Cart](Builder-Cart.md#repairs) and Auto repair on,
a ride that was open opens again by itself after an empty test lap.

## Redstone

A redstone signal into the desk sends the train of an open ride, or starts a flat ride. The desk lights up while it has a signal. Put a
button or a pressure plate beside it for your riders, or wire it to a clock.

## Recipe

Lever, glass pane, stone button / iron ingot, redstone, iron ingot / iron ingot, empty, iron ingot.
