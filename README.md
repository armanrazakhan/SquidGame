# SquidGame

A Paper Minecraft plugin that runs a full Squid Game inspired minigame flow with player IDs, hidden nametags, custom scoreboards, voting, multiple game modes, and a final spear fight.

## Features
 
- Player ID system with numbered nametags.
- Vanilla nametags hidden during play.
- Sidebar scoreboard with mode, phase, timer, status, alive count, region, ping, and server IP.
- Custom tab list names, header, and footer.
- Auto-start at 35 players with a 60 second join window, configurable in `config.yml`.
- Join locking after the game starts, while allowing existing players to rejoin.
- Vanilla join, quit, and death/kill messages disabled.
- Spawn, Rest Room, Red Light Green Light, Honeycomb, and Glass Bridge region display.
- Command blocks disabled.
- Mob spawning disabled in the game world.
- Advancement announcements disabled in the game world.
- Fall damage disabled in the game world.
- Block breaking, placing, and non-combat PVP are blocked by plugin events while combat modes still use Survival.
- Deaths and eliminations send players to the Rest Room in Spectator mode, with inventory, armor, and effects cleared.
- Configurable server name, server IP, Glass Bridge safety count, rewards, and optional BungeeCord transfer.

## Game Flow

1. Admin runs `/sg start`.
2. The current online players are locked into the game.
3. Players teleport to the Rest Room after a countdown.
4. Red Light Green Light starts.
5. Survivors vote to continue.
6. Honeycomb starts after the next countdown if the vote passes.
7. Survivors vote again.
8. Dark Night PVP runs if the vote passes.
9. Glass Bridge starts after Dark Night.
10. Survivors rest through the night.
11. The final spear fight begins.
12. The winner receives configured rewards and can be sent to spawn or a Bungee server.

## Modes

### Red Light Green Light

Players run during Green Light and must stop during Red Light. When Red Light starts, players get a configurable 1.2 second stop grace before movement elimination. Moving after that window eliminates the player with lightning and explosion sounds. Camera movement during Red Light is allowed by default and can be toggled in config. Slot 1 shows green wool during Green Light and red wool during Red Light, and the indicator cannot be moved or thrown. Slow players receive short catch-up Speed boosts during Green Light. The mode ends early when all participants have either finished or been eliminated.

The RLGL map display also updates during play. The doll head swaps between the saved templates `minecraft:doll_head_1` for Green Light and `minecraft:doll_head_2` for Red Light. The blackboard draws the live alive-player count as a two-digit seven-segment display.

### Dark Night

Players receive supplies, darkness/blindness is applied, and player combat is enabled for the night fight. Players are kept in Survival so combat works, but block breaking, placing, and non-combat PVP stay blocked by events. Low-health players receive short Regeneration I pulses, scary ambience plays, and Night Hunter zombies spawn around fighters. Deaths are counted and announced, then defeated players become Spectators in the Rest Room with inventory, armor, and effects cleared. The night fight still starts normally when testing with only one active player.

### Honeycomb

Players receive one of four shapes: Circle, Triangle, Star, or Umbrella. Shapes are distributed evenly across active players, so 40 players gives 10 players each shape. Players memorize their assigned shape, then recreate it in a 54-slot GUI with shape/chance status in slot 53. A sweaty-hands effect slightly shakes player aim during the round. Wrong clicks reduce chances. Too many mistakes or running out of time eliminates the player to Spectator mode in the Rest Room.

### Glass Bridge

Each bridge row has a safe side and unsafe side. Unsafe glass breaks and eliminates the player. Broken glass regenerates when the mode completes or resets. The final-safe count can be configured and now works silently, without announcing that the glass became safe. If one of the final-safe players falls, remaining alive bridge players are pulled to the Rest Room. Players receive Night Vision and Jump Boost II during the bridge, and Jump Boost is removed when they leave the bridge.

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
| `/sg vote yes` | Votes yes during a continue vote. |
| `/sg vote no` | Votes no during a continue vote. |
| `/sgid random` | Randomizes online player IDs. |
| `/spec <player>` | Spectates an alive player after elimination. |
| `/heal [player]` | Heals yourself or another player. |

## Permissions

| Permission | Used For |
| --- | --- |
| `squidgame.reload` | `/sg reload` |
| `squidgame.start` | `/sg start` |
| `squidgame.mode` | `/sg mode`, `/mode`, `/sg gb` |
| `squidgame.playerid.random` | `/sgid random` |
| `squidgame.heal` | `/heal` |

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
- `auto-start.enabled`, `auto-start.min-players`, and `auto-start.countdown-seconds` control lobby auto-start.
- `red-light-green-light.allow-camera-move` controls whether players may look around during Red Light.
- `red-light-green-light.red-light-grace-enabled` and `red-light-green-light.red-light-grace-seconds` control the Red Light stop grace.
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

Red Light Green Light display locations:

- Doll head replacement area: `164 103 23` to `167 103 19`
- Green Light doll template: `minecraft:doll_head_1`
- Red Light doll template: `minecraft:doll_head_2`
- Blackboard alive counter area: `46 94 -25` to `33 88 -25`
- Tens digit: `43 93 -25` to `41 89 -25`
- Ones digit: `39 93 -25` to `36 89 -25`

## Build

Build the plugin with Maven:

```bash
mvn clean package
```

The jar will be created at:

```text
target/SquidGame-1.0.0.jar
```
