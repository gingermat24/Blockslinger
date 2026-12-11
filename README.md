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
| Sneak + R (mag full) | 90-tick gun inspection (+Swagger; cancels on fire, reload, sprint, or slot switch) |

## Guns

| Gun | Style | Mag | Notes |
|-----|-------|-----|-------|
| **Copper Kicker** | Starter pistol | 12 | Cheap, reliable |
| **Sheriff's Six-Shooter** | Heavy revolver | 6 | High damage, slow |
| **Silverfish Spitter** | SMG | 30 | Full-auto spray |
| **Creeper Chewer** | Shotgun | 6 | 9 pellets, short range |
| **Woodland Warden** | Assault rifle | 24 | Full-auto, long range |
| **Phantom Piercer** | Sniper | 5 | Pierces 3 targets, huge range |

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
