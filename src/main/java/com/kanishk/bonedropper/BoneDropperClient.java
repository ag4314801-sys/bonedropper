package com.kanishk.bonedropper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public class BoneDropperClient implements ClientModInitializer {
    private static KeyBinding dropBonesKey;
    private static boolean wasKeyDown = false;
    private static boolean droppingActive = false;
    private static int droppedCount = 0;

    @Override
    public void onInitializeClient() {
        dropBonesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonedropper.drop_bones",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.bonedropper"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.interactionManager == null) {
                droppingActive = false;
                wasKeyDown = false;
                return;
            }

            // Never trigger while typing in Chat or on Pause/Options screens
            boolean allowedScreen = client.currentScreen == null || client.currentScreen instanceof HandledScreen;
            if (!allowedScreen || client.currentScreen instanceof ChatScreen) {
                wasKeyDown = false;
                return;
            }

            // Read raw GLFW key state so it works BOTH in-game and while Inventory/Shop GUI is open
            long windowHandle = client.getWindow().getHandle();
            InputUtil.Key boundKey = KeyBindingHelper.getBoundKeyOf(dropBonesKey);
            boolean isKeyDown = boundKey.getCategory() == InputUtil.Type.KEYSYM
                    && InputUtil.isKeyPressed(windowHandle, boundKey.getCode());

            boolean triggered = dropBonesKey.wasPressed() || (isKeyDown && !wasKeyDown);
            wasKeyDown = isKeyDown;

            // Check raw Shift keys so Shift+Key works inside GUIs as well as while standing
            boolean isShiftHeld = client.player.isSneaking()
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_LEFT_SHIFT)
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_RIGHT_SHIFT);

            if (triggered) {
                if (!isShiftHeld) {
                    client.player.sendMessage(new LiteralText("§e[BoneDropper] Hold Shift + Drop Key to drop bones."), true);
                } else {
                    droppingActive = true;
                    droppedCount = 0;
                }
            }

            if (droppingActive) {
                dropNextBoneStack(client);
            }
        });
    }

    private void dropNextBoneStack(MinecraftClient client) {
        ScreenHandler handler = client.player.currentScreenHandler;
        int syncId = handler.syncId;

        for (Slot slot : handler.slots) {
            // Only inspect slots belonging to YOUR player inventory (never the top shop GUI slots)
            if (slot.inventory != client.player.inventory) {
                continue;
            }

            // PlayerInventory indices 0-8 are hotbar, 9-35 are main inventory; 36-40 are armor/offhand
            if (slot.getIndex() < 0 || slot.getIndex() >= 36) {
                continue;
            }

            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && stack.getItem() == Items.BONE) {
                client.interactionManager.clickSlot(syncId, slot.id, 1, SlotActionType.THROW, client.player);
                droppedCount++;
                return; // Drops 1 stack per tick (~20 stacks/sec) so IgniteMC doesn't block packet spam
            }
        }

        droppingActive = false;
        if (droppedCount > 0) {
            client.player.sendMessage(new LiteralText("§a[BoneDropper] Dropped " + droppedCount + " stack(s) of bones."), true);
            droppedCount = 0;
        }
    }
}
