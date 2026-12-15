package dev.sandbox.qol.gui;

import dev.sandbox.qol.config.ClientSettings;
import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.KeyEvent;
import dev.sandbox.qol.event.Priority;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.glfw.GLFW;

/** Opens and closes the {@link ClickGuiScreen} with the configured GUI key. */
public final class GuiController {
    private final ClientSettings settings;

    public GuiController(EventBus bus, ClientSettings settings) {
        this.settings = settings;
        bus.subscribe(KeyEvent.class, Priority.HIGH, this::onKey);
    }

    private void onKey(KeyEvent event) {
        if (event.getAction() != GLFW.GLFW_PRESS || event.getKey() != settings.getGuiKey()) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        Screen current = mc.currentScreen;
        if (current instanceof ClickGuiScreen gui) {
            if (!gui.isListening()) {
                mc.setScreen(null);
            }
        } else if (current == null && mc.player != null) {
            mc.setScreen(new ClickGuiScreen());
        }
    }
}
