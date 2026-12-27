# Using NeroLink

NeroCoasters registers a link module with Neroland Core's `NeroLinkRegistry`. The **NeroLink** bridge mod serves it to
the NeroLink app; without the bridge the module is registered but nobody reads it. NeroCoasters needs no NeroLink
classes: it depends only on Core's `link` API. The module is registered last in `NeroCoastersCommon.init()` (step 7),
inside a try/catch, so a link problem never stops the mod loading or reaches a ride.

- **Module id:** `nerocoasters`, schema **1**.
- **Switch:** `linkModuleEnabled` in `config/nerocoasters.properties` (on by default). When off, sections are empty,
  actions answer `ACTION_DISABLED`, and no event or alert is sent.
- **Scope:** every section and action covers only the rides the requesting player owns or operates. Never another
  player's ride or name, never a server-wide list, **no coordinates and no world**, and never who rode.
- **Ride handles:** a ride is addressed by `ride`, a 12-character hex handle made from the ride's number, its world and
  a random salt chosen when the server starts. A handle means nothing after a restart and cannot be turned back into a
  ride number.
- **Stores:** none. The module reads the rides each time it is asked. The only memory it keeps is the action rate-limit
  windows and recent request ids (a few minutes), and the last look at each ride for the events. Both are cleared by
  Core's `PlayerDataErasure` through NeroCoasters' eraser and when the server stops.
- **Requires:** the Core version pinned in `gradle.properties`.

## Snapshot sections

| Section | Contents |
|---|---|
| `rides` | `rides`: one row for each ride of the player, and `count`. Optional param `ride` = a handle limits the rows to that ride. |

A row:

| Field | Meaning |
|---|---|
| `ride` | The handle. |
| `name` | The name on the ride's sign; may be empty. |
| `kind`, `track` | The track family's id with `track` = true, or the flat ride's id with `track` = false. |
| `role` | `owner` or `operator`. |
| `status` | The ride's state as on its desk, or `asleep` when its chunks are not loaded. |
| `open` | Whether guests are let in. |
| `excitement`, `intensity`, `nausea` | Ratings with one decimal. Missing until the ride is rated. |
| `price` | The ticket, in credits. |
| `wait_seconds` | About how long a guest waits. |
| `dispatch` | How trains are sent off. |
| `trains`, `cars` | Coasters only. |
| `runs`, `guests` | Runs made and guests carried since the ride was built. |
| `takings` | Credits guests paid for seats and photos. Only on the rides the player owns. |
| `energy` | Energy stored. Missing when it is not known. |
| `missing_blocks` | Blocks still to be built or repaired. |

Unknown sections, and a request with no player, answer `{}`.

## Actions

| Action | Params | Result |
|---|---|---|
| `open` | `ride` (handle), optional `requestId` (1 to 64 characters) | `{ride, open: true}` |
| `close` | `ride` (handle), optional `requestId` | `{ride, open: false}` |

- The player must be **online** (`PLAYER_OFFLINE_REQUIRED` otherwise) and the owner or an operator of the ride. A ride
  that is not theirs answers `NOT_OWNER` exactly like one that does not exist.
- The action runs the same server code as the button on the operator's desk.
- A repeated `requestId` within five minutes returns the first answer without acting again.
- At most six requests a minute per player (`ACTION_DISABLED` beyond that). A malformed handle is `VALIDATION`.

## Events

Published only to the ride's **owner**:

| Topic | When | Payload |
|---|---|---|
| `ride_broken` | A finished ride loses blocks and stops. | `{ride, missing_blocks}` |
| `ride_repaired` | Its last missing block is back. | `{ride, missing_blocks}` |
| `ride_built` | A new ride is finished. | `{ride, missing_blocks}` |

The rides are looked at once a second. The first look after a server start is only noted, so a restart sends nothing.

## Alert

While any ride of theirs is broken, the owner has one alert, `ride_broken` (level warning), with a fixed
text that names no ride. It is dismissed when none of their rides is broken any more.

## Map cards

The marker of a player's own ride on the map layer `nerocoasters:rides` has a card that reads the section `rides` with
the param `ride`, and offers `open` or `close`. Other players' rides have no card.

## Changing the module

- Bump `RideLinkModule.SCHEMA_VERSION` whenever a section's shape changes, and update this page and the wiki.
- `link/RideLinkTest` checks that a stranger gets nothing and that no section, result or event contains a UUID, a place
  or another player's ride.
