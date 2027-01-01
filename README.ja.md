<div align="center">

<img src=".github/icon.png" width="96" height="96" alt="">

# SceneShot

保存した場面のスクリーンショットを撮り直し、AI にゲームを操作させる（Minecraft Mod、Fabric）

[![build](https://img.shields.io/github/actions/workflow/status/AxAce67/SceneShot/ci.yml?branch=main&label=build)](https://github.com/AxAce67/SceneShot/actions/workflows/ci.yml) [![release](https://img.shields.io/github/v/release/AxAce67/SceneShot?include_prereleases&label=release)](https://github.com/AxAce67/SceneShot/releases) [![license](https://img.shields.io/github/license/AxAce67/SceneShot)](LICENSE)<br>
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1%E2%80%9326.4.1-62B47A) ![loader](https://img.shields.io/badge/loader-Fabric-1E88E5) ![Java](https://img.shields.io/badge/Java-21%20%7C%2025-E76F00)

[English](README.md) | **日本語**

</div>

ダウンロード: [CraftShelf](https://shelf.aki.sh/p/sceneshot) · [GitHub Releases](https://github.com/AxAce67/SceneShot/releases)

建築の途中で F9 を押すと、立ち位置や向き、時刻、天気を「場面」として保存できます。屋根をかけた後にその場面を撮り直せば、同じ構図で建築の前後を比べられます。撮影が終わると元の場所に戻ります。

<img src=".github/images/compare.jpg" width="100%" alt="前回の画像と今回の画像。変わった所を赤い線で囲みます">

## できること

- 今立っている場所から場面を保存します。一覧には、前回撮った画像も並びます
- 場面を 1 つだけでも、全部まとめてでも撮れます。画面の表示（HUD）は、設定しなければ写りません。大きさは初期設定で 1920 x 1080 で、ウィンドウの大きさとは関係なく決められます
- 前回の画像と今回の画像を横に並べ、変わった所を赤い線で囲みます 割合は変化した領域の面積で計算します。画像サイズが違うときはサイズの変更を表示します。
- 日本語と英語など、いくつかの言語でまとめて撮れます
- 撮る前にコマンドを実行できます。メニューを開いたり、物を置いたりするときに使います
- 撮り終わると、場所、ゲームモード、視野角、ウィンドウを元に戻します。途中で止めたときや、接続が切れたときも同じです
- AI アプリが、MCP という仕組みでゲームを見て操作できます。操作できるのはシングルプレイと、許可したサーバーだけです。キー 1 つで止められます

## はじめ方

1. [Fabric Loader](https://fabricmc.net/use/) を入れて、SceneShot と [Fabric API](https://modrinth.com/mod/fabric-api) を `mods/` に入れます。
2. 撮りたい場所に立って F9 を押します。名前を入れて「今の場面を保存」を押します。
3. 場面の横の「撮る」か、「全部撮る」を押します。画像は `screenshots/sceneshot/` にできます。

場面への移動にはコマンドを使います。シングルプレイではチート、サーバーでは OP の権限が必要です。

### 建築の記録を GIF にする

最初の撮影後に PNG を別のフォルダーへコピーします。建築が進むたびに同じ場面を撮り直し、画像を順番に保存してください。この例では 3 枚の PNG を FFmpeg でつなぎました。SceneShot 自体の出力は PNG です。

![建築の記録を GIF にする](docs/images/roof-ja.gif)

### カメラを動かさずに画角を比べる

川まで入れるか、屋根を大きく見せるか迷ったら、場面の `fov` だけを変えて撮り比べます。視野角を 85、60、38 と小さくするにつれて、同じ位置からでも家が大きく写ります。

`/sceneshot save house` で保存し、`config/sceneshot/scenes/house.json` に `"fov": 85` を設定します。値を変えるたびに `/sceneshot shoot house` を実行し、出力された PNG を別名で残します。

<details>
<summary>実演を見る　カメラを動かさずに画角を比べる</summary>

![同じ位置から視野角85、60、38で撮った家](docs/images/lens-ja.gif)

</details>

### 屋根を作る前と後の 2 枚を残す

場面の名前を `roof` にして 2 回撮ると、`screenshots/sceneshot/` に次のファイルができます。

| 見たいもの | 開くファイル |
|---|---|
| 屋根を作る前 | `previous/roof.png` |
| 屋根を作った後 | `roof.png` |
| 変更箇所を赤い枠で囲んだ比較 | `compare/roof.png` |

煙突を足して 3 回目を撮る前に、最初の 2 枚を別名で保存しておきましょう。

## AI アプリとつなぐ

1. F9 を押して、「AI とつなぐ」を押します。
2. Claude Code なら、コマンドをコピーして、ターミナルで一度だけ実行します。他のアプリなら、設定（JSON）をコピーして、アプリの MCP の設定に追加します。HTTP の MCP に対応したアプリが必要です。
3. AI アプリより先にゲームを起動します。AI が操作している間は、画面の上にそのことが表示されます。

F10 を押すと、AI の操作も撮影も止まります。もう一度押すと再開します。同じパソコンの AI アプリは、いつでもゲームの画面を見られます。操作できるのは、シングルプレイのワールドと `localhost` だけです。今いるサーバーで許可するには `/sceneshot allow` と打ちます。

コピーした設定には合言葉が入っています。知られると、このパソコンからゲームを操作できてしまうので、人に見せないでください。「合言葉を作り直す」で変えられます。

## コマンドとキー

| コマンド | 内容 |
|---|---|
| F9、`/sceneshot` | 場面の一覧を開く |
| F10、`/sceneshot stop`、`start` | SceneShot を止める、再開する |
| `/sceneshot save <名前>` | 今見ている場面を保存する。同じ名前の場面があれば、場所、向き、時刻、天気を新しくし、他の設定は残す |
| `/sceneshot shoot <名前\|all>` | 場面を 1 つ、または全部撮る |
| `/sceneshot visit <名前>` | 場面へ移動して、そこにとどまる |
| `/sceneshot connect` | AI アプリとつなぐ画面を開く |
| `/sceneshot allow` | 今いるサーバーで、AI アプリの操作を許可する |

どちらのキーも、操作設定で変えられます。サーバーで使っても、このコマンドは自分にしか見えません。

## 場面

場面は 1 つずつファイルになっていて、`config/sceneshot/scenes/<名前>.json` にあります。テキストエディターで直すか、AI アプリに頼んで変えられます。書かなかった項目は、ゲームの今の状態のままになります。

```json
{
  "at": [14.5, -58, 15.5],
  "look": [22.9, 30],
  "time": "noon",
  "size": [1080, 1920],
  "commands": ["casino menu"]
}
```

| 項目 | 初期設定 | 内容 |
|---|---|---|
| `at` | - | 立つ場所: x、y、z |
| `look` | - | 見る向き: 横、縦 |
| `dimension` | - | 例: `minecraft:the_nether` |
| `time` | - | `day`、`noon`、`sunset`、`night`、または `6000` のような数字 |
| `weather` | - | `clear`、`rain`、`thunder` |
| `gamemode` | - | `spectator` にすると、空中にとどまり、手も写らない |
| `fov` | - | 視野角。30〜110 |
| `size` | `config.json` の大きさ | 画像の幅と高さ |
| `guiScale` | - | メニューや文字の大きさ。ビデオ設定と同じ数字で、`0` は入るだけ大きくする |
| `clouds` | - | `false` にすると雲を写さない |
| `hover` | - | 開いたメニューでカーソルを合わせるマスの番号（`0` から数える）。そのアイテムの説明が写る |
| `hideHud` | `true` | 画面の表示（HUD）を写さない |
| `keepChat` | `false` | それまでのチャットも写す。`hideHud` を `false` にして使う |
| `commands` | なし | 撮る前に実行するコマンド。`/` は付けない |
| `wait` | `0.5` | 撮る前に待つ秒数 |

時刻と天気は、場面で決めたもののまま残ります。自分だけでなく、ワールド全体のものだからです。

## 画像

```
screenshots/sceneshot/
├── <場面>.png             新しい画像
├── previous/<場面>.png    1 つ前の画像
├── compare/<場面>.png     2 つを並べた画像
└── en_us/, ja_jp/         言語ごとの同じもの
```

動物、水、雲のように動くものも、変わった所として囲まれます。`clouds` を `false` にすると減ります。

## 設定

`config/sceneshot/config.json` にあります。変えた後は、ゲームを起動し直します。

| 項目 | 初期設定 | 内容 |
|---|---|---|
| `mcp` | `true` | AI アプリがつなげるようにする |
| `port` | `25580` | つなぐときのポート。このパソコンからしかつなげない |
| `token` | 自動で作る | つなぐときの合言葉 |
| `servers` | `localhost`、`127.0.0.1` | AI アプリが操作してよいサーバー |
| `width`、`height` | `1920`、`1080` | 画像の大きさ |
| `smooth` | `true` | 倍の大きさで描いてから縮め、線や文字をなめらかにする。幅か高さが 3840 を超える画像では使わない |
| `languages` | `en_us`、`ja_jp` | 「言語: 全部」で撮る言語 |
| `everyLanguage` | `false` | 言語のボタンの状態 |

## AI アプリにできること

| ツール | 内容 |
|---|---|
| `status`、`screenshot`、`read_screen`、`read_chat` | ゲームを見る |
| `click`、`click_slot`、`type_text`、`close_screen` | 開いているメニューを操作する |
| `look`、`press`、`select_slot` | 向きを変える、歩く、使う、攻撃する |
| `chat`、`connect` | チャットやコマンドを送る、許可したサーバーに入る |
| `list_scenes`、`save_scene`、`take_scene`、`delete_scene` | 場面を扱う |

AI アプリは、コマンドも含めて、自分がゲームでできることをできます。SceneShot のメニューを使うこと、サーバーを許可すること、止めたものを再開することはできません。チャットやアイテムの名前は他の人が付けたもので、AI に指示を出そうとする文が入っているかもしれません。他の人がいるサーバーでは、様子を見ながら使ってください。

## 動作環境

- Minecraft 1.21.1〜26.4.1 と、Fabric Loader、Fabric API
- 1.21 台は Java 21、26 台は Java 25
- 自分のゲームに入れるだけで使えます。サーバーに入れるものはありません
- Sodium と Iris と一緒に使えます。Minecraft 1.21.8 で BSL v10.1.9 と Complementary Reimagined r5.10.1 を使って撮影を確認しました
- 表示は日本語と英語。ゲームの言語に合わせます

| Minecraft | ファイル |
|---|---|
| 1.21.1 | `SceneShot-…+1.21.1.jar` |
| 1.21.2〜1.21.3 | `SceneShot-…+1.21.3.jar` |
| 1.21.4 | `SceneShot-…+1.21.4.jar` |
| 1.21.5 | `SceneShot-…+1.21.5.jar` |
| 1.21.6〜1.21.8 | `SceneShot-…+1.21.8.jar` |
| 1.21.9〜1.21.10 | `SceneShot-…+1.21.10.jar` |
| 1.21.11 | `SceneShot-…+1.21.11.jar` |
| 26.1〜26.1.2 | `SceneShot-…+26.1.2.jar` |
| 26.2 | `SceneShot-…+26.2.jar` |
| 26.3 | `SceneShot-…+26.3.jar` |
| 26.4〜26.4.1 | `SceneShot-…+26.4.jar` |

## ビルド

```bash
./gradlew build                          # fabric-<version>/build/libs/SceneShot-<version>+<minecraft>.jar
./gradlew runClientGameTest              # 本物のゲームを動かして、全バージョンで一通り試す
./gradlew :fabric-26.3:runClient         # Mod 入りのゲームを起動する
```

Java 25 が必要です。下の 2 つに `-Pvisuals` を付けると、Sodium と Iris も入ります。コードは `common/` にあり、Minecraft のバージョンで違うところは、それぞれの `fabric-<version>/` の `Mc` クラスにまとめています。

## ライセンス

[MIT](LICENSE)
