# QuietManhunt

A Minecraft Manhunt plugin for Paper 1.20.1 servers.

## Features

- GUI-based team selection (runners vs. hunters)
- Automatic village finder — teleports players to a fresh plains village each round
- Hunter headstart countdown with blindness/slowness
- Compass tracking across dimensions (Nether portal pointing when runner is in different world)
- **Ranked mode** — ban phase before each game where each team bans one item category
- Ban enforcement: blocked crafting, pickup, and periodic inventory scan
- Chat separation (Hunter / Runner prefixes)
- Turkish and English language support

## Requirements

- Paper 1.20.1 (or compatible fork)
- Java 17+

## Installation

1. Build the JAR: `./gradlew jar`
2. Copy `build/libs/QuietManhunt-1.0.jar` to your server's `plugins/` folder
3. Restart the server

## Commands

| Command | Permission | Description |
|---|---|---|
| `/quiet_manhunt` | `quiet.manhunt` (op) | Opens the Manhunt setup GUI |
| `/quietprepare` | `quiet.manhunt` (op) | Finds a plains village and teleports all players |
| `/quiet_random` | `quiet.manhunt` (op) | Picks a random runner and sets a headstart timer |
| `/ban <number>` | `quiet.ban` (default: true) | Bans a category during the ban phase |

## Configuration

`config.yml`:

```yaml
# Ban phase duration in seconds
ban-phase-duration: 45

# Possible headstart times (seconds) for /quiet_random
random-times: [0, 5, 10, 20, 30]

# How far (blocks) from the village center runners spawn
village-spawn-distance: 50

# Biome search radius (blocks) when looking for a plains village
biome-search-radius: 15000
```

## Ban Categories (Ranked Mode)

Swords, Axes, All Armor, Shield, Totem, Cooked Food, Bow & Arrow, Crossbow, Potions, Golden Apple, Beds, Enchanting Table, Boat, Elytra

## How a Round Works

1. `/quiet_manhunt` — assign runners and hunters, set options
2. Click **START** — if Auto Prepare is on, the plugin finds a plains village and teleports everyone
3. If Ranked Mode is on, a 45-second ban phase opens where each team bans one item category
4. If a headstart timer is set, hunters are blinded/slowed while runners get a head start
5. Hunters receive a compass that always points to the nearest runner (or the nearest portal if runner is in another dimension)
6. Game ends when the runner dies or kills the Ender Dragon

## Author

[QuietTone](https://github.com/quiettone)
