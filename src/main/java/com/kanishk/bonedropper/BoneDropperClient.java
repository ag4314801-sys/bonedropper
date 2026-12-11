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
    private static int resyncCheckTicks = 0;
    private static int totalDropped = 0;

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
                wasKeyDown = false;
                resyncCheckTicks = 0;
                totalDropped = 0;
                return;
            }

            boolean allowedScreen = client.currentScreen == null || client.currentScreen instanceof HandledScreen;
            if (!allowedScreen || client.currentScreen instanceof ChatScreen) {
                wasKeyDown = false;
                return;
            }

            long windowHandle = client.getWindow().getHandle();
            InputUtil.Key boundKey = KeyBindingHelper.getBoundKeyOf(dropBonesKey);
            boolean isKeyDown = boundKey.getCategory() == InputUtil.Type.KEYSYM
                    && InputUtil.isKeyPressed(windowHandle, boundKey.getCode());

            boolean triggered = dropBonesKey.wasPressed() || (isKeyDown && !wasKeyDown);
            wasKeyDown = isKeyDown;

            boolean isShiftHeld = client.player.isSneaking()
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_LEFT_SHIFT)
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_RIGHT_SHIFT);

            if (triggered) {
                if (!isShiftHeld) {
                    client.player.sendMessage(new LiteralText("§e[BoneDropper] Hold Shift + Drop Key to drop all bones."), true);
                } else {
                    totalDropped = dropAllBonesAtOnce(client);
                    if (totalDropped > 0) {
                        resyncCheckTicks = 5; // Schedule a 0.25s cleanup pass for any server-resynced stacks
                    }
                }
            }

            // Automatic cleanup sweep in case the server snapped 1-2 stacks back
            if (resyncCheckTicks > 0) {
                resyncCheckTicks--;
                if (resyncCheckTicks == 0) {
                    int extraDropped = dropAllBonesAtOnce(client);
                    totalDropped += extraDropped;
                    client.player.sendMessage(new LiteralText("§a[BoneDropper] Dropped " + totalDropped + " stack(s) of bones."), true);
                    totalDropped = 0;
                }
            }
        });
    }

    private int dropAllBonesAtOnce(MinecraftClient client) {
        ScreenHandler handler = client.player.currentScreenHandler;
        int syncId = handler.syncId;
        int count = 0;

        // Loops through ALL 36 player slots in one single pass without stopping early
        for (Slot slot : handler.slots) {
            if (slot.inventory != client.player.inventory) {
                continue;
            }
            if (slot.getIndex() < 0 || slot.getIndex() >= 36) {
                continue;
            }

            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && stack.getItem() == Items.BONE) {
                client.interactionManager.clickSlot(syncId, slot.id, 1, SlotActionType.THROW, client.player);
                count++;
            }
        }

        return count;
    }
}
