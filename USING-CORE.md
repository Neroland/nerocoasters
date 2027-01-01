# Using Neroland Core

NeroCoasters hard-depends on **Neroland Core** and on nothing else. Features of the other Nero mods
reach NeroCoasters only through Core's APIs and event buses, or through a sibling's public API behind `isModLoaded` and a
`compat/*` façade.

## Version pin and floor

`nerolandcore_version` in `gradle.properties` (currently **1.42.0**) is the Core version NeroCoasters compiles
against. Every manifest derives its floor from it, so the loader refuses a Core older than the one NeroCoasters
was built against:

- NeoForge / Forge: `versionRange = "[${nerolandcoreVersion},2.0)"`
- Fabric: `"nerolandcore": ">=${nerolandcore_version} <2.0.0"`

Pin a **tagged** Core release, never a working-tree version.

## Resolving Core

Core is consumed per cell as `za.co.neroland.nerolandcore:nerolandcore-<loader>-<mc>:<version>`, resolved
from:

1. `mavenLocal()` — run Core's `publishToMavenLocal` for local development, or
2. GitHub Packages (`NerolandCoreGitHubPackages` in `stonecutter.gradle.kts`) — needs `gpr.user` / `gpr.key`
   Gradle properties, or `GITHUB_ACTOR` / `GITHUB_TOKEN` in the environment (CI has both).

## Core APIs NeroCoasters uses

| Core API | Used for |
|----------|----------|
| `config.ConfigSchema` / `ConfigManager` / `ConfigValue` | `config/nerocoasters.properties` |
| `registry.RegistrationProvider` | Cross-loader registration of blocks, items, entities, menus and the creative tab |
| `registry.PropertiesCompat` | Block and item properties that work on every Minecraft line |
| `data.SavedDataRecovery`, `SavedDataCompat` | The ride store (`ride/RideStore`): a corrupt file falls back to the last good copy |
| `data.PlayerDataErasure` | Erasing a ride owner (`data/CoasterData`), followed by `backupNow` |
| `data.PlayerDataExport` | The owner's rides in Core's export and in `/nerocoasters privacy export` |
| `protection.ClaimChecks` | Asking whether a player may lay track on protected ground |
| `economy.CurrencyApi` | Paying for a ticket or a photo, from the guest to the ride's owner; without a provider everything is free |
| `economy.Businesses` | Letting a ride's owner choose one of their companies to be paid instead; without a provider there is no choice |
| `progression.ProgressionGates` | The player milestones in `data/nerocoasters/neroland_gates/` (`progression/CoasterMilestones`): written, never read for access |
| `event.ThresholdEvents` | The channel `nerocoasters:guests_carried` (`progression/GuestCount`); the scope is a dimension id |
| `map` (`MapLayerProvider`, `MapLayerRegistry`) | The layers `nerocoasters:rides` and `nerocoasters:rides_nearby` (`map/`) |
| `link` (`NeroLinkRegistry`, `LinkAlerts`) | The companion app's module, see [USING-NEROLINK.md](USING-NEROLINK.md) |
| `demo.DemoModule` | The exhibit in the Nero Mods Demo world (Minecraft 26.3 and newer) |
| Neroland energy (`energy`, `platform.EnergyLookup`) | The Power Inlet takes it and the Ride Generator gives it |

## Other Nero mods

None of them is needed, and none is named in a manifest as required.

| Mod | How NeroCoasters reaches it |
|-----|-----------------------------|
| Nerospace | Its public `api` package, compiled against only, in the one class `compat/nerospace/NerospaceBridge` behind `isModLoaded`; off for the session after a failure |
| NeroNotes | The Custom Disk's item id and its saved data (`compat/MusicDisk`); no class of NeroNotes |
| NeroColonies, NeroQuests, NeroTrophies | Data files only, under `data/nerocoasters/` |
| NeroEconomy, NeroMaps, NeroLink, NeroTech, NeroPower | Neroland Core's APIs above |

NeroCoasters adds nothing to Core's creative tab and nothing to Core's network channel: its payloads go on its own
`nerocoasters:main` channel.
