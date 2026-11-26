# Cheat Menu — Fabric, multi-version, 143 cheats, runtime addons

Press **Right Shift** in-game. Left-click = toggle/run, right-click = settings, scroll = change value.

## Layout
```
core/            plain Java, no Minecraft imports — all 143 cheats, the menu, the addon loader.
fabric-1.21.4/   COMPLETE build target (never compiled here — JDK/Gradle only, no network in this environment)
fabric-1.20.4/   starting point copied from 1.21.4 — UNTESTED, see its VERSION_NOTES.md
fabric-1.19.4/   starting point copied from 1.21.4 — UNTESTED, see its VERSION_NOTES.md
fabric-1.18.2/   starting point copied from 1.21.4 — UNTESTED, see its VERSION_NOTES.md
examples/        sample addon jar + sample .module files
test/            fake-game tests that ran against core/ (144 modules, addon hot-load, etc.)
```
Fabric only, as asked — NeoForge/Forge removed. Each version folder builds its own separate jar
(Minecraft doesn't let one jar run on several versions when internals change between them); all of
them share the exact same `core/` cheats, so a bug fixed once is fixed everywhere.

"All versions" in practice: Minecraft has ~150 releases since 1.0, and each one that changes Yarn
mappings needs its own look-through. I set up four — the current release plus one per last few years
— as real starting points. Adding another version means copying a `fabric-X.Y.Z/` folder and fixing
whatever the compiler flags in `FabricPlatform.java` for that version's mappings (I can do this for a
specific version on request, or you can follow the pattern yourself with Fabric's mapping browser at
https://linkie.shedaniel.dev).

## Build
JDK 21, then one time `gradle wrapper --gradle-version 8.12`, then per version:
`./gradlew :fabric-1.21.4:build` → `fabric-1.21.4/build/libs/cheatmenu-fabric-1.21.4-2.0.0.jar`
(swap the version in the task name for the others). `:core:build` → `core/build/libs/core.jar` for addon authors.

## Adding cheats without rebuilding or re-posting
Everything lives in `.minecraft/cheatmenu/`. Press **Client > Reload Addons** after any change — no restart.
* No-code: `.minecraft/cheatmenu/modules/*.module` — see `examples/modules/`.
* Java addons: `.minecraft/cheatmenu/addons/*.jar` implementing `CheatAddon` — see `examples/sample-addon/`.

## Where it works
* Client-side cheats (Fly, Speed, KillAura…) change your own game. Use on singleplayer, your own server,
  or servers that explicitly allow them — most public servers ban for them.
* Command cheats (effects, world rules, items, attributes) run real commands and need cheats/op.
* Settings persist in `cheatmenu/config.properties`. **Panic** (Client tab) turns everything off.
