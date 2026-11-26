# Porting to 1.18.2

This folder starts as a copy of the 1.21.4 FabricPlatform/CheatScreen — **UNTESTED for 1.18.2**.
Yarn mappings (1.18.2+build.18) differ by version, so expect compile errors to fix in FabricPlatform.java.
Typical spots that move between versions:
- `fabric.mod.json`: check Fabric API module version against https://fabricmc.net/develop/
- Input handling: `player.input.movementForward` / `.playerInput.jump()` changed shape around 1.21.2.
- Attribute IDs (minecraft:step_height etc.) were renamed/added across 1.20–1.21; some may not exist
  pre-1.20.5 — for those, the "attribute" cheats in BuiltinModules.java will silently no-op; remove
  entries for attributes your version lacks, or keep them (they just won't do anything there).
- No mixin is included here (FastPlace's setPlaceCooldown is a no-op stub) — port the mixin from
  fabric-1.21.4/.../mixin/ if you want that one cheat on this version too.
