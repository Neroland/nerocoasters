# Sensors and effects

![Fog and flames around a passing train](images/park-effects.jpg)

## The Track Sensor

![A Track Sensor](images/track-sensor.png) ![A Track Sensor with a train passing](images/track-sensor-on.png)

Place it within 6 blocks of the track. It watches the nearest point of the track and gives a redstone signal for as
long as any part of a train is there.

The signal has full strength, 15, at first. Use the sensor to change it, one step at a time from 1 to 15, and sneak while you do it to go down. That is
handy for a machine that does something else at every strength, such as
[NeroDecor's Chroma Hub](Other-Nero-Mods.md#light-shows).

A comparator beside it reads how fast the train is, from 1 for a crawl to 15 for 45 blocks a second and more. So a
sensor at the bottom of the drop can tell a full train from an empty one.

A ride stands still while no player is near, and so do its sensors.

## The effects

Each of them goes off when it gets a redstone signal, from a sensor, a button or a clock. They can point up, down or to
any side.

| | Block | With a signal |
|-|-------|---------------|
| ![Fog Jet](images/fog-jet-on.png) | Fog Jet | Blows fog for as long as the signal lasts. |
| ![Flame Jet](images/flame-jet-on.png) | Flame Jet | Shoots a flame for as long as the signal lasts. It is only for show: it hurts nobody and sets nothing on fire. |
| ![Confetti Cannon](images/confetti-cannon-on.png) | Confetti Cannon | Fires one burst each time the signal comes on. |
| ![Show Light](images/show-light.png) | Show Light | Shines a beam for as long as the signal lasts. Use a dye on it to change its colour. |
| ![Ride Speaker](images/ride-speaker-on.png) | Ride Speaker | Plays a tune each time the signal comes on. Use it to pick one of eight; it plays you a short piece of each. Use a NeroNotes Custom Disk on it and it plays [your own song](Other-Nero-Mods.md#your-own-music), which is then the ninth. |

## Your first show

1. Put a Track Sensor beside the track, where the train should set things off.
2. Lay redstone dust from the sensor to a Fog Jet, a Show Light and a Ride Speaker.
3. Send the train.

For something that happens later, put repeaters in between. For something that happens only on a fast train, use a
comparator.

## If flashing is hard on your eyes

Lights and flames never change more than three times a second, however fast the redstone is. **Reduced effects** in your
[ride settings](Riding.md#comfort) makes them steady and dim, for you only.

## Recipes

| Item | Recipe (3 by 3 grid, row by row) | Makes |
|------|----------------------------------|-------|
| Track Sensor | glass pane, redstone, glass pane / empty, iron, empty / iron nugget, iron, iron nugget | 1 |
| Fog Jet | iron bars, empty, iron bars / iron, water bucket, iron / iron, redstone, iron | 1 |
| Flame Jet | copper, empty, copper / iron, flint and steel, iron / iron, redstone, iron | 1 |
| Confetti Cannon | paper, empty, paper / iron, gunpowder, iron / iron, redstone, iron | 1 |
| Show Light | empty, glass pane, empty / iron, glowstone dust, iron / iron, redstone, iron | 1 |
| Ride Speaker | planks, wool, planks / planks, note block, planks / planks, redstone, planks | 1 |
