# Blockslinger

Arcade-style weapons for **Fabric 26.3**.

Aim with **right mouse**, fire with **left mouse**, reload with **R**.
Villagers flee from nearby gunshots. Build **Swagger** for style ranks and free ammo at SSS.

## Controls

| Input | Action |
|-------|--------|
| Right mouse (hold) | Aim — slows movement, tightens spread, FOV zoom |
| Left mouse | Fire (semi or full-auto depending on gun) |
| R | Reload (active reload: hit the **green zone** for +15% damage) |
| I (first-person, mag full) | Silent 52-tick gun inspection (+Swagger; cancels on fire, reload, sprint, or slot switch) |

## Guns

| Gun | Style | Mag | Cadence | Notes |
|-----|-------|-----|---------|-------|
| **Copper Kicker** | Starter pistol | 12 | 4 shots/s | Cheap, reliable |
| **Sheriff's Six-Shooter** | Heavy revolver | 6 | 1.7 shots/s | High damage, slow |
| **Silverfish Spitter** | SMG | 30 | 10 shots/s | Full-auto spray |
| **Creeper Chewer** | Shotgun | 6 | 1.1 shots/s | 9 pellets, short range |
| **Woodland Warden** | Assault rifle | 24 | 6.7 shots/s | Full-auto, long range |
| **Phantom Piercer** | Sniper | 5 | 0.7 shots/s | Pierces 3 targets, huge range |

## Weapon handling

Firing cadence is enforced per gun on the server (20 ticks per second). Hipfire has a wider shot cone than aiming; sprinting and jumping widen it further. Repeated fire adds spread, especially from the hip, and that bloom recovers when you pause. Recoil is also stronger when firing from the hip.

Tracers, muzzle smoke, and shot audio now share a right-hand muzzle origin rather than starting at the player's eyes. Shots converge toward the selected aim direction so moving the origin doesn't pull the crosshair off target.

This follows the per-weapon fire-rate and bullet-spread pattern exposed in the [Valve Source SDK weapon interface](https://github.com/ValveSoftware/source-sdk-2013/blob/master/src/game/shared/basecombatweapon_shared.h); the spread bloom is tuned for Blockslinger's own arcade pacing.

## Ammo

- **Copper Slug** — Copper Kicker, Silverfish Spitter
- **Iron Round** — Sheriff, Woodland Warden, Phantom Piercer
- **Creeper Shell** — Creeper Chewer
- **Bouncy Round** — put in **offhand** while reloading non-shell guns for ricocheting shots

## Quirk: Swagger

Hits, headshots, kills, and perfect reloads fill a style meter:

`D → C → B → A → S → SSS (SHOWTIME)`

Higher rank = more damage. At **SSS** ammo is free while the combo lives.
Decay is fast — keep landing hits.

## Weapon mastery

Earn a quiet advancement for each gun by defeating five hostile mobs with it. Progress is saved in Minecraft's Advancements screen.

## Survival & Creative

Works in both. Creative has infinite mag. Survival uses durability bar as ammo counter and consumes ammo items on reload.

## Art

Weapons use custom blocky models and pixel-art atlases, with separate sprites for ammunition.

## Build

```bash
./gradlew build
```

Requires Java 25+, Fabric Loader ≥0.20.1, Fabric API for 26.3.

Jar appears in `build/libs/`.

## Credits

Design and API research continued from Claude’s Fabric 26.x reference study
(item registration, payloads, hitscan, shot-triggered villager panic, active reload).
