package com.kanishk.bonedropper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public class BoneDropperClient implements ClientModInitializer {
    private static final int RESYNC_SWEEP_DELAY_TICKS = 5;
    private static final int PLAYER_MAIN_INVENTORY_SIZE = 36;

    private static KeyBinding dropBonesKey;
    private static boolean wasKeyDown = false;
    private static int resyncCheckTicks = -1;
    private static int totalDroppedStacks = 0;

    @Override
    public void onInitializeClient() {
        dropBonesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonedropper.drop_bones",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.bonedropper"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(BoneDropperClient::onClientTick);
    }

    private static void onClientTick(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null || client.world == null) {
            drainKeybind();
            resetState();
            return;
        }

        boolean isAllowedScreen = client.currentScreen == null
                || (client.currentScreen instanceof HandledScreen
                && !(client.currentScreen instanceof ChatScreen));

        // Handle scheduled post-dump resync cleanup sweep
        if (resyncCheckTicks > 0) {
            resyncCheckTicks--;
            if (resyncCheckTicks == 0) {
                if (isAllowedScreen) {
                    totalDroppedStacks += dropAllBonesAtOnce(client);
                }
                if (totalDroppedStacks > 0) {
                    client.player.sendMessage(
                            new LiteralText("§a[BoneDropper] Dropped " + totalDroppedStacks + " stack(s) of bones."),
                            true
                    );
                }
                resyncCheckTicks = -1;
                totalDroppedStacks = 0;
            }
        }

        boolean wasPressed = drainKeybind();
        long windowHandle = client.getWindow().getHandle();
        boolean isKeyDown = isBoundKeyPressed(windowHandle);
        boolean risingEdge = isKeyDown && !wasKeyDown;
        wasKeyDown = isKeyDown;

        if (isAllowedScreen && (risingEdge || wasPressed)) {
            boolean isShiftHeld = client.player.isSneaking()
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_LEFT_SHIFT)
                    || InputUtil.isKeyPressed(windowHandle, GLFW.GLFW_KEY_RIGHT_SHIFT);

            if (!isShiftHeld) {
                client.player.sendMessage(
                        new LiteralText("§e[BoneDropper] Hold Shift + Drop Key to drop all bones."),
                        true
                );
                return;
            }

            int droppedNow = dropAllBonesAtOnce(client);
            if (droppedNow > 0) {
                totalDroppedStacks += droppedNow;
                resyncCheckTicks = RESYNC_SWEEP_DELAY_TICKS;
            }
        }
    }

    private static int dropAllBonesAtOnce(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) {
            return 0;
        }

        ScreenHandler handler = client.player.currentScreenHandler;
        if (handler == null) {
            return 0;
        }

        PlayerInventory playerInventory = client.player.inventory;
        int syncId = handler.syncId;
        int dropped = 0;

        for (Slot slot : handler.slots) {
            if (!isPlayerMainOrHotbarSlot(handler, slot, playerInventory)) {
                continue;
            }
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && stack.getItem() == Items.BONE) {
                client.interactionManager.clickSlot(
                        syncId,
                        slot.id,
                        1,
                        SlotActionType.THROW,
                        client.player
                );
                dropped++;
            }
        }

        return dropped;
    }

    private static boolean drainKeybind() {
        boolean pressed = false;
        while (dropBonesKey.wasPressed()) {
            pressed = true;
        }
        return pressed;
    }

    private static boolean isBoundKeyPressed(long windowHandle) {
        if (dropBonesKey.isUnbound()) {
            return false;
        }
        InputUtil.Key boundKey = KeyBindingHelper.getBoundKeyOf(dropBonesKey);
        if (boundKey.getCategory() == InputUtil.Type.KEYSYM && boundKey.getCode() != GLFW.GLFW_KEY_UNKNOWN) {
            return InputUtil.isKeyPressed(windowHandle, boundKey.getCode());
        }
        if (boundKey.getCategory() == InputUtil.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(windowHandle, boundKey.getCode()) == GLFW.GLFW_PRESS;
        }
        return false;
    }

    private static boolean isPlayerMainOrHotbarSlot(
            ScreenHandler handler,
            Slot slot,
            PlayerInventory playerInventory
    ) {
        if (slot.inventory != playerInventory) {
            return false;
        }

        if (handler instanceof PlayerScreenHandler) {
            // In PlayerScreenHandler, slots 9..44 are exclusively main inventory (9..35) and hotbar (36..44).
            return slot.id >= 9 && slot.id <= 44;
        }

        // In chests, server shop menus, and other HandledScreens, verify the slot's stack
        // belongs to playerInventory.main (indices 0..35) rather than armor or offhand.
        ItemStack stack = slot.getStack();
        if (stack.isEmpty()) {
            return false;
        }
        int limit = Math.min(PLAYER_MAIN_INVENTORY_SIZE, playerInventory.main.size());
        for (int i = 0; i < limit; i++) {
            if (playerInventory.main.get(i) == stack) {
                return true;
            }
        }
        return false;
    }

    private static void resetState() {
        wasKeyDown = false;
        resyncCheckTicks = -1;
        totalDroppedStacks = 0;
    }
}
