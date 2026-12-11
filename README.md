# BoneDropper (Fabric 1.16.5)

Client-side Minecraft 1.16.5 Fabric mod that safely drops all stacks of bones (`minecraft:bone`) from your main inventory and hotbar—both in-world and while an inventory, chest, or server shop GUI is open.

## Controls & Safety
- **Keybind:** `Shift + G` (configurable in Minecraft Controls under **BoneDropper**)
- **In-World & GUI Support:** Triggers when no screen is open (`currentScreen == null`) or inside any `HandledScreen` (inventory, chests, shop menus), while staying disabled in chat, pause, and options screens.
- **Accidental-Press Protection:** Requires Shift (`isSneaking()` or Left/Right Shift via GLFW) alongside rising-edge key detection; pressing without Shift shows a reminder on the action bar without dropping anything.
- **Strict Bone-Only Filtering:** Scans `currentScreenHandler.slots` restricted strictly to your main inventory and hotbar (`0..35`), verifying `!stack.isEmpty() && stack.getItem() == Items.BONE` before throwing via `SlotActionType.THROW`.
- **Server-Safe Pacing & Desync Verification:** Drops 1 stack every 2 client ticks (~10 stacks/sec) and verifies for 6 clean ticks afterward so server-resynced stacks are caught and dropped automatically.

## Building
Push this repository to GitHub to build automatically via GitHub Actions (`.github/workflows/build.yml`), or build locally with Java 8 and Gradle 6.8.3:

```bash
gradle build
```
