# NeroCoasters privacy notice

NeroCoasters follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroCoasters stores

One store, the ride store, kept with the world on the server:

| What | Why | Kept until |
|------|-----|-----------|
| The game UUID of each ride's owner | So only the owner (and server operators) can change the ride | The ride is removed, or the owner's data is erased |
| The name the owner gave the ride | To show it | The ride is removed, or the owner's data is erased |

The rest of the store is world data: where the track runs, how the ride is set up, the plan drawn in a Ride Designer,
and how far a Builder Cart has come. None of it says who drew the plan, who started the build or who brought the
materials. The steps that Undo goes back through are kept in memory only and hold nothing but the plan.

NeroCoasters never records who rode a ride, how often, or when. Who sits in a car is known only while they sit in it.
Nothing about a player is written to the log, and what the server sends to players about a ride holds no player.

## Your rights

- **See and export.** `/nerocoasters privacy export` shows everything NeroCoasters keeps about you, to copy: for each
  ride you own, its world, number, name, the number of Track Nodes and the place of its first node. Neroland Core's
  own export includes the same.
- **Erase.** When your data is erased through Neroland Core, your rides stay standing but belong to nobody and lose
  their names. The store's backup copy is refreshed at once, so nothing of yours is left in it.

## Crash reports (telemetry)

This version sends no crash reports, because no reporting address is built in. When a later version has one, it
follows these rules: anonymous reports about NeroCoasters's own errors go to Sentry (EU servers).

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
