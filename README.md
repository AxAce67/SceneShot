<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# SceneShot

Retakes screenshots of saved scenes and lets an AI use your game (Minecraft mod, Fabric)

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/SceneShot/ci.yml?branch=main&label=build)](https://github.com/AxAce67/SceneShot/actions/workflows/ci.yml) [![release](https://img.shields.io/github/v/release/AxAce67/SceneShot?include_prereleases&label=release)](https://github.com/AxAce67/SceneShot/releases) [![license](https://img.shields.io/github/license/AxAce67/SceneShot)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%E2%80%9326.4.1-62B47A) ![loader](https://img.shields.io/badge/loader-Fabric-1E88E5) ![Java](https://img.shields.io/badge/Java-21%20%7C%2025-E76F00)

**English** | [日本語](README.ja.md)

</div>

Download: [CraftShelf](https://shelf.aki.sh/en/p/sceneshot) · [GitHub Releases](https://github.com/AxAce67/SceneShot/releases)

Press F9 to save a view of your build, including the camera position, angle, time of day and weather. Once the roof is on, take the same shot again to compare the two stages. SceneShot returns you to where you were after the shot.

<img src=".github/images/compare.jpg" width="100%" alt="The last picture and the new one, with changes outlined">

## Features

- Saves scenes from where you stand. A menu lists them with their last pictures
- Takes one scene or all of them, without the HUD unless you want it, at any size (1920 x 1080 unless you change it), whatever the size of your window
- Puts the last picture and the new one side by side, with a red line around what changed The percentage measures the area of the marked regions. Different image sizes are reported separately.
- Takes every scene in several languages in one go, for example English and Japanese
- Runs commands before a picture, for example to open a menu or place something
- Puts your position, game mode, field of view and window back afterwards, also when you stop it halfway or lose the connection
- Lets AI apps see and use the game through MCP. They only act in single player and on servers you allow, and one key stops them

## Getting started

1. Install [Fabric Loader](https://fabricmc.net/use/) and put SceneShot and [Fabric API](https://modrinth.com/mod/fabric-api) in `mods/`.
2. Stand where the picture should be taken and press F9. Type a name and press "Save this view".
3. Press "Take" next to a scene, or "Take all". The pictures are in `screenshots/sceneshot/`.

Moving to a scene uses commands, so you need cheats in single player, or operator rights on a server.

### Make a GIF of a build

Copy the first PNG to a separate folder. Retake the scene after each change and save a numbered copy each time. SceneShot outputs PNGs. We used FFmpeg to combine three of them into this GIF.

![Make a GIF of a build](docs/images/roof-en.gif)

### Frame the house without moving the camera

Want the river in the picture, or a closer look at the roof? Change only the scene’s `fov`. At 85, 60 and 38 degrees the house fills progressively more of the frame.

Save with `/sceneshot save house` and set `"fov": 85` in `config/sceneshot/scenes/house.json`. Run `/sceneshot shoot house` after each change and keep a separate copy of each PNG.

<details>
<summary>Watch · Frame the house without moving the camera</summary>

![The same view of a house at fields of view of 85, 60 and 38 degrees](docs/images/lens-en.gif)

</details>

### Keep the before and after shots

Save a scene as `roof` and take it twice. Look in `screenshots/sceneshot/` for these files.

| View | File |
|---|---|
| Before the roof went on | `previous/roof.png` |
| With the roof in place | `roof.png` |
| Both shots with changes outlined in red | `compare/roof.png` |

Before adding the chimney and taking a third shot, copy the first two images to a separate folder.

## Connecting an AI app

1. Press F9, then "Connect AI".
2. For Claude Code, copy the command and run it once in a terminal. For other apps, copy the settings (JSON) and add them to the app's MCP settings. The app has to support MCP over HTTP.
3. Start the game before the AI app. While the AI is using the game, a note at the top of the screen says so.

F10 stops the AI and any pictures being taken; press it again to go on. AI apps on this computer can always see the game. They only act in single player worlds and on `localhost`. To allow the server you are on, type `/sceneshot allow`.

The copied settings hold a secret. Whoever has it can use your game from this computer, so do not show it to others. "Make a new secret" replaces it.

## Commands and keys

| Command | What it does |
|---|---|
| F9, `/sceneshot` | Opens the scenes |
| F10, `/sceneshot stop`, `start` | Stops or starts SceneShot |
| `/sceneshot save <name>` | Saves the scene you are looking at. A scene of that name gets the new place, direction, time and weather, and keeps its other settings |
| `/sceneshot shoot <name\|all>` | Takes one scene, or all |
| `/sceneshot visit <name>` | Goes to a scene and stays there |
| `/sceneshot connect` | Opens the menu for AI apps |
| `/sceneshot allow` | Lets AI apps act on the server you are on |

Both keys can be changed in Controls. On a server, only you see these commands.

## Scenes

Each scene is a file, `config/sceneshot/scenes/<name>.json`. Change it in a text editor, or ask your AI app to. What is left out stays as it is in the game.

```json
{
  "at": [14.5, -58, 15.5],
  "look": [22.9, 30],
  "time": "noon",
  "size": [1080, 1920],
  "commands": ["casino menu"]
}
```

| Item | Default | What it does |
|---|---|---|
| `at` | - | Where to stand: x, y, z |
| `look` | - | Where to look: yaw, pitch |
| `dimension` | - | For example `minecraft:the_nether` |
| `time` | - | `day`, `noon`, `sunset`, `night` or ticks such as `6000` |
| `weather` | - | `clear`, `rain` or `thunder` |
| `gamemode` | - | `spectator` stays in the air and shows no hand |
| `fov` | - | Field of view, 30 to 110 |
| `size` | the one in `config.json` | Width and height of the picture |
| `guiScale` | - | Size of menus and text, as in Video Settings. `0` is as large as fits |
| `clouds` | - | `false` leaves the clouds out |
| `hover` | - | Slot of the opened menu to hover over, so its description shows; counted from `0` |
| `hideHud` | `true` | Leaves the HUD out |
| `keepChat` | `false` | Keeps earlier chat messages in the picture. Needs `hideHud` set to `false` |
| `commands` | none | Commands to run before the picture, without the slash |
| `wait` | `0.5` | Seconds to wait before the picture |

Time and weather stay as the scene set them; they belong to the world, not to you.

## Pictures

```
screenshots/sceneshot/
├── <scene>.png             the newest picture
├── previous/<scene>.png    the one before
├── compare/<scene>.png     both side by side
└── en_us/, ja_jp/          the same, for each language
```

Moving things such as animals, water and clouds also count as changes. Set `clouds` to `false` for fewer of them.

## Settings

In `config/sceneshot/config.json`. Restart the game after a change.

| Item | Default | What it does |
|---|---|---|
| `mcp` | `true` | Lets AI apps connect |
| `port` | `25580` | The port they connect to. Only this computer can reach it |
| `token` | made for you | The secret they connect with |
| `servers` | `localhost`, `127.0.0.1` | Servers where AI apps may act |
| `width`, `height` | `1920`, `1080` | Size of pictures |
| `smooth` | `true` | Draws pictures at twice the size and shrinks them, for smooth edges and text. Not used when a side is over 3840 |
| `languages` | `en_us`, `ja_jp` | The languages for "Languages: all" |
| `everyLanguage` | `false` | What the languages button is set to |

## What AI apps can do

| Tool | What it does |
|---|---|
| `status`, `screenshot`, `read_screen`, `read_chat` | See the game |
| `click`, `click_slot`, `type_text`, `close_screen` | Use the open menu |
| `look`, `press`, `select_slot` | Turn, walk, use and attack |
| `chat`, `connect` | Send messages and commands, join an allowed server |
| `list_scenes`, `save_scene`, `take_scene`, `delete_scene` | Work with scenes |

An AI app can do what you can do in the game, commands included. It cannot use SceneShot's own menu, allow servers or undo your stop key. Chat and item names come from other people, and could try to give the AI instructions; keep an eye on it on servers with others.

## Requirements

- Minecraft 1.21.1–26.4.1 with Fabric Loader and Fabric API
- Java 21 for 1.21, Java 25 for 26
- Only you need it; nothing goes on the server
- Works with Sodium and Iris. Tested on Minecraft 1.21.8 with BSL v10.1.9 and Complementary Reimagined r5.10.1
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

## Building

```bash
./gradlew build                          # fabric-<version>/build/libs/SceneShot-<version>+<minecraft>.jar
./gradlew runClientGameTest              # plays through the mod in a real game, for every version
./gradlew :fabric-26.3:runClient         # a game with the mod in it
```

Needs Java 25. `-Pvisuals` adds Sodium and Iris to the last two. The code is in `common/`; what differs between Minecraft versions is in one class, `Mc`, in each `fabric-<version>/`.

## License

[MIT](LICENSE)
