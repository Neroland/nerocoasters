# Control Desk

![A Control Desk](images/first-ride-control-desk.png) ![A Control Desk with a redstone signal](images/first-ride-control-desk-powered.png)

The Control Desk runs the ride whose station is nearest, up to 16 blocks from the station's Track Node. It faces the
player who places it.

## What it does

- **Send** the train out of the station. This is how a ride set to "By hand" starts.
- **Emergency stop.** The big red button holds the train where it is: on a lift, on brakes or in the station. The
  status shows "Emergency stop" until the stop is lifted.
- **Choose how the train leaves:** by hand, with riders or non-stop. See
  [Trains and power](Trains-and-Power.md#when-the-train-leaves).
- **Show the ride's status,** so you can see what a ride is waiting for.

## Redstone

A redstone signal into the desk sends the train, just like the send button. The desk's screen lights up while it has
a signal. Put a button or a pressure plate beside it for your riders, or wire it to a clock.

## Recipe

Lever, glass pane, stone button / iron ingot, redstone, iron ingot / iron ingot, empty, iron ingot.
