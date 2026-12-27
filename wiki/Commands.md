# Commands

Every command of the server starts with `/nerocoasters`.

| Command | Who | What it does |
|---------|-----|--------------|
| `/nerocoasters privacy export` | Every player | Shows everything NeroCoasters keeps about you, with a button to copy it. You can ask once every 10 seconds. Nothing is written to a file. |
| `/nerocoasters gallery` | Operators in creative mode | Builds a finished show ride where you stand, with its station, machines, Ride Designer, four-car train and a small [park](Park.md) with gates, a sign, a camera and a show, puts a small ride of each of the [eight families](Coaster-Families.md) in a row south of it and three small rides with [moving track](Moving-Track.md) behind those, then the four [flat rides](Flat-Rides.md) at their smallest, and plans a second ride with a loop and a corkscrew north of it. The finished rides need about 125 by 120 free blocks, 22 high; the planned one takes 140 by 90, 30 high. The show rides belong to nobody and need no power. There is one gallery at a time in each dimension. |
| `/nerocoasters gallery build` | Operators in creative mode | Sends the Builder Cart off to build the planned show ride, so you can watch it work. It needs no materials. |
| `/nerocoasters gallery clear` | Operators in creative mode | Removes the show rides again. |
| `/nerocoasters-client settings` | Every player | Opens your own [ride settings](Riding.md#comfort): the ride panel, a level horizon and more. |

![The gallery's big show ride](images/first-ride-overview.jpg)

![The row of families](images/families.jpg)

## What the export holds

For each ride you own: the world it is in, its number, its name, how many Track Nodes it has, where its first node
is, what a photo costs, the credits it took in, the music it plays and, for a flat ride, its kind and where its base is. For each ride you help run: its world and
its number. NeroCoasters keeps nothing else about you. See the
[privacy notice](https://github.com/Neroland/nerocoasters/blob/main/PRIVACY.md).
