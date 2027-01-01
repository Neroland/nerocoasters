# NeroCoasters privacy notice

NeroCoasters follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroCoasters stores

One store, the ride store, kept with the world on the server:

| What | Why | Kept until |
|------|-----|-----------|
| The game UUID of each ride's owner | So only the owner (and server operators) can change the ride | The ride is removed, or the owner's data is erased |
| The game UUIDs of the people who help run the ride, at most 16, chosen by its owner | So they can send its trains, open and close it and set its price | The owner takes them off, the ride is removed, or their data is erased |
| The name the owner gave the ride | To show it | The ride is removed, or the owner's data is erased |
| The account number of the company the owner lets their guests pay, if they chose one | So the credits go to that company | The owner chooses themselves again, the ride is removed, or the owner's data is erased |

The rest of the store is world data: where the track runs, how the ride is set up, the plan drawn in a Ride Designer,
how far a Builder Cart has come, the prices of a seat and a photo, and the music it plays. None of it says who drew the plan, who started the build or who brought the
materials. A ride also counts how often it ran, how many guests it had and how many credits they paid, without saying who they were. A song copied from a NeroNotes
disk, into a ride or a Ride Speaker, is kept as notes only: never its title or its composer. The steps that Undo goes back through are kept in memory only and hold nothing but the plan.

NeroCoasters never records who rode a ride, how often, or when. Who sits in a car is known only while they sit in it.
Nothing about a player is written to the log. What the server sends to players about a ride holds no player, with one
exception: the owner and server operators see the names of the people who help run the ride, and of players near the desk
who could be added. The names are looked up while the screen is open and are not kept.
Which company a ride pays is shown only to its owner, not to guests, the people who help run the ride or server operators. Its
name is looked up in the mod that keeps companies and is not stored.

## Milestones

For quests and trophies, NeroCoasters tells Neroland Core when you reach a milestone, such as your first ride or your first
photo. Core keeps that you reached it, in its own store, until your data is erased. It does not say on which ride. The
total of guests carried is counted for a whole world, and names nobody.

## Maps and the companion app

- **Maps.** A ride's track, name, ratings, price and wait are shown to its owner and the people who help run it, and to players
  within 128 blocks. The map never says who owns a ride, who is on it or where its trains are.
- **Companion app.** With the NeroLink mod, you see the rides you own or help run, without their place. The owner is told when a ride breaks
  down, is repaired or is finished. Neroland Core keeps one alert while a ride of yours is broken; it names no ride. A
  server can switch this off with `linkModuleEnabled=false`.

## Kept in memory only

These are never written to disk. They are gone when the server stops, and when your data is erased.

- **Tickets.** That you hold a ticket for a ride, for at most 10 minutes. The credits for a ticket or a photo are moved by the mod that keeps
  them, which may keep its own record; see its privacy notice.
- **On-ride pictures.** At most your last four, for at most 10 minutes or until you leave the server. A picture holds
  numbers such as the speed, the height, the ride's name and colours, which ride it was and what the photo costs, and no other player's name. Only you can see it at a Photo
  Booth.

- **Companion app.** Your last requests to open or close a ride, for a few minutes, so that none is carried out twice or too often, and who owned
  each ride at the last look, to know whom to tell.

## Items you make

- **Ride Photo.** It carries your player name only if you choose "Take with my name". The photo is then an item in the
  world that you and others can keep, and NeroCoasters does not track it. To remove the name, destroy the photo.
- **Ride Blueprint and share code.** They hold the plan and the name of a ride, not who drew it, who owns it or where it
  stood.

## Kept on your own computer

Your ride settings, such as a level horizon, are in `config/nerocoasters-client.properties`. They are never sent.

## Your rights

- **See and export.** `/nerocoasters privacy export` shows everything NeroCoasters keeps about you, to copy: for each
  ride you own, its world, number, name, the number of Track Nodes, the place of its first node, the price of a photo, the credits it took in, whether a company is paid for it, the music it plays and, for a flat ride, its kind and the place of its base, and for each ride you help run, its world and number. Neroland Core's
  own export includes the same.
- **Erase.** When your data is erased through Neroland Core, your rides stay standing but belong to nobody and lose
  their names, the total of credits they took in and the company that was paid, and you are taken off every ride you help run. The store's backup copy is refreshed at once, so nothing of yours is left in it.

## Crash reports (telemetry)

Anonymous reports about NeroCoasters's own errors go to Sentry (EU servers).

- Reporting is on by default and you can turn it off: set `telemetryEnabled=false` in `config/nerocoasters.properties`
  (takes effect on restart). This setting is yours; a server cannot change it.
- A report holds the stack trace, the NeroCoasters, Minecraft, loader, operating system and Java versions, and
  the ids and versions of your other installed mods.
- It never holds your IP address, username, UUID, position, world data or chat. File paths are scrubbed of your
  account name. Only errors from NeroCoasters code are sent, at most ten per session.
- NeroCoasters reports through its own Sentry client, separate from every other mod's, so no other mod can
  silence it or receive its reports.

## Contact

Questions or requests: <info@neroland.co.za>, or open an issue at <https://github.com/Neroland/nerocoasters/issues>.
