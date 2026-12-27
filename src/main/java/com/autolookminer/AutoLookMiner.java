package com.autolookminer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;

public class AutoLookMiner implements ClientModInitializer {
    private static PatternManager patterns;
    private static MinerController controller;

    public static PatternManager patterns() { return patterns; }
    public static MinerController controller() { return controller; }

    @Override
    public void onInitializeClient() {
        ConfigStorage storage = new ConfigStorage(
                FabricLoader.getInstance().getConfigDir().resolve("autolookminer.json"));
        patterns = new PatternManager(storage.load(), storage);
        patterns.save();
        controller = new MinerController(patterns);
        ModKeybindings keys = new ModKeybindings();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            keys.tick(client);
            controller.tick(client);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                client.execute(() -> controller.stop(client, "bağlantı kesildi")));
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> patterns.save());
    }
}
