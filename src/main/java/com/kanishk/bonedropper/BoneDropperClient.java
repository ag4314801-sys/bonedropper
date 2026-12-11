package com.kanishk.bonedropper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public class BoneDropperClient implements ClientModInitializer {
    private static final int INVENTORY_SLOT_START = 9;
    private static final int INVENTORY_SLOT_END = 44;

    private static KeyBinding dropBonesKey;

    @Override
    public void onInitializeClient() {
        dropBonesKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bonedropper.drop_bones",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                "category.bonedropper"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (dropBonesKey.wasPressed()) {
                if (client.player == null || client.interactionManager == null) {
                    continue;
                }
                if (client.currentScreen != null || !client.player.isSneaking()) {
                    continue;
                }
                dropBones(client);
            }
        });
    }

    private static void dropBones(MinecraftClient client) {
        PlayerScreenHandler handler = client.player.playerScreenHandler;
        int syncId = handler.syncId;
        int droppedStacks = 0;

        for (int slot = INVENTORY_SLOT_START; slot <= INVENTORY_SLOT_END; slot++) {
            ItemStack stack = handler.getSlot(slot).getStack();
            if (!stack.isEmpty() && stack.getItem() == Items.BONE) {
                client.interactionManager.clickSlot(
                        syncId,
                        slot,
                        1,
                        SlotActionType.THROW,
                        client.player
                );
                droppedStacks++;
            }
        }

        if (droppedStacks > 0) {
            client.player.sendMessage(
                    new LiteralText("Dropped " + droppedStacks + " stack(s) of bones."),
                    true
            );
        }
    }
}
