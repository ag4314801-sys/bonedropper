# BoneDropper (Fabric 1.16.5)

Client-side Minecraft 1.16.5 Fabric mod that safely drops all stacks of bones (`minecraft:bone`) from your main inventory and hotbar.

## Controls & Safety
- **Keybind:** `Shift + G` (configurable in Minecraft Controls under **BoneDropper**)
- **Accidental-Press Protection:** Only triggers while sneaking (`isSneaking()`) with no screen open (`currentScreen == null`).
- **Strict Filtering:** Scans only `PlayerScreenHandler` slots `9`–`44` (main inventory and hotbar) and verifies `stack.getItem() == Items.BONE` before dropping each stack via `SlotActionType.THROW`.
- **Feedback:** Displays `"Dropped X stack(s) of bones."` on the action bar when at least one stack is dropped.

## Building
Push this repository to GitHub to build automatically via GitHub Actions (`.github/workflows/build.yml`), or build locally with Java 8 and Gradle 6.8.3:

```bash
gradle build
```
