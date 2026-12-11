package com.kanishk.bonedropper;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.LiteralText;
import org.lwjgl.glfw.GLFW;

public class BoneDropperClient implements ClientModInitializer {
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
                dropOnlyBones(client);
            }
        });
    }

    private void dropOnlyBones(MinecraftClient client) {
        if (client.player == null || client.interactionManager == null) return;
        if (client.currentScreen != null) return;

        // Safety lock: must be sneaking (holding Shift) so accidental combat taps do nothing
        if (!client.player.isSneaking()) {
            return;
        }

        int syncId = client.player.playerScreenHandler.syncId;
        int droppedStacks = 0;

        // Loops ONLY through main inventory (9-35) and hotbar (36-44), skipping armor/offhand
        for (int slot = 9; slot <= 44; slot++) {
            ItemStack stack = client.player.playerScreenHandler.getSlot(slot).getStack();

            // Strictly checks for regular bones only — never drops any other item
            if (!stack.isEmpty() && stack.getItem() == Items.BONE) {
                client.interactionManager.clickSlot(syncId, slot, 1, SlotActionType.THROW, client.player);
                droppedStacks++;
            }
        }

        if (droppedStacks > 0) {
            client.player.sendMessage(new LiteralText("§aDropped " + droppedStacks + " stack(s) of bones."), true);
        }
    }
}
