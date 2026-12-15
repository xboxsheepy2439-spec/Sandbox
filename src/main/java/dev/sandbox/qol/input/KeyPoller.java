package dev.sandbox.qol.input;

import dev.sandbox.qol.config.ClientSettings;
import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.KeyEvent;
import dev.sandbox.qol.feature.Feature;
import dev.sandbox.qol.feature.FeatureManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

/**
 * Polls GLFW once per client tick for every bound feature key and the GUI key, and posts
 * {@link KeyEvent}s on press and release edges. Polling avoids depending on the keyboard handler's
 * internal method signature, which changes between Minecraft versions.
 */
public final class KeyPoller {
    private final EventBus bus;
    private final FeatureManager features;
    private final ClientSettings settings;
    private final Set<Integer> down = new HashSet<>();
    private final Set<Integer> watched = new HashSet<>();

    public KeyPoller(EventBus bus, FeatureManager features, ClientSettings settings) {
        this.bus = bus;
        this.features = features;
        this.settings = settings;
    }

    public void poll(MinecraftClient mc) {
        Window window = mc.getWindow();
        if (window == null || !mc.isWindowFocused()) {
            return;
        }
        long handle = window.getHandle();

        watched.clear();
        watched.add(settings.getGuiKey());
        for (Feature feature : features.all()) {
            watched.add(feature.getKeyCode());
        }
        down.retainAll(watched);

        int modifiers = readModifiers(handle);
        for (int key : watched) {
            if (key < GLFW.GLFW_KEY_SPACE || key > GLFW.GLFW_KEY_LAST) {
                continue;
            }
            boolean pressed = GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
            if (pressed && down.add(key)) {
                bus.post(new KeyEvent(key, GLFW.glfwGetKeyScancode(key), GLFW.GLFW_PRESS, modifiers));
            } else if (!pressed && down.remove(key)) {
                bus.post(new KeyEvent(key, GLFW.glfwGetKeyScancode(key), GLFW.GLFW_RELEASE, modifiers));
            }
        }
    }

    private static int readModifiers(long handle) {
        int modifiers = 0;
        if (isDown(handle, GLFW.GLFW_KEY_LEFT_SHIFT) || isDown(handle, GLFW.GLFW_KEY_RIGHT_SHIFT)) {
            modifiers |= GLFW.GLFW_MOD_SHIFT;
        }
        if (isDown(handle, GLFW.GLFW_KEY_LEFT_CONTROL) || isDown(handle, GLFW.GLFW_KEY_RIGHT_CONTROL)) {
            modifiers |= GLFW.GLFW_MOD_CONTROL;
        }
        if (isDown(handle, GLFW.GLFW_KEY_LEFT_ALT) || isDown(handle, GLFW.GLFW_KEY_RIGHT_ALT)) {
            modifiers |= GLFW.GLFW_MOD_ALT;
        }
        return modifiers;
    }

    private static boolean isDown(long handle, int key) {
        return GLFW.glfwGetKey(handle, key) == GLFW.GLFW_PRESS;
    }
}
