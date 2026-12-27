# Using Neroland Core

NeroCoasters hard-depends on **Neroland Core** and on nothing else. Features of the other Nero mods
reach NeroCoasters only through Core's APIs and event buses, or through a sibling's public API behind `isModLoaded` and a
`compat/*` façade.

## Version pin and floor

`nerolandcore_version` in `gradle.properties` (currently **1.38.1**) is the Core version NeroCoasters compiles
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
| `registry.RegistrationProvider` | Cross-loader registration of the creative tab |

NeroCoasters adds nothing to Core's creative tab and nothing to Core's network channel: its payloads go on its own
`nerocoasters:main` channel.
