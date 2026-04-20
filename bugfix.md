# SquidGame Bug Fix Log

This file tracks bugs and behavior fixes made during development.

## Fixed Bugs

- Disabled vanilla join messages.
- Disabled vanilla quit messages.
- Blocked new players from joining after `/sg start`, while allowing existing game players to rejoin.
- Fixed `/sg start` so it waits 15 seconds before teleporting players to the Rest Room.
- Fixed `/sg start` so it does not instantly start Red Light Green Light.
- Fixed player region display so players outside known regions show `null`.
- Fixed spawn and Rest Room teleport behavior.
- Removed the NPC system after it was no longer wanted.
- Fixed Red Light Green Light completion messages being sent multiple times.
- Changed system message prefix format to `&c[SYSTEM] &f`.
- Fixed Dark Night PVP so world PVP is enabled only during that phase.
- Fixed Dark Night scoreboard state by tracking preparing and active PVP phases separately.
- Fixed Dark Night combat by switching players to Survival during the fight while block protection remains active.
- Confirmed block break/place protection remains active while Dark Night and Final Fight use Survival for combat.
- Added lightning effects for Dark Night deaths.
- Fixed Honeycomb so each round gets a fresh random pattern, and the preview/game GUI share the same pattern.
- Fixed Honeycomb mistake tracking and elimination behavior.
- Changed eliminated Honeycomb players to Survival at spawn with inventory and armor cleared.
- Fixed Red Light Green Light so it ends early when all participants finish or are eliminated.
- Changed eliminated Red Light Green Light players to Survival at spawn with inventory and armor cleared.
- Disabled advancement announcements in the game world.
- Disabled command block placement, command block execution, and command minecart spawning/execution.
- Fixed Glass Bridge final-safe behavior so unsafe glass turns off at the configured survivor count.
- Added `/sg gb <0-10>` and config support for Glass Bridge final-safe survivor count.
- Fixed Glass Bridge final-safe fall/void behavior so protected finalists are sent to Rest Room instead of dying.
- Added Night Vision for players entering Glass Bridge.
- Added Jump Boost II for players entering or rejoining Glass Bridge.
- Documented Glass Bridge Night Vision and Jump Boost II behavior in README and developer guide.
- Added lightning/effects for Glass Bridge eliminations and deaths.
- Changed eliminated Glass Bridge players to Survival at spawn with inventory and armor cleared.
- Fixed Glass Bridge broken glass so it regenerates after the mode completes or resets.
- Improved tab list header/footer, names, and mode statuses.
- Added configurable tab header server name and tab footer server IP.
- Added Final Fight flow after Glass Bridge morning dialogue.
- Fixed Final Fight combat by switching finalists to Survival while keeping block break/place protection active.
- Added an extra Survival-mode enforcement when Final Fight releases players at `FIGHTTTTTTT`.
- Fixed combat damage handling so Dark Night and Final Fight explicitly allow melee and projectile/trident PVP.
- Fixed mounted Final Fight hits by redirecting damage from the horse hitbox to the rider and forcing combat damage uncancelled during active PVP phases.
- Stabilized Final Fight horse combat by blocking active-fight dismounts and adding a short cooldown to horse-hit damage redirects.
- Fixed Dark Night and Final Fight death respawns so defeated players are forced to Survival at spawn with inventory, armor, and potion effects cleared.
- Documented Final Fight horse hitbox redirection, dismount blocking, and death cleanup behavior.
- Enabled friendly fire on the hidden-nametag scoreboard team so scoreboard teams cannot block PVP.
- Added Final Fight horses, gear, intro countdown, PVP enabling, weather, music, commentary, win messages, rewards, spawn teleport, and optional Bungee transfer.
- Cleared the winner's inventory and armor after Final Fight ends.
- Added startup console banner.
- Added user-facing `README.md`.
- Added GitHub Actions Maven build workflow.
