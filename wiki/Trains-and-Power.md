# Trains and power

## The train

![A train beside its station](images/first-ride-train.jpg)

- Use a car on a station's Track Node to put it on the ride. The track must be a closed circuit first.
- Every [family](Coaster-Families.md) has its own car, and a car only goes on its own track: a **Steel Car** on Steel Track,
  a **Wing Car** on Alloy Track, and so on. The car's tooltip says what it needs.
- Every further car makes the train longer. A ride with several trains takes one car for each. A train can have up to 8 cars, a Timber coaster 7, a Mine Train 6 and a
  Spinner 4, and no more than fit in the station. All of them must be the same kind.
- A car seats four, a Single Rail Car two. Use a car to sit down.
- A ride can have several trains. See [Running several trains](Running-Several-Trains.md).
- The front car looks different from the rest. You don't need a special item for it.
- Hold Space to put your arms up. [Riding](Riding.md) tells you more.
- When the train leaves, the lap bars lock. Nobody can get in or out until it is back in the station.
- A rider who leaves the server is set down at the station first.

## When the train leaves

A ride has five ways to send a train. Choose one on the [Control Desk](Control-Desk.md):

| Mode | What happens |
|------|--------------|
| With riders | The train waits for riders. It leaves 10 seconds after the first one sits down, or 3 seconds after it is full. This is how a new ride starts out. |
| By hand | The train waits until somebody sends it from the Control Desk, or a redstone signal does. |
| Non-stop | The train leaves again after every stop, with or without riders. |
| On a timer | A train leaves every so many seconds, with or without riders. The desk's Park tab sets how many. |
| When full | The train waits until every seat is taken. |

A ride that nobody is near stands still, so an empty park costs nothing.

## Power

A ride needs Neroland energy to run.

![A Power Inlet](images/first-ride-power-inlet.png) ![A Power Inlet with power](images/first-ride-power-inlet-lit.png)

The **Power Inlet** feeds the nearest ride, up to 16 blocks from its station's Track Node or a flat ride's base. Give it
energy from any Neroland energy source or cable, also from [other Nero mods](Other-Nero-Mods.md#power). Its lens lights up while it has power.

![A Ride Generator](images/first-ride-ride-generator.png) ![A Ride Generator burning](images/first-ride-ride-generator-lit.png)

The **Ride Generator** burns furnace fuel and gives the energy to the blocks beside it. Put it right next to the
inlet and you need nothing else.

![The generator's screen](images/first-ride-generator-screen.jpg)

What a ride uses:

| When | Energy per tick |
|------|-----------------|
| A train is under way | 8 |
| A train is on a chain lift or a cable lift | 60 |
| A train is on a booster | 90 |
| A train is on a launch | 240 |
| A piece of track moves | 40 more |

A [flat ride](Flat-Rides.md#power) uses between 20 and 60 while it moves.

A launch must never run dry under a train. So a ride with a launch first saves up what one whole launch needs, from 2,000 up to
30,000 energy depending on its length, and shows **No power** until it has that much.

Every train counts. This is the same for every family.

If the power runs out, lifts, brakes and the station hold the train where it is and the status is "No power".
The ride starts again once 2,000 energy is stored, or more on a ride with a launch: enough for
one run through it.

## Status

| Status | Meaning |
|--------|---------|
| Boarding | The train is in the station with the bars open. |
| Running | The train is out on the track. |
| Closed | The ride is not taking riders. |
| The track is not a closed circuit yet | Join the last node to the first, or add Way home in the Ride Designer. |
| It needs a station | No stretch is set to Station. |
| It needs a car | No car has been added. |
| Working out the track | The ride is testing its track. This takes a moment after a change. |
| The train would stop half way | A test run did not make it round. Raise the lift or lower the hills. |
| The track is broken | A block of the ride is missing. [Repair it](Builder-Cart.md#repairs) by hand or with a Builder Cart. |
| Emergency stop | Somebody pressed the stop button on the Control Desk. |
| No power | The ride has run out of energy. |
| The train is stuck | The train came to rest where nothing moves it. |

## Other worlds

A ride uses the gravity of the world it stands in. With Nerospace that makes a difference: see
[Other Nero mods](Other-Nero-Mods.md#other-worlds).
