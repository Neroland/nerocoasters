# NeroCoasters privacy notice

NeroCoasters follows the Neroland family's privacy rules (POPIA and GDPR): store as little as possible, keep it no
longer than needed, and let every player export, erase and opt out.

## What NeroCoasters stores

Nothing about any player. This version adds no saved data, sends nothing between server and client, and writes no
UUID, player name, position or free text to the log.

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
