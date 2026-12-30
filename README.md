<div align="center">

<img src="src/main/resources/assets/verity_agent/icon.png" width="128" alt="Verity Agent icon">

# Verity Agent

**AI搭載のお助けフレンドを追加する Fabric MOD（ホラー要素なし）**<br>
**A Fabric mod that adds a friendly AI helper. No horror.**

![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62B47A)
![Loader](https://img.shields.io/badge/Loader-Fabric-DBD0B4)
![Java](https://img.shields.io/badge/Java-21-orange)
![Version](https://img.shields.io/badge/Version-1.0.0-blue)

[日本語](#日本語) ・ [English](#english) ・ [Credits](#クレジット--credits)

<img src="docs/images/box.jpg" width="49%" alt="Verity's cardboard box"> <img src="docs/images/verity.jpg" width="49%" alt="Verity">

</div>

---

## 日本語

「ベリティと遊びたいけど、ホラーは苦手」という人向けのMODです。ベリティは最初から最後まで、優しいお助けフレンドのままです。

### できること

- 💬 **おしゃべり** — 普通にチャットするだけで返事します
- 🎁 **アイテムをくれる** — 何度でも頼めます（1回につき最大2304個）
- 🧭 **構造物を探す** — 村や古代都市などの座標と距離を教えてくれます
- 🎒 **持ち運び** — 右クリックでインベントリに入り、設置やドロップでまた出てきます
- 🛡️ **無敵** — 自分では動けませんが、傷つくこともありません
- 🌐 **日本語・英語対応**

### 必要なもの

- Minecraft 1.21.1
- Fabric Loader 0.16.0 以上
- Fabric API
- AIのAPI（OpenAI、Gemini、またはOpenAI互換API）

### インストール

1. [ビルド](#ビルド--build)して `verity-agent-1.0.0.jar` を作ります
2. jarとFabric APIを `mods` フォルダに入れます
3. ゲーム内で `V` キーを押して、使うAIを設定します

### 遊び方

1. ワールドに入ると、段ボール箱が現れます（ワールドに1つだけ）
2. 箱を右クリックすると、ベリティが出てきます
3. チャットで話しかけます。例：`ダイヤを64個ちょうだい`、`村を探して`

| 操作 | 内容 |
| --- | --- |
| ベリティを右クリック | アイテムとして回収 |
| アイテムを持ってブロックを右クリック | 設置 |
| アイテムをドロップ | エンティティに戻る |
| `V` キー、またはポーズ／オプション画面のボタン | 設定 |
| `/verity reset` | 会話の履歴を消す |
| `/verity reload` | 設定ファイルを再読み込み（権限レベル2） |

ベリティは、タンポポと土でクラフトするか、クリエイティブの「道具」タブからも入手できます。

### AIの設定

| 使うAI | 入力する項目 |
| --- | --- |
| OpenAI API | APIキー、モデル |
| Gemini API | APIキー、モデル |
| その他のAI API | OpenAI互換のURL、モデル、APIキー（なしでもOK） |

「その他のAI API」の初期URLは `http://localhost:11434/v1`（Ollama）です。

### ご利用前に

- **料金:** APIの利用料金は、各サービスの規定に従って利用者にかかります。
- **送信される内容:** チャットの発言、会話の履歴、プレイヤー名、座標、ディメンション、バイオーム、体力、時刻が、設定したAIに送られます。
- **マルチプレイ:** 箱を開けた後は、**全員のすべてのチャット**がAIに送られます。参加者に伝えてください。
- **専用サーバー:** サーバー側の `config/verity_agent.json` を編集して `/verity reload` してください。設定画面は、シングルプレイとLAN公開のホスト向けです。
- **APIキー:** 暗号化して保存し、復号用の鍵はユーザーフォルダの `.verity_agent/secret.key` に置きます。すぐ読めないようにする程度の保護なので、両方のファイルは共有しないでください。
- **制限:** 渡せるのは素のアイテムです。エンチャントやポーション効果は指定できません。

---

## English

For players who want to hang out with Verity but don't like horror. Verity stays a kind helper friend the whole time.

### Features

- 💬 **Chat** — just type in the game chat
- 🎁 **Items** — ask as often as you like (up to 2304 per request)
- 🧭 **Find structures** — get the coordinates of villages, ancient cities and more
- 🎒 **Carry** — right-click to pick Verity up; place or drop the item to bring it back
- 🛡️ **Invincible** — Verity can't move on its own, but can't be hurt either
- 🌐 **English and Japanese**

### Requirements

Minecraft 1.21.1, Fabric Loader 0.16.0+, Fabric API, and an AI API (OpenAI, Gemini, or any OpenAI-compatible endpoint).

### Getting started

1. [Build](#ビルド--build) the jar and put it in `mods` together with Fabric API.
2. Press `V` in game and set up your AI provider.
3. Right-click the cardboard box that appears in your world (one per world).
4. Talk in chat, for example: `give me 64 diamonds` or `find a village`.

You can also craft Verity from a dandelion and dirt, or take it from the Tools tab in creative mode.

Commands: `/verity reset` clears the conversation, `/verity reload` reloads the config (permission level 2).

### Before you use it

- **Cost:** API usage is billed to you by your provider.
- **Data sent to the AI:** chat messages, conversation history, player name, position, dimension, biome, health and time of day.
- **Multiplayer:** once the box is opened, **every chat message from every player** is sent to the AI. Tell your players.
- **Dedicated servers:** edit `config/verity_agent.json` on the server, then run `/verity reload`. The settings screen is meant for singleplayer and LAN hosts.
- **API keys:** stored encrypted, with the secret in `.verity_agent/secret.key` in your home folder. This only stops casual reading, so never share both files.
- **Limitation:** items are given without enchantments or potion effects.

---

## ビルド / Build

JDK 21 が必要です。Java 27 などの新しいJDKでは、このGradleは動きません。また、PCの `gradle` ではなく、同梱の Gradle Wrapper を使ってください。<br>
Requires JDK 21. Use the bundled Gradle Wrapper, not a system-wide `gradle`.

```sh
# Windows (PowerShell)
.\gradlew.bat build

# macOS / Linux
sh gradlew build
```

出力先 / Output: `build/libs/verity-agent-1.0.0.jar`

## クレジット / Credits

| Asset | Author | License | Changes |
| --- | --- | --- | --- |
| [Verity](https://sketchfab.com/3d-models/verity-40d6e1afa529416cb276f0f6a750c58b) (3D model) | [Natixx](https://sketchfab.com/Kmironui) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | Rescaled and reoriented for in-game rendering |
| [Minecraft Verity Box](https://sketchfab.com/3d-models/minecraft-verity-box-a5030ff354a5455b9163673465b537a8) (3D model) | [Jojojossy76](https://sketchfab.com/Jojojossy76) | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | Converted from GLB to OBJ + PNG, scaled to 80% |

これは非公式のファンメイドMODです。元のVerityの制作者、Mojang、Microsoftとは関係ありません。<br>
This is an unofficial fan-made mod, not affiliated with the original Verity creators, Mojang, or Microsoft.
