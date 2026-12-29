# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## 0.3.1 - 2026-12-30

### Fixed

- A screenshot could capture the wrong frame if the game or renderer took too long to respond
- A queued action could still run after the request timed out, so retrying it could run it twice

## 0.3.0 - 2026-12-28

### Added

- Every Minecraft version from 1.21.1 to 26.4.1; new are 1.21.2 to 1.21.7, 1.21.9, 1.21.10, 26.1 and 26.1.1

## 0.2.0 - 2026-12-25

### Added

- Minecraft 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.4 (also 26.4.1)

### Fixed

- An AI app that tried to join a server while in a world waited a minute and got the wrong reason
- One broken scene file hid all scenes from AI apps
- Saving the game's options while an AI app was at work left "pause on lost focus" off

## 0.1.1 - 2026-12-24

### Fixed

- The server was not told that a menu closes between two pictures, so a menu could show the language of the picture before
- When a server you allowed sent you on to another, AI apps could go on acting there
- An AI app's short press of jump, sneak, sprint and the walking keys did nothing
- An AI app holding attack broke no blocks while the game's window was not in front
- With sneaking set to toggle, the player went on sneaking after an AI app's action
- A scene that only runs commands you may use ended with errors in the chat, as SceneShot tried to move you back
- Saving a view under a name already used lost the scene's other settings, such as size and commands
- A comma after the last entry of a list in a settings or scene file caused errors
- A picture that could not be written, as on a full disk, cost the one from before
- The stop key could be missed for a moment while a scene was waiting

## 0.1.0 - 2026-12-23

First version, for Minecraft 1.21.8 and 26.3 (Fabric).

### Added

- Scenes: position, direction, time, weather, game mode, field of view, size and commands, saved as files
- Takes one scene or all of them, in one language or several, and puts the player and the window back
- Smooth edges and text: pictures are drawn at twice the size and shrunk
- The last picture and the new one side by side, with a red line around what changed
- A menu for scenes (F9) and a stop key (F10)
- An MCP server for AI apps, with 17 tools
- English and Japanese
