# SBW Ammo for TACZ

Forge 1.20.1 addon: TACZ (Timeless and Classics Zero) guns reload and fire with Superb Warfare (SBW)
ammo reserves.

## What it does

- A reload or a shot spends SBW ammo first: the player's reserve, then the SBW ammo items in the
  inventory (an item is moved into the reserve as it is needed, so nothing is wasted).
- Set `sbwAmmoFirst = false` in `config/sbwammo-common.toml` and TACZ's own ammo items go first
  instead, SBW covering only what the inventory cannot provide.
- A reload can start with no TACZ ammo item in the inventory, as long as SBW ammo is available.
- Guns that read ammo straight from the inventory (`FeedType.INVENTORY` gun packs) spend SBW ammo per
  shot too.
- A calibre this mod does not know keeps TACZ's normal ammo: nothing is guessed.
- Creative players keep free reloads and shots; their ammo is untouched.

SBW ammo items are read straight from the inventory, so a player carrying `superbwarfare:rifle_ammo`,
a `*_ammo_box` or the generic `superbwarfare:ammo_box` can simply shoot. SBW's own reserve is used first
when it is not empty.

When a reload stays on TACZ ammo, the action bar says why: the gun is not mapped, or the SBW reserve, ammo
items and ammo boxes are empty for that type.

TACZ's own spare ammo counter, the number drawn right of the magazine count, shows the SBW rounds the held
gun can use instead of only counting TACZ ammo items. No overlay of this mod is drawn.

## Mapping (TACZ gun -> SBW type)

The gun's own category drives the choice first (pistol and smg -> Handgun, rifle, mg and minigun ->
Rifle, shotgun -> Shotgun, sniper -> Sniper), so a gun pack with unusual calibres still works. A gun
whose category has no SBW equivalent falls back on its calibre:

- Handgun calibres -> `9mm`, `9x19`, `9x18`, `45acp`, `57x28`, `46x30`, `22lr`, `22wmr`, `357mag`, `50ae`
- Rifle calibres -> `556x45`, `545x39`, `762x39`, `762x51`, `58x42`
- Shotgun calibre -> `12g`
- Sniper calibres -> `338`, `30_06`, `762x54r`, `50bmg`
- Heavy -> not mapped by default

Calibres outside the table fall back on keyword rules (a path containing `12g` or `shell` is a shotgun
round, one containing `bmg`, `338`, `308` or `x54` a sniper round, and so on). Both tables live in
`AmmoMapping.java`; the namespace of a calibre is ignored, so gun packs may use their own.

In game, `/sbwammo ammo` prints the gun in hand, its category and calibre, the SBW type it maps to, the
reserve count, the ammo items count and the magazine count. It also says whether the TACZ and SBW hooks
loaded, which tells a mismatched modpack apart from a mapping mistake.

## How it hooks TACZ

Four injection points, all in TACZ 1.20.1:

- `AbstractGunItem#canReload` - allow the reload when only SBW ammo is left.
- `AbstractGunItem#hasInventoryAmmo` - the same for guns that read the inventory per shot.
- `ModernKineticGunScriptAPI#consumeAmmoFromPlayer` - spend SBW ammo, before TACZ ammo items or in
  place of what they could not provide (reload finishing and per-shot spending).
- `ModernKineticGunScriptAPI#hasAmmoToConsume` - keep a round-by-round reload going.

The mod ships a `pack.mcmeta` too: Forge 1.20.1 logs `failed to load a valid ResourcePackInfo` for every
mod jar that lacks one.

TACZ and SBW are not published to a maven, so this mod compiles against Forge alone and reaches both
mods with a little reflection at startup. If either mod's classes are missing or renamed, the log says so
and the mod does nothing instead of crashing.

## Build

`./gradlew build` -> the jar lands in `build/libs/`. Gradle 8.1.1 and Java 17 are needed; the wrapper
fetches Gradle itself. GitHub Actions builds every push and uploads the jar as an artifact.

## Requirements

Forge 47.x, TACZ 1.20.1, SBW 0.8.x (1.20.1 builds), on client and server.
