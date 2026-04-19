# SquidGame Developer Guide

This guide maps the current plugin structure and explains what each manager, listener, command, feature, and resource file is responsible for.

## Entry Point

### `src/main/java/fun/arman/SquidGame.java`

Main Paper plugin class.

- Creates the plugin data folder and loads `config.yml`.
- Initializes `PluginManager`.
- Registers listeners:
  - `PlayerListener`
  - `GameWorldProtectionListener`
  - `RedLightGreenLightMode`
- Registers commands:
  - `/squidgame` and `/sg`
  - `/sgid`
  - `/spec`
- Calls `PluginManager.shutdown()` when the plugin disables.

## Managers

### `src/main/java/fun/arman/managers/PluginManager.java`

Main runtime coordinator for the whole SquidGame flow.

Responsibilities:

- Owns feature instances:
  - `GameWorldFeature`
  - `PlayerIdFeature`
  - `RedLightGreenLightMode`
  - `ScoreboardFeature`
- Tracks active game players and join locking after `/sg start`.
- Runs the overall game sequence:
  - Start countdown
  - Rest Room teleport
  - Rest Room system dialogue
  - Red Light Green Light launch
  - Post-RLGL vote
  - Dark Night PVP phase
  - Shape Cutting Honeycomb phase
  - Post-honeycomb vote and next countdown
- Handles vote GUI clicks.
- Tracks vote state and majority results.
- Tracks night PVP deaths.
- Tracks honeycomb state:
  - Mistakes per player
  - Correct slots per player
  - Completed players
  - Eliminated players
- Updates tab list names:
  - Normal: `#ID PlayerName`
  - Vote pending: `[--] PlayerName`
  - Voted yes: blue `[YES] PlayerName`
  - Voted no: red `[NO] PlayerName`
- Exposes generic scoreboard display data:
  - Current mode
  - Current phase
  - Timer
  - Player status
  - Alive count
- Temporarily enables world PVP during Dark Night only.

Important note: this class is currently large and owns several mode flows. Future modes should eventually be moved into separate feature classes to keep this manager smaller.

### `src/main/java/fun/arman/managers/ScoreboardManager.java`

Legacy scoreboard/tab manager.

- Not currently wired in `SquidGame.java`.
- Uses old reflection/NMS tab header code.
- Superseded by `features/scoreboard/ScoreboardFeature.java`.
- Safe to remove later after confirming nothing references it.

## Listeners

### `src/main/java/fun/arman/listeners/PlayerListener.java`

Central player event listener.

Responsibilities:

- Blocks new players from joining after the game starts, while allowing existing game players to rejoin.
- Disables the vanilla join message.
- Sends joins/quits into `PluginManager`.
- Sends inventory clicks into `PluginManager` for vote and honeycomb GUIs.
- Sends deaths into `PluginManager` for Dark Night death tracking.
- Forces respawn location to the game spawn when available.
- Refreshes the player's ID nametag after respawn.

### `src/main/java/fun/arman/features/gameworld/GameWorldProtectionListener.java`

Protects the game world from unwanted edits and damage.

Responsibilities:

- Cancels block break/place in the game world unless the bypass player is `BrokenHearts`.
- Cancels player-vs-player damage in the game world except during Dark Night PVP.
- Cancels non-custom creature spawns in the game world.

## Commands

### `src/main/java/fun/arman/commands/SquidGameCommand.java`

Main `/squidgame` command executor. Alias: `/sg`.

Subcommands:

- `/sg help`
  - Shows command help.
- `/sg reload`
  - Reloads config and refreshes scoreboard.
- `/sg start`
  - Starts the main SquidGame sequence with a 15 second countdown.
- `/sg mode 1`
  - Starts Red Light Green Light directly.
- `/sg vote yes`
  - Votes yes during an active vote.
- `/sg vote no`
  - Votes no during an active vote.

Permissions used:

- `squidgame.reload`
- `squidgame.start`
- `squidgame.mode`

### `src/main/java/fun/arman/commands/PlayerIdCommand.java`

Executor for `/sgid`.

Subcommands:

- `/sgid random`
  - Randomizes online player IDs.

Permission:

- `squidgame.playerid.random`

### `src/main/java/fun/arman/commands/SpectatorCommand.java`

Executor for `/spec <player>`.

Responsibilities:

- Allows eliminated spectators to spectate an alive player during Red Light Green Light.
- Delegates actual validation/teleporting to `PluginManager.spectatePlayer()`.

## Features

### `src/main/java/fun/arman/features/gameworld/GameWorldFeature.java`

Central world/region utility.

Responsibilities:

- Defines the main game world name: `world`.
- Defines core teleport points:
  - Main spawn: `100 100 -198`
  - Rest Room: `40.5 70 -44.5`
  - Honeycomb spawn: `118 31 -31`
- Applies world rules:
  - PVP off by default
  - Mob spawning off
- Teleports players to spawn/rest room.
- Detects region names for scoreboard display:
  - `Spawn`
  - `Rest Room`
  - `Red Light Green Light`
  - `Shape Cutting Honeycomb`
  - `null` for outside known regions

