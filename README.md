# Simple Emotes

A Fabric mod for Minecraft 26.4 that adds a Bedrock-style emote wheel. Emotes are synced to everyone on the server.

## Install
- Download the jar from [Releases](../../releases) and put it in `mods/` along with [Fabric API](https://modrinth.com/mod/fabric-api).
- Install it on **each client** and on **the server**.
- Without the mod on the server, emotes still play, but only you see them.
- Vanilla clients can still join a server that has the mod. They don't see emotes, but they can use `/emote <name>`, and players with the mod see those.

## Use
- **B** opens the wheel. You can rebind it under Controls > Emotes. Click an emote, or hold the key, point at one and let go. Keys 1-9 pick the first nine.
- While you emote, your view swaps to the front-facing third-person camera, then swaps back.
- Moving, jumping, sneaking or taking damage cancels the emote. Clicking doesn't. Dance, Disco and Robot loop until you cancel them.
- Commands: `/emote <name>`, `/emote stop`, `/emote list`

Emotes: wave, salute, clap, peer, point (Over There!), bow, facepalm, shrug, cheer, think, nod (Yes),
headshake (No), victory, cry, flex, dance, disco, robot.

## Build
Needs JDK 25. If it isn't your default JDK, set `org.gradle.java.home` in your user `~/.gradle/gradle.properties`.
```
gradlew build      -> build/libs/
gradlew runClient  /  gradlew runServer
gradlew runClientGameTest
```
Build from a local drive. Loom fails on network shares with a `ReadOnlyFileSystemException`.

## Layout
- `src/main`: emote list (`Emote`), network payloads, and `EmoteServer`, which relays emotes, catches up players who arrive mid-emote, cancels on movement and runs `/emote`
- `src/client`: `EmoteAnimator` (procedural poses), `EmoteClient` (state, camera), `EmoteWheelScreen`, and the render mixins
- `src/gametest`: client game test that opens the wheel and plays emotes
- To add an emote, add it to the `Emote` enum, give it a `case` in `EmoteAnimator`, and add a lang entry.

## License
MIT
