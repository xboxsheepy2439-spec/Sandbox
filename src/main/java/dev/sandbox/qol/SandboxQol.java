package dev.sandbox.qol;

import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.TickEvent;
import dev.sandbox.qol.feature.FeatureManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SandboxQol implements ClientModInitializer {
    public static final String MOD_ID = "sandboxqol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final EventBus EVENTS = new EventBus(LOGGER);
    private static FeatureManager features;

    public static EventBus events() {
        return EVENTS;
    }

    public static FeatureManager features() {
        if (features == null) {
            throw new IllegalStateException("SandboxQol has not been initialized yet");
        }
        return features;
    }

    @Override
    public void onInitializeClient() {
        features = new FeatureManager(EVENTS);

        ClientTickEvents.START_CLIENT_TICK.register(client -> EVENTS.post(TickEvent.Pre.INSTANCE));
        ClientTickEvents.END_CLIENT_TICK.register(client -> EVENTS.post(TickEvent.Post.INSTANCE));

        LOGGER.info("Sandbox QoL initialized");
    }
}
