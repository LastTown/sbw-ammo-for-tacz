# SBW Ammo for TACZ

Forge 1.20.1 addon (WIP): use Superb Warfare (SBW) ammo reserves with TACZ guns.

Reverse of TACZ Unified Ammunition.

## Status
Skeleton only. The reload/consume hook into TACZ is NOT implemented yet (see TODO in SbwAmmoForTacz.java).

## Mapping (SBW type -> TACZ calibres)
- Handgun -> 9mm, 45acp, 57x28, 22wmr, 46x30, 762x25
- Rifle -> 556x45, 762x39, 762x51, 58x42
- Shotgun -> 12g
- Sniper -> 338, 50bmg, 30_06
- Heavy -> 50bmg (optional)

Edit AmmoMapping.java to adjust (check real TACZ ammo ids with /give tacz:ammo ...).

## Build
./gradlew build -> build/libs

## Dependencies
Forge 47.x, TACZ, Superb Warfare (both 1.20.1).

## Roadmap
1. Read SBW player ammo reserve (capability/data).
2. Hook TACZ reload (event or mixin) to take ammo from SBW reserve.
3. Map ammo ids via AmmoMapping.
4. Test solo + server.
