package com.dexter.client;

import com.dexter.client.hud.Hud;
import com.dexter.client.module.Modules;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DexterClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("dexter");

    @Override
    public void onInitializeClient() {
        Modules.init();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Modules.tick(client);
            Hud.tick(client);
        });
        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context));
        LOGGER.info("Dexter Client loaded: {} modules", Modules.all().size());
    }
}
