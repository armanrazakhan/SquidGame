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
  - `GlassBridgeMode`
- Registers commands:
  - `/squidgame` and `/sg`
  - `/mode`
  - `/sgid`
  - `/spec`
  - `/heal`
- Prints the startup banner after initialization.
- Calls `PluginManager.shutdown()` when the plugin disables.

## Managers

### `src/main/java/fun/arman/managers/PluginManager.java`

Main runtime coordinator for the whole SquidGame flow.

Responsibilities:

- Owns feature instances:
  - `GameWorldFeature`
  - `PlayerIdFeature`
  - `RedLightGreenLightMode`
  - `GlassBridgeMode`
  - `ScoreboardFeature`
- Tracks active game players and join locking after `/sg start`.
- Runs configurable auto-start when the lobby reaches the configured player count.
- Runs the overall game sequence:
  - Start countdown
  - Rest Room teleport
  - Rest Room system dialogue
  - Red Light Green Light launch
  - Post-RLGL vote
  - Shape Cutting Honeycomb phase
  - Post-honeycomb vote and next countdown
  - Dark Night PVP phase
  - Glass Bridge phase
  - Post-Glass Bridge night/rest sequence
  - Final spear fight
  - Winner reward/teleport/Bungee handoff
- Handles vote GUI clicks.
- Tracks vote state and majority results.
- Tracks night PVP deaths.
- Tracks post-death respawn cleanup for every death in the game world and sends eliminated players to the Rest Room in Spectator mode.
- Forces active Dark Night and Final Fight combat participants back to Survival when combat starts, during combat ticks, and when damage is processed.
- Runs an every-tick combat PVP enforcer while Dark Night or Final Fight combat is active.
- Uses event-based PVP protection: combat hits are allowed during Dark Night/Final Fight and cancelled outside those phases.
- Applies fallback combat damage if the server/world still reports PVP disabled during an active combat hit.
- Removes dropped item entities from the game world every 15 seconds.
- Tracks Dark Night preparing/PVP state for scoreboard display.
- Runs Dark Night ambience, Night Hunter zombie spawns, low-health Regeneration I support, and darkness/blindness cleanup.
- Plays lightning effects when Dark Night deaths are recorded.
- Tracks honeycomb state:
  - Assigned Honeycomb shape per player
  - Mistakes per player
  - Correct slots per player
  - Completed players
  - Eliminated players
- Updates tab list names:
  - Normal: `#ID PlayerName`
  - Alive: green `[ALIVE] PlayerName`
  - Finished: blue `[SAFE] PlayerName`
  - Eliminated/out: gray `[OUT] PlayerName`
  - Honeycomb shapes: `[CIRCLE]`, `[TRI]`, `[STAR]`, `[UMBRELLA]`
  - Glass Bridge final-safe: purple `[FINAL] PlayerName`
  - Vote pending: `[--] PlayerName`
  - Voted yes: blue `[YES] PlayerName`
  - Voted no: red `[NO] PlayerName`
- Updates tab header/footer:
  - Header uses configurable `server-name`
  - Footer uses configurable `server-ip`
- Exposes generic scoreboard display data:
  - Current mode
  - Current phase
  - Timer
  - Player status
  - Alive count
- Keeps world PVP enabled and uses event cancellation to block non-combat PVP outside active combat phases.
- Delegates Glass Bridge movement, elimination, rejoin, and status to `GlassBridgeMode`.
- Runs the final fight setup:
  - 11 second countdown after the Glass Bridge morning dialogue
  - Mounts the final two players on tamed saddled horses during the intro
  - Gives final fight armor and spear
  - Uses Survival mode during Dark Night and Final Fight combat so attacks work
  - Keeps block break/place protection active while combat players are in Survival
  - Re-applies Survival during combat if another phase or plugin changes a combat player to Adventure
  - Freezes players/horses until the fight countdown ends
  - Enables PVP only during the final fight
  - Removes Final Fight horses at `FIGHTTTTTTT` so players hit each other directly
  - Cleans up any leftover named Final Fight horses during fight cleanup, direct mode reset, and shutdown
  - Uses normal vanilla player-vs-player damage during the fight
  - Runs fight commentary/music and storm/night ambience
  - Handles winner rewards and optional Bungee transfer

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
- Disables the vanilla quit message.
- Disables vanilla death/kill messages.
- Sends joins/quits into `PluginManager`.
- Sends inventory clicks into `PluginManager` for vote and honeycomb GUIs.
- Sends deaths into `PluginManager` for game-world Spectator Rest Room cleanup and mode death tracking.
- Sends movement/dismount events into `PluginManager` so final fight finalists stay mounted before combat starts.
- Forces respawn location to the Rest Room when available.
- Lets `PluginManager` apply post-respawn cleanup for game-world deaths.
- Refreshes the player's ID nametag after respawn.

