package dev.sandbox.qol;

import dev.sandbox.qol.config.ClientSettings;
import dev.sandbox.qol.config.ConfigManager;
import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.Render3DEvent;
import dev.sandbox.qol.event.TickEvent;
import dev.sandbox.qol.feature.FeatureManager;
import dev.sandbox.qol.gui.GuiController;
import dev.sandbox.qol.hud.HudOverlay;
import dev.sandbox.qol.input.KeyPoller;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SandboxQol implements ClientModInitializer {
    public static final String MOD_ID = "sandboxqol";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final EventBus EVENTS = new EventBus(LOGGER);
    private static ClientSettings settings;
    private static FeatureManager features;
    private static KeyPoller keys;
    private static ConfigManager config;

    public static EventBus events() {
        return EVENTS;
    }

    public static ClientSettings settings() {
        return require(settings);
    }

    public static FeatureManager features() {
        return require(features);
    }

    public static KeyPoller keys() {
        return require(keys);
    }

    public static ConfigManager config() {
        return require(config);
    }

    private static <T> T require(T value) {
        if (value == null) {
            throw new IllegalStateException("SandboxQol has not been initialized yet");
        }
        return value;
    }

    @Override
    public void onInitializeClient() {
        settings = new ClientSettings();
        features = new FeatureManager(EVENTS);
        keys = new KeyPoller(EVENTS, features, settings);
        config = new ConfigManager(EVENTS, features, settings);
        new GuiController(EVENTS, settings);
        new HudOverlay(EVENTS, features, settings);

        ClientTickEvents.START_CLIENT_TICK.register(client -> EVENTS.post(TickEvent.Pre.INSTANCE));
        ClientTickEvents.END_CLIENT_TICK.register(client -> EVENTS.post(TickEvent.Post.INSTANCE));

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            MatrixStack matrices = context.matrices();
            if (matrices == null) {
                return;
            }
            float tickDelta = MinecraftClient.getInstance().getRenderTickCounter().getTickProgress(false);
            EVENTS.post(new Render3DEvent(matrices, tickDelta));
        });

        ClientLifecycleEvents.CLIENT_STARTED.register(client -> config.load());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());

        LOGGER.info("Sandbox QoL initialized");
    }
}
