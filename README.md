# BoneDropper (Fabric 1.16.5)

Client-side Minecraft 1.16.5 Fabric mod that drops all stacks of bones (`minecraft:bone`) from your main inventory and hotbar in a single press of `Shift + G`, both in-world and inside inventory, chest, or server shop GUIs.

## Controls & Safety
- **Keybind:** `Shift + G` (configurable in Minecraft Controls under **BoneDropper**)
- **Single-Press Full Dump + Resync Sweep:** Throws all matching bone stacks in a single pass across `currentScreenHandler.slots`, then runs one automatic cleanup sweep 5 client ticks later to catch any server-resynced stacks before showing the total count on the action bar.
- **In-World & GUI Support:** Triggers when no screen is open (`currentScreen == null`) or inside any `HandledScreen` (inventory, chests, shop menus), while staying disabled in chat, pause, and options screens.
- **Accidental-Press Protection:** Requires Shift (`isSneaking()` or Left/Right Shift via GLFW) alongside rising-edge key detection; pressing without Shift shows a reminder on the action bar without dropping anything.
- **Strict Bone-Only Filtering:** Restricted strictly to your 36 main inventory and hotbar slots, verifying `!stack.isEmpty() && stack.getItem() == Items.BONE` before throwing via `SlotActionType.THROW`.

## Building
Push this repository to GitHub to build automatically via GitHub Actions (`.github/workflows/build.yml`), or build locally with Java 8 and Gradle 6.8.3:

```bash
gradle build
```