### `src/main/java/fun/arman/features/gameworld/GameWorldProtectionListener.java`

Protects the game world from unwanted edits and damage.

Responsibilities:

- Cancels block break/place in the game world for every player.
- Cancels fall damage in the game world.
- Cancels player-vs-player damage in the game world outside active combat phases.
- Allows player-vs-player damage during Dark Night and Final Fight.
- Applies fallback damage during active combat if the server/world PVP flag refuses to enable.
- Cancels non-custom creature spawns in the game world.
- Cancels command block placement, command block execution, and command minecart spawning/execution.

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
- `/sg mode 2`
  - Starts Dark Night directly.
- `/sg mode 3`
  - Starts Honeycomb directly.
- `/sg mode 4`
  - Starts Glass Bridge directly.
- `/sg gb <0-10>`
  - Sets the Glass Bridge final-safe survivor count in `config.yml`.
  - `0` means every player must pass on their own.
  - `1-10` means unsafe glass turns off when that many alive players remain.
- `/sg vote yes`
  - Votes yes during an active vote.
- `/sg vote no`
  - Votes no during an active vote.

Permissions used:

- `squidgame.reload`
- `squidgame.start`
- `squidgame.mode`
  - Also used by `/sg gb <0-10>`.
- `squidgame.heal`

### `src/main/java/fun/arman/commands/ModeCommand.java`

Root shortcut command for starting modes directly.

Subcommands:

- `/mode 1`
  - Starts Red Light Green Light.
- `/mode 2`
  - Starts Dark Night.
- `/mode 3`
  - Starts Honeycomb.
- `/mode 4`
  - Starts Glass Bridge.

Permission:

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

### `src/main/java/fun/arman/commands/HealCommand.java`

Executor for `/heal [player]`.

- Heals the sender when no target is provided.
- Heals a named online player when a target is provided.
- Requires `squidgame.heal`.

## Features

### `src/main/java/fun/arman/features/gameworld/GameWorldFeature.java`

Central world/region utility.

Responsibilities:

- Defines the main game world name: `world`.
- Defines core teleport points:
  - Main spawn: `100 100 -198`
  - Rest Room: `40.5 70 -44.5`
  - Honeycomb spawn: `118 31 -31`
  - Glass Bridge spawn: `91.5 37 56.5`
- Applies world rules:
  - PVP off by default
  - Mob spawning off
  - Advancement announcements off
- Teleports players to spawn/rest room.
- Detects region names for scoreboard display:
  - `Spawn`
  - `Rest Room`
  - `Red Light Green Light`
  - `Shape Cutting Honeycomb`
  - `Glass Bridge`
  - `null` for outside known regions

Important region boxes:

- Spawn: `111 110 -177` to `89 99 -218`
- Rest Room: `16 70 -25` to `63 95 -74`
- Red Light Green Light: `55 113 37` to `170 92 5`
- Shape Cutting Honeycomb: `122 54 -9` to `78 30 -53`
- Glass Bridge: `70 47 128` to `113 -7 58`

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
- Tab header uses `server-name`; tab footer uses `server-ip`.

This scoreboard is intentionally mode-agnostic. New modes should expose status through `PluginManager` or a future shared mode interface rather than hardcoding one mode into the scoreboard.

### `src/main/java/fun/arman/features/redlightgreenlight/RedLightGreenLightMode.java`

