# Other Nero mods

NeroCoasters needs only Neroland Core. Every mod on this page is optional: with it a park can do more, and without it
nothing is missing or locked.

| Mod | What you get |
|-----|--------------|
| [Nerospace](#other-worlds) | Rides that feel the gravity of the world they stand in |
| [NeroTech, NeroPower and others](#power) | More ways to power a ride |
| [NeroEconomy](#credits) | Tickets and photos that cost credits |
| [NeroNotes](#your-own-music) | Your own music on board |
| [NeroDecor](#light-shows) | Light shows that follow the train |
| [NeroMaps](#maps) | Rides on the map |
| [NeroColonies](#the-fairground) | A Fairground for your colony |
| [NeroQuests and NeroTrophies](#quests-and-trophies) | A chapter of quests and ten trophies |
| [NeroLink](#the-companion-app) | Your rides in the companion app |

## Other worlds

With **Nerospace**, a ride uses the gravity of the place where its station or its base stands. Where gravity is low,
trains gather less speed on the way down and climb a hill more slowly, and a Drop Tower falls for longer.

- The Ride Designer tests a plan with the gravity of the world you are in. The test shows it, for example
  **On this world: 0.40 g**. On Earth the line is left out.
- A ride drawn for the Overworld can be too tame, or not get round, somewhere else. Test it again after you load a
  blueprint on another world.
- When the gravity changes, because the ground was terraformed for example, the ride follows once nobody is out on it.
- A ride never runs with less than 0.05 or more than 3 times the gravity of the Overworld.

## Power

The [Power Inlet](Trains-and-Power.md#power) takes Neroland energy, which all Nero mods share. The generators of
**NeroTech** and **NeroPower** run a ride just as well as the Ride Generator does, and so do the cables of the other Nero mods.

## Credits

With **NeroEconomy**, or any other mod that keeps credits for Neroland Core, the owner of a ride can ask for credits for
a seat and for a photo. See [Gates and tickets](Gates-and-Tickets.md#tickets) and
[On-ride photos](On-Ride-Photos.md#what-a-photo-costs). Without one everything is free.

A mod with player companies, such as NeroEconomy, also lets guests pay one of the owner's companies. See
[Letting a company run your ride](Control-Desk.md#letting-a-company-run-your-ride).

## Your own music

With **NeroNotes** you can write a song and press it onto a Custom Disk. Then:

- **On board:** put the disk in the slot on the Control Desk's [Music tab](Control-Desk.md#the-music-tab) and press
  **Copy song**. It plays from the moment the ride leaves until it is back.
- **Beside the track:** use the disk on a [Ride Speaker](Sensors-and-Effects.md#the-effects), and it plays the song at
  every signal.

![The Music tab of the Control Desk](images/desk-music.jpg)

You keep the disk. Only the notes are copied, up to 2,000 of them, and never the title or the composer. If a song has
more, the game tells you that it was cut.

## Light shows

A Chroma Hub of **NeroDecor** can pick a scene by the strength of a redstone signal: strength 1 picks the first, strength
2 the second, and so on. Set each [Track Sensor](Sensors-and-Effects.md#the-track-sensor) to a strength of its own, and
every part of the ride gets its own scene: red on the lift, white in the drop, a rainbow at the brakes. Redstone dust
makes a signal one weaker with every block, so keep the hub close to the sensor or count the dust.

## Maps

With **NeroMaps**, or another mod that shows Neroland Core's map layers, two layers appear:

| Layer | Who sees it | What it shows |
|-------|-------------|---------------|
| Your rides | The ride's owner and the people who help run it | Your rides, wherever you are |
| Rides nearby | Everybody | The rides within 128 blocks of you |

A coaster is drawn as its track, in a colour for its family, and a flat ride as the ground it covers. The marker at the station
has the ride's name, its kind and ratings, the price, and whether it is open or how long the wait is. The map never
shows who owns a ride, who is on it or where its trains are.

## The Fairground

With **NeroColonies** 1.0.0 or later, a colony can build a Fairground. It is a place to meet, and it lifts the mood of the whole colony.

![The three levels of the Fairground](images/fairground.jpg)

| Level | Colony stage | Size | What stands there | Morale |
|-------|--------------|------|-------------------|--------|
| Fairground I | Settled | 11 x 11 | An arch and a carousel | +2 |
| Fairground II | Growing | 17 x 13 | A drop tower and a stall as well | +3 |
| Fairground III | Thriving | 23 x 17 | A big wheel, a timber hill and a row of lamps as well | +4 |

Only the best Fairground of a colony counts. Its rides are sculptures: nobody can ride them, and they need no power. The Show Lights shine when you
give them a redstone signal. The colony needs the materials in its storage before it starts.

## Quests and trophies

With **NeroQuests** the quest book has a chapter called **Park Life**. Its 17 quests lead from your first Track Nodes to a
park with five rides and a hundred guests.

With **NeroTrophies** there are ten trophies to earn, from All Aboard for your first ride to Park Legend for having all the
others. Together they make the collection Theme Park.

A server's **Trophy Season** can also draw two challenges from NeroCoasters: finish rides, on a coaster or a flat ride, and
finish coaster rides that go upside down. You have to stay on board to the end. The rides of the gallery and the demo world
do not count.

### For pack makers

NeroCoasters opens these milestones with Neroland Core, one for each player. Nothing in the mod ever asks for them, so
they lock nothing. Your own quests can wait for them.

| Milestone | Opened when a player |
|-----------|----------------------|
| `nerocoasters:first_ride` | rides a ride to its end |
| `nerocoasters:first_inversion` | is turned upside down on a ride |
| `nerocoasters:hundred_kmh` | rides faster than 100 km/h |
| `nerocoasters:first_launch` | rides over a launch |
| `nerocoasters:first_photo` | takes a photo from a Photo Booth |
| `nerocoasters:first_ride_built` | owns a ride that can run |
| `nerocoasters:cart_built` | has a ride finished by a Builder Cart |
| `nerocoasters:first_repair` | repairs a ride |
| `nerocoasters:first_ticket_sold` | sells a ticket |
| `nerocoasters:first_villager_guest` | has a villager on one of their rides |
| `nerocoasters:big_park` | owns five rides in one world that can run |
| `nerocoasters:rode_carousel`, `rode_sky_wheel`, `rode_star_flyer`, `rode_drop_tower` | rides that flat ride |

The threshold channel `nerocoasters:guests_carried` tells how many guests all rides of a world have carried, at 1, 10, 50,
100, 250, 500, 1,000, 5,000 and 10,000. Its scope is the world, and it names no player.

## The companion app

With the **NeroLink** mod on the server, the companion app shows the rides you own or help run: whether they are open, their ratings, the
guests they carried, their power and what is missing. You can open and close them from the app while you are on the server. The
owner hears when a ride breaks down, is repaired or is finished.

The app never gets the place of a ride, who rode it or anything about other players' rides. A server switches all of it off with
`linkModuleEnabled=false` in `config/nerocoasters.properties`.
