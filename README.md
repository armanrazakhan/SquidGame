# SquidGame

A Paper Minecraft plugin that runs a full Squid Game inspired minigame flow with player IDs, hidden nametags, custom scoreboards, voting, multiple game modes, and a final spear fight.

## Features

- Player ID system with numbered nametags.
- Vanilla nametags hidden during play.
- Sidebar scoreboard with mode, phase, timer, status, alive count, region, ping, and server IP.
- Custom tab list names, header, and footer.
- Join locking after the game starts, while allowing existing players to rejoin.
- Vanilla join, quit, and death/kill messages disabled.
- Spawn, Rest Room, Red Light Green Light, Honeycomb, and Glass Bridge region display.
- Command blocks disabled.
- Mob spawning disabled in the game world.
- Advancement announcements disabled in the game world.
- Block breaking, placing, and non-combat PVP are blocked by plugin events while combat modes still use Survival.
- Configurable server name, server IP, Glass Bridge safety count, rewards, and optional BungeeCord transfer.

## Game Flow

1. Admin runs `/sg start`.
2. The current online players are locked into the game.
3. Players teleport to the Rest Room after a countdown.
4. Red Light Green Light starts.
5. Survivors vote to continue.
6. Dark Night PVP runs if the vote passes.
7. Honeycomb starts after the next countdown.
8. Survivors vote again.
9. Glass Bridge starts if the vote passes.
10. Survivors rest through the night.
11. The final spear fight begins.
12. The winner receives configured rewards and can be sent to spawn or a Bungee server.

## Modes

### Red Light Green Light

Players run during Green Light and must stop during Red Light. Moving during Red Light eliminates the player. The mode ends early when all participants have either finished or been eliminated.

### Dark Night

Players receive supplies, darkness is applied, and player combat is enabled for the night fight. Players are kept in Survival so combat works, but block breaking, placing, and non-combat PVP stay blocked by events. Deaths are counted and announced, then defeated players respawn at spawn with inventory, armor, and effects cleared.

### Honeycomb

Players memorize a random pattern, then recreate it in a GUI. Wrong clicks reduce chances. Too many mistakes or running out of time eliminates the player.

### Glass Bridge

Each bridge row has a safe side and unsafe side. Unsafe glass breaks and eliminates the player. Broken glass regenerates when the mode completes or resets. The final-safe count can be configured. Players receive Night Vision and Jump Boost II during the bridge, and Jump Boost is removed when they leave the bridge.

### Final Fight

The last finalists are mounted on tamed saddled horses during the intro, given diamond gear, then released for a thunderstorm spear fight. At `FIGHTTTTTTT`, horses are removed so players hit each other directly. Finalists stay in Survival mode, while block protection stays active through cancelled block events. The winner receives rewards from config.

Final Fight loadout:

- Full diamond armor with Protection II.
- Diamond Spear, implemented as a named trident.
- Spear enchantments:
  - Sharpness II
  - Lunge III / Wind Burst III where supported by the server API
- Tamed saddled horse for each finalist during the intro.
- Horses are removed at fight start so players hit each other directly.
- Any leftover Final Fight horses are cleaned up after the fight.

## Commands

| Command | Description |
| --- | --- |
| `/sg help` | Shows the command list. |
| `/sg reload` | Reloads config and refreshes scoreboard data. |
| `/sg start` | Starts the full game sequence. |
| `/sg mode 1` or `/mode 1` | Starts Red Light Green Light directly. |
| `/sg mode 2` or `/mode 2` | Starts Dark Night directly. |
| `/sg mode 3` or `/mode 3` | Starts Honeycomb directly. |
| `/sg mode 4` or `/mode 4` | Starts Glass Bridge directly. |
| `/sg gb <0-10>` | Sets the Glass Bridge final-safe survivor count. |
| `/sg pvpdebug` | Toggles PVP hit diagnostics for troubleshooting combat. |
| `/sg pvpstatus` | Shows current PVP state without needing to hit a player. |
| `/sg pvpon` | Forces the game world PVP flag on and reports whether Bukkit accepted it. |
| `/sg vote yes` | Votes yes during a continue vote. |
| `/sg vote no` | Votes no during a continue vote. |
| `/sgid random` | Randomizes online player IDs. |
| `/spec <player>` | Spectates an alive player after elimination. |

## Permissions

| Permission | Used For |
| --- | --- |
| `squidgame.reload` | `/sg reload` |
| `squidgame.start` | `/sg start` |
| `squidgame.mode` | `/sg mode`, `/mode`, `/sg gb` |
| `squidgame.playerid.random` | `/sgid random` |

## Config

```yml
server-name: "&c&lSquidGame"
server-ip: "devtest.arman"

glass-bridge-final-safe-survivors: 2

final-fight:
  teleport-winner-to-spawn: true
  bungee-server: ""
  reward-commands:
    - "say {player} won SquidGame"
```

### Config Notes

- `server-name` shows in the tab header.
- `server-ip` shows in the tab footer and scoreboard.
- `glass-bridge-final-safe-survivors` controls when Glass Bridge becomes safe:
  - `0`: disabled, everyone must pass normally.
  - `1-10`: unsafe glass turns off when that many alive players remain.
- `final-fight.teleport-winner-to-spawn` sends the winner to the main spawn after the ending.
- `final-fight.bungee-server` sends the winner to another BungeeCord server if set.
- `final-fight.reward-commands` are console commands. Placeholders: `{player}`, `{uuid}`.

Example reward:

```yml
final-fight:
  reward-commands:
    - "bal give {player} 100"
```

## World Setup

The plugin expects a world named `world`.

Important locations:

- Main spawn: `100 100 -198`
- Rest Room: `40.5 70 -44.5`
- Honeycomb spawn: `118 31 -31`
- Glass Bridge spawn: `91.5 37 56.5`
- Final Fight player 1: `85.5 92 20.5`
- Final Fight player 2: `101.5 92 20.5`

Important regions:

- Spawn: `111 110 -177` to `89 99 -218`
- Rest Room: `16 70 -25` to `63 95 -74`
- Red Light Green Light: `55 113 37` to `170 92 5`
- Honeycomb: `122 54 -9` to `78 30 -53`
- Glass Bridge: `70 47 128` to `113 -7 58`

## Build

Build the plugin with Maven:

```bash
mvn clean package
```

The jar will be created at:

```text
target/SquidGame-1.0.0.jar
```