Red Light Green Light mode implementation.

Responsibilities:

- Teleports players to the RLGL start area.
- Runs a 10 second RLGL countdown.
- Builds/removes the starting barrier.
- Alternates red/green light phases.
- Eliminates players who move during red light.
- Allows camera movement during Red Light by default through `red-light-green-light.allow-camera-move`.
- Applies a configurable Red Light stop grace through `red-light-green-light.red-light-grace-enabled` and `red-light-green-light.red-light-grace-seconds`.
- Shows a locked slot-1 wool indicator: green wool during Green Light and red wool during Red Light.
- Swaps the doll head display through saved structure templates:
  - `minecraft:doll_head_1` during Green Light.
  - `minecraft:doll_head_2` during Red Light.
- Redraws the blackboard alive counter as a two-digit seven-segment block display.
- Gives lagging players short Speed boosts during Green Light as a catch-up mechanic.
- Freezes players who finish.
- Auto-finishes the last alive unfinished player if everyone else is eliminated.
- Ends immediately when all participants have either finished or been eliminated.
- Sends eliminated players to Spectator mode in the Rest Room with inventory and armor cleared.
- Handles rejoin during active RLGL.
- Sends round results to `PluginManager.handleRedLightGreenLightComplete()`.

Important coordinates:

- Start: `59.5 92 18.5`
- Finish zone: X `162-170`, Y `90-95`, Z `5-37`
- Barrier plane: X `64`, Y `92-113`, Z `5-37`
- Doll head replacement area: `164 103 23` to `167 103 19`
- Blackboard alive counter area: `46 94 -25` to `33 88 -25`
- Blackboard tens digit: `43 93 -25` to `41 89 -25`
- Blackboard ones digit: `39 93 -25` to `36 89 -25`

### `src/main/java/fun/arman/features/glassbridge/GlassBridgeMode.java`

Glass Bridge mode implementation.

Responsibilities:

- Teleports active participants to the Glass Bridge spawn.
- Randomly picks a safe left/right side for every bridge row and stores it in memory.
- Reads final-safe survivor count from `glass-bridge-final-safe-survivors`.
- Detects player movement inside the Glass Bridge region.
- Checks stepped glass blocks against the safe side for that row.
- Breaks nearby glass and eliminates players who step on unsafe glass.
- Stores broken glass block data and regenerates it when the mode completes or resets.
- Marks players complete when they reach the finish end of the bridge.
- Disables unsafe-glass validation immediately once the configured final-safe alive count is reached.
- If final-safe is active, players who fall/void are completed and sent to the Rest Room instead of dying.
- Ignores eliminated players for bridge checks.
- Gives participants Night Vision and Jump Boost II when the mode starts or when alive players rejoin.
- Removes Jump Boost when players leave Glass Bridge or when the mode completes/stops.
- Plays lightning/effects when a participant is eliminated or dies during the mode.
- Handles rejoin during active Glass Bridge:
  - Alive players return to their previous Glass Bridge location when possible.
  - Eliminated players return to the Rest Room in Spectator mode with inventory and armor cleared.
  - Completed players return to the Rest Room.
- Reports completion back to `PluginManager.handleGlassBridgeComplete()`.

Important coordinates:

- Spawn: `91.5 37 56.5`
- Full region: `70 47 128` to `113 -7 58`
- Finish end: Z `124-128` inside the full region
- Fall/elimination area: Y `-7-28` inside the full region
- Row depth: 2 blocks, matching the 2x2 glass step layout

## User Documentation

### `README.md`

Normal-user plugin guide.

Responsibilities:

- Explains features and game flow.
- Lists modes and commands.
- Lists permissions.
- Explains config keys and reward placeholders.
- Provides world setup coordinates and build instructions.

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
  - `mode`
  - `sgid`
  - `spec`

### `src/main/resources/config.yml`

Runtime config defaults.

Current setting:

