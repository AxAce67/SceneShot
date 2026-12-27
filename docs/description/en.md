Takes the same screenshots again and again. Save a place, a direction, a time of day and the weather as a scene, and SceneShot goes there, takes the picture and puts you back. After an update of your build, plugin or resource pack, one button takes every picture anew.

An AI app such as Claude Code can also connect to the game. It sees the screen, clicks in menus and takes scenes for you.

## How it works

### Save a scene

![The list of scenes](https://shelf.aki.sh/media/b6262d8a010ea69c98898a25aac272248934c189ae05c453c26458e4d5e99e99)

Save scenes from where you stand. The menu lists them with their last pictures.

### Compare with the last picture

![The last picture and the new one, with changes outlined](https://shelf.aki.sh/media/a0da240fe3e11a3f8accacfe4a4e31e9a097103207346bf2dbbec1019e98b5ad)

The last picture and the new one are put side by side, with a red line around what changed.

### Let an AI app do it

![Connecting an AI app](https://shelf.aki.sh/media/02ba07281551ef6637d6fc5ebef63fc959fab61a357143f1c0763a8d4393eaeb)

AI apps can see and use the game through MCP. They only act in single player and on servers you allow, and one key stops them.

## Features

- Takes one scene or all of them, without the HUD unless you want it, at any size (1920 x 1080 unless you change it), whatever the size of your window
- Takes every scene in several languages in one go, for example English and Japanese
- Runs commands before a picture, for example to open a menu or place something
- Puts your position, game mode, field of view and window back afterwards, also when you stop it halfway or lose the connection

## Getting started

1. Install [Fabric Loader](https://fabricmc.net/use/) and put SceneShot and [Fabric API](https://modrinth.com/mod/fabric-api) in `mods/`.
2. Stand where the picture should be taken and press F9. Type a name and press "Save this view".
3. Press "Take" next to a scene, or "Take all". The pictures are in `screenshots/sceneshot/`.

Moving to a scene uses commands, so you need cheats in single player, or operator rights on a server.

## Connecting an AI app

1. Press F9, then "Connect AI".
2. For Claude Code, copy the command and run it once in a terminal. For other apps, copy the settings (JSON) and add them to the app's MCP settings. The app has to support MCP over HTTP.
3. Start the game before the AI app. While the AI is using the game, a note at the top of the screen says so.

F10 stops the AI and any pictures being taken; press it again to go on. AI apps on this computer can always see the game. They only act in single player worlds and on `localhost`. To allow the server you are on, type `/sceneshot allow`.

The copied settings hold a secret. Whoever has it can use your game from this computer, so do not show it to others. "Make a new secret" replaces it.

Commands, scene files and settings are in the [README](https://github.com/AxAce67/SceneShot#readme).

## Requirements

- Minecraft 1.21.1–26.4.1 with Fabric Loader and Fabric API
- Java 21 for 1.21, Java 25 for 26
- Only you need it; nothing goes on the server
- Works with Sodium and Iris. Not tried with shader packs turned on
- English and Japanese, following the language of the game

| Minecraft | File |
|---|---|
| 1.21.1 | `SceneShot-…+1.21.1.jar` |
| 1.21.2–1.21.3 | `SceneShot-…+1.21.3.jar` |
| 1.21.4 | `SceneShot-…+1.21.4.jar` |
| 1.21.5 | `SceneShot-…+1.21.5.jar` |
| 1.21.6–1.21.8 | `SceneShot-…+1.21.8.jar` |
| 1.21.9–1.21.10 | `SceneShot-…+1.21.10.jar` |
| 1.21.11 | `SceneShot-…+1.21.11.jar` |
| 26.1–26.1.2 | `SceneShot-…+26.1.2.jar` |
| 26.2 | `SceneShot-…+26.2.jar` |
| 26.3 | `SceneShot-…+26.3.jar` |
| 26.4–26.4.1 | `SceneShot-…+26.4.jar` |

This is a beta. If something is wrong, please report it on [GitHub](https://github.com/AxAce67/SceneShot/issues).
