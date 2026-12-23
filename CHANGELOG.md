# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## Unreleased

## 0.1.1 - 2026-12-24

- Fixed: the server was not told that a menu closes between two pictures, so a menu could show the language of the picture before
- Fixed: when a server you allowed sent you on to another, AI apps could go on acting there; now the other one has to be allowed too
- Fixed: an AI app's short press of jump, sneak, sprint and the walking keys did nothing
- Fixed: an AI app holding attack broke no blocks while the game's window was not in front
- Fixed: with sneaking set to toggle, the player went on sneaking after an AI app's action
- Fixed: a scene that only runs commands you may use ended with errors in the chat, as SceneShot tried to move you back
- Fixed: saving a view under a name already used lost the scene's other settings, such as size and commands; they are kept now
- Fixed: a comma after the last entry of a list in a settings or scene file caused errors
- Fixed: a picture that could not be written, as on a full disk, cost the one from before
- Fixed: the stop key could be missed for a moment while a scene was waiting

## 0.1.0 - 2026-12-23

First version, for Minecraft 1.21.8 and 26.3 (Fabric).

- Scenes: position, direction, time, weather, game mode, field of view, size and commands, saved as files
- Takes one scene or all of them, in one language or several, and puts the player and the window back
- Smooth edges and text: pictures are drawn at twice the size and shrunk
- The last picture and the new one side by side, with a red line around what changed
- A menu for scenes (F9) and a stop key (F10)
- An MCP server for AI apps, with 17 tools
- English and Japanese