- `server-name`: displayed as the tab header.
- `server-ip`: displayed on the scoreboard and tab footer.
- `auto-start.enabled`: enables the lobby auto-start flow.
- `auto-start.min-players`: player count required to start the auto-start countdown.
- `auto-start.countdown-seconds`: join window before the game locks and starts.
- `red-light-green-light.allow-camera-move`: controls whether Red Light camera movement is allowed.
- `red-light-green-light.red-light-grace-enabled`: toggles the Red Light stop grace.
- `red-light-green-light.red-light-grace-seconds`: grace window duration; default `1.2`.
- `glass-bridge-final-safe-survivors`: controls when Glass Bridge unsafe glass turns off.
  - Default: `2`
  - `0`: disabled; everyone must pass on their own.
  - `1-10`: unsafe glass turns off when that many alive players remain.
- `final-fight.teleport-winner-to-spawn`: teleports the winner to the game spawn after reward messages.
- `final-fight.bungee-server`: optional BungeeCord server name to send the winner to after the game.
- `final-fight.reward-commands`: console commands run for the winner.
  - Placeholders: `{player}`, `{uuid}`

### `src/main/resources/maps/test`

Bundled map/resource placeholder.

Current code does not actively load this file.

## Current Game Flow

1. Admin runs `/sg start`, or auto-start begins when the configured player count is reached.
2. Game locks joins to only current players after the manual start or auto-start join window.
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
    - Shape Cutting Honeycomb starts after the next countdown.
13. Honeycomb:
    - Players are evenly assigned Circle, Triangle, Star, or Umbrella.
    - Players memorize their assigned shape.
    - The Honeycomb GUI uses 54 slots, with shape/chance status in slot 53.
    - Sweaty hands slightly shake player aim during the timer.
    - Players recreate it in a GUI.
    - More than 3 mistakes eliminates the player.
    - Timeout eliminates unfinished players.
    - Eliminated players are sent to Spectator mode in the Rest Room with inventory and armor cleared.
14. Survivors return to Rest Room.
15. Vote GUI asks whether to continue to the next game.
16. If the post-honeycomb vote yes wins:
    - Dark Night PVP sequence starts.
17. Dark Night:
    - Players receive bread and stick.
    - PVP is enabled for 60 seconds.
    - Darkness and blindness effects are applied.
    - Low-health fighters receive short Regeneration I pulses.
    - Night Hunter zombies and scary ambient sounds run during the fight.
    - Deaths are counted.
    - With only one active player, the Night Fight still starts for testing instead of instantly ending.
18. After Dark Night:
    - PVP is disabled.
    - Results are announced.
    - Players lose hunger, sticks are removed, bread is given.
    - A 20 second countdown starts.
    - Glass Bridge starts.
19. Glass Bridge:
    - Players choose between left/right glass each row.
    - Players receive Night Vision and Jump Boost II.
    - Wrong glass breaks and eliminates the player.
    - When the configured final-safe survivor count is reached, all glass becomes safe silently.
    - If a final-safe player falls, the remaining alive bridge players are sent to Rest Room.
    - Players who reach the finish are marked complete.
20. Glass Bridge survivors return to Rest Room.
21. Survivors receive an enchanted golden apple.
22. World time is set to night and survivors see `Please sleep to continue`.
23. When day arrives, the morning dialogue runs and leads into the final game.
24. Final Fight:
    - Starts 11 seconds after the morning dialogue says the game will continue.
    - Finalist 1 teleports to `85.5 92 20.5`, facing east.
    - Finalist 2 teleports to `101.5 92 20.5`, facing west.
    - Each finalist receives full Protection II diamond armor and a named Diamond Spear.
    - Each finalist is mounted on a tamed saddled horse during the intro.
    - Players and horses are frozen through the intro dialogue and 5 second countdown.
    - PVP turns on at `FIGHTTTTTTT`.
    - Horses are removed at fight start so finalists fight on foot.
    - Player-vs-player hits use normal vanilla damage.
    - Weather becomes thunderstorm and time becomes night.
    - Commentary/music runs during combat.
    - On death, 100 lightning effects strike around the survivor.
    - Weather clears, time moves to sunset, win messages play, rewards run, and the winner is teleported/transferred according to config.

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
