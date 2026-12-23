# Changelog

All notable changes to this project are documented here. Versions follow
[Semantic Versioning](https://semver.org/).

## Unreleased

- Fixed: the server was not told that a menu closes between two pictures, so a menu could show the language of the picture before

## 0.1.0 - 2026-12-23

First version, for Minecraft 1.21.8 and 26.3 (Fabric).

- Scenes: position, direction, time, weather, game mode, field of view, size and commands, saved as files
- Takes one scene or all of them, in one language or several, and puts the player and the window back
- Smooth edges and text: pictures are drawn at twice the size and shrunk
- The last picture and the new one side by side, with a red line around what changed
- A menu for scenes (F9) and a stop key (F10)
- An MCP server for AI apps, with 17 tools
- English and Japanese
