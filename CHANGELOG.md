# LifeWars

This update closes several item and command exploits, moves the ban system onto UUIDs so eliminations survive name changes, modernises the login handling, and includes a broad cleanup of the codebase.

## Security Fixes

* **Heart Duplication**: Hearts are no longer identified by their display name. Previously any renamed Nether Star matching the configured heart name counted as a real heart, allowing unlimited free health. Hearts are now verified by a persistent data tag that cannot be forged in survival.
* **Withdraw Overflow**: Fixed an integer overflow in `/withdraw` that let large amounts wrap around to a negative value, granting max health instead of removing it while also producing an enormous heart stack. Withdraw amounts are now range-checked before use.
* **Double Heart Consumption**: Fixed right-clicking firing the heart handler twice, once per hand, which consumed two hearts for a single use.

## Major Features

* **UUID Ban Storage**: Eliminated players are now stored by UUID instead of name, so bans persist across name changes.
* **Automatic Ban Migration**: Existing name-based entries in `BannedPlayers.yml` are converted to UUIDs on startup, with each conversion logged.
* **Legacy Heart Conversion**: Older untagged hearts are upgraded automatically on join and on use, verified by both name and lore so renamed items cannot qualify. Controlled by the new `gameplay.convertLegacyHearts` setting.

## Core Improvements

* **Ban Lookups**: Banned players are held in memory instead of re-reading the file on every login.
* **Login Handling**: Migrated the ban check to the modern connection validation event, which rejects eliminated players earlier in the connection process.
* **Recipe Materials**: Replaced a full scan of every material per recipe token with a direct lookup.
* **Message Handling**: Consolidated duplicate message and item-name helpers into a single set of methods.
* **Shared Interaction Checks**: Extracted the duplicated right-click validation shared by the heart and revive book handlers.
* **Build Warnings**: Enabled full compiler linting; the project now builds without warnings.

## Fixes & Quality of Life

* Fixed the recipe editor discarding existing ingredients when resizing the crafting matrix.
* Fixed an unhandled error when passing an out-of-range number to `/withdraw`.
* Fixed a stale ban lookup that still used player names after the UUID rework.
* Removed redundant configuration saves when loading recipe layouts.
* Removed unused methods, imports, dead branches, and redundant null checks.
* Excluded editor and tooling files from version control.

## Compatibility

* Minecraft 1.21-1.21.11 Support
* Requires a recent Paper server build for the updated connection API.
* Existing `BannedPlayers.yml` files are migrated automatically and require no manual changes.
* Hearts crafted before this update convert automatically, provided their name and lore still match the configuration.

## LifeWars

This update focuses on closing exploits and hardening the systems behind hearts, bans, and commands, while leaving existing worlds and configurations intact.