Important region boxes:

- Spawn: `111 110 -177` to `89 99 -218`
- Rest Room: `16 70 -25` to `63 95 -74`
- Red Light Green Light: `55 113 37` to `170 92 5`
- Shape Cutting Honeycomb: `122 54 -9` to `78 30 -53`

### `src/main/java/fun/arman/features/playerid/PlayerIdFeature.java`

Assigns and displays player numbers.

Responsibilities:

- Gives each player an ID from `1` to `50`.
- Randomizes IDs for online players.
- Enforces max server size of 50.
- Creates ID-only nametag markers above players.
- Removes/refreshes nametag markers on quit/respawn/scoreboard update.

### `src/main/java/fun/arman/features/scoreboard/ScoreboardFeature.java`

Current active sidebar scoreboard and tab refresh feature.

Responsibilities:

- Applies a per-player scoreboard.
- Hides vanilla player nametags via scoreboard teams.
- Refreshes ID-only nametags.
- Refreshes tab names through `PluginManager.updateTabList()`.
- Displays generic game state:
  - Player name
  - Player ID
  - Mode
  - Phase
  - Timer
  - Status
  - Alive count
  - Region
  - Ping
  - Server IP from config

This scoreboard is intentionally mode-agnostic. New modes should expose status through `PluginManager` or a future shared mode interface rather than hardcoding one mode into the scoreboard.

### `src/main/java/fun/arman/features/redlightgreenlight/RedLightGreenLightMode.java`

Red Light Green Light mode implementation.

Responsibilities:

- Teleports players to the RLGL start area.
- Runs a 10 second RLGL countdown.
- Builds/removes the starting barrier.
- Alternates red/green light phases.
- Eliminates players who move during red light.
- Freezes players who finish.
- Sends eliminated players to spectator mode/rest room.
- Handles rejoin during active RLGL.
- Sends round results to `PluginManager.handleRedLightGreenLightComplete()`.

Important coordinates:

- Start: `59.5 92 18.5`
- Finish zone: X `162-170`, Y `90-95`, Z `5-37`
- Barrier plane: X `64`, Y `92-113`, Z `5-37`

## Utilities

### `src/main/java/fun/arman/utils/Utils.java`

Shared helper methods.

Responsibilities:

- Colorize `&` color codes.
- Get player ping.
- Format ping text.
- Split long scoreboard text into prefix/suffix-safe pieces.
- Send titles.
- Send actionbar messages.

## Resources

### `src/main/resources/plugin.yml`

Paper plugin descriptor.

Contains:

- Plugin main class
- Version/name/author
- API version
- Registered commands:
  - `squidgame` with alias `sg`
  - `sgid`
  - `spec`

### `src/main/resources/config.yml`

Runtime config defaults.

Current setting:

- `server-ip`: displayed on the scoreboard.

### `src/main/resources/maps/test`

Bundled map/resource placeholder.

Current code does not actively load this file.

## Current Game Flow

1. Admin runs `/sg start`.
2. Game locks joins to only current players.
3. 15 second countdown.
4. Players teleport to Rest Room.
5. System rules are announced.
6. Players lose hunger and receive bread.
7. 30 second countdown to Red Light Green Light.
8. Red Light Green Light runs.
9. Survivors return to Rest Room.
10. Vote GUI asks whether to continue.
11. If vote no wins:
    - Players are sent to spawn.
    - Game unlocks.
12. If vote yes wins:
    - Dark Night PVP sequence starts.
13. Dark Night:
    - Players receive bread and stick.
    - PVP is enabled for 60 seconds.
    - Darkness effect is applied.
    - Deaths are counted.
14. After Dark Night:
    - PVP is disabled.
    - Results are announced.
    - Players lose hunger, sticks are removed, bread is given.
15. Shape Cutting Honeycomb starts after the next countdown.
16. Honeycomb:
    - Players memorize a pattern.
    - Players recreate it in a GUI.
    - More than 3 mistakes eliminates the player.
    - Timeout eliminates unfinished players.
17. Survivors return to Rest Room.
18. Vote GUI asks whether to continue to the next game.

## Adding A New Mode

Recommended pattern:

1. Create a new feature class under `src/main/java/fun/arman/features/<mode>/`.
2. Keep mode-specific state inside that feature, not in `PluginManager`, if possible.
3. Add a start method that accepts the participating player UUIDs.
4. Report completion back to `PluginManager`.
5. Add generic scoreboard values through `PluginManager` or a future `GameModeStatus` interface.
6. Avoid hardcoding the new mode into `ScoreboardFeature`.

## Known Cleanup Ideas

- Split `PluginManager` into smaller phase/mode coordinators.
- Remove legacy `managers/ScoreboardManager.java` if confirmed unused.
- Move Honeycomb GUI logic into a dedicated `HoneycombMode` class.
- Move Dark Night logic into a dedicated `DarkNightMode` class.
- Add a shared interface for mode status: mode name, phase, time left, player status, alive count.
