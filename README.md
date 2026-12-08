# SBW Ammo for TACZ

Forge 1.20.1 addon: TACZ (Timeless and Classics Zero) guns reload and fire with Superb Warfare (SBW)
ammo reserves.

## What it does

- A reload still spends TACZ's own ammo items first, exactly as without this mod.
- Whatever TACZ cannot find in the inventory is taken from the player's SBW reserve of the matching type.
- A reload can start with no TACZ ammo item in the inventory, as long as the reserve has rounds.
- Guns that read ammo straight from the inventory (`FeedType.INVENTORY` gun packs) spend the reserve per
  shot too.
- A calibre this mod does not know keeps TACZ's normal ammo: nothing is guessed.
- Creative players keep free reloads and shots; their reserve is untouched.

SBW ammo *items* lying in the inventory are not read by TACZ. Right-click them to move them into the
reserve, as SBW does.

## Mapping (TACZ calibre -> SBW type)

SBW has five reserves, so every TACZ calibre goes to one of them:

- Handgun -> `9mm`, `9x19`, `9x18`, `45acp`, `57x28`, `46x30`, `22lr`, `22wmr`, `357mag`, `50ae`
- Rifle -> `556x45`, `545x39`, `762x39`, `762x51`, `58x42`
- Shotgun -> `12g`
- Sniper -> `338`, `30_06`, `762x54r`, `50bmg`
- Heavy -> not mapped by default

Calibres outside the table fall back on keyword rules (a path containing `12g` or `shell` is a shotgun
round, one containing `bmg`, `338`, `308` or `x54` a sniper round, and so on). Both tables live in
`AmmoMapping.java`; the namespace of a calibre is ignored, so gun packs may use their own.

In game, `/sbwammo ammo` prints the calibre of the held gun, the SBW type it maps to, the reserve count
and the magazine count (permission level 2).

## How it hooks TACZ

Four injection points, all in TACZ 1.20.1:

- `AbstractGunItem#canReload` - allow the reload when only the reserve has ammo.
- `AbstractGunItem#hasInventoryAmmo` - the same for guns that read the inventory per shot.
- `ModernKineticGunScriptAPI#consumeAmmoFromPlayer` - top up with reserve rounds what the inventory could
  not provide (reload finishing and per-shot spending).
- `ModernKineticGunScriptAPI#hasAmmoToConsume` - keep a round-by-round reload going.

TACZ and SBW are not published to a maven, so this mod compiles against Forge alone and reaches both
mods with a little reflection at startup. If either mod's classes are missing or renamed, the log says so
and the mod does nothing instead of crashing.

## Build

`./gradlew build` -> the jar lands in `build/libs/`. Gradle 8.1.1 and Java 17 are needed; the wrapper
fetches Gradle itself. GitHub Actions builds every push and uploads the jar as an artifact.

## Requirements

Forge 47.x, TACZ 1.20.1, SBW 0.8.x (1.20.1 builds), on client and server.
