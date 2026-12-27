package com.autolookminer;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

public class ModKeybindings {
    private final KeyMapping toggle;
    private final KeyMapping capture;
    private final KeyMapping menu;

    public ModKeybindings() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("autolookminer", "main"));
        toggle = register("toggle", GLFW.GLFW_KEY_K, category);
        capture = register("capture", GLFW.GLFW_KEY_J, category);
        menu = register("menu", GLFW.GLFW_KEY_O, category);
    }

    private static KeyMapping register(String id, int key, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.autolookminer." + id, InputConstants.Type.KEYSYM, key, category));
    }

    public void tick(Minecraft client) {
        while (toggle.consumeClick()) {
            AutoLookMiner.controller().toggle(client);
        }
        while (capture.consumeClick()) {
            LocalPlayer player = client.player;
            if (player == null || client.level == null) continue;
            PatternManager patterns = AutoLookMiner.patterns();
            Step step = new Step(player.getYRot(), player.getXRot(), patterns.config().defaultDuration);
            patterns.addStep(step);
            MinerController.message(client, String.format(Locale.ROOT, "adım %d kaydedildi (%.1f / %.1f)",
                    patterns.steps().size(), step.yaw, step.pitch));
        }
        while (menu.consumeClick()) {
            if (client.gui.screen() == null) {
                client.gui.setScreen(new ModConfigScreen(null));
            }
        }
    }
}
