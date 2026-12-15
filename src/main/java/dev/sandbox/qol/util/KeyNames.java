package dev.sandbox.qol.util;

import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Map;

/** Human-readable names for GLFW key codes. */
public final class KeyNames {
    private static final Map<Integer, String> SPECIAL = Map.ofEntries(
            Map.entry(GLFW.GLFW_KEY_SPACE, "Space"),
            Map.entry(GLFW.GLFW_KEY_ESCAPE, "Escape"),
            Map.entry(GLFW.GLFW_KEY_ENTER, "Enter"),
            Map.entry(GLFW.GLFW_KEY_TAB, "Tab"),
            Map.entry(GLFW.GLFW_KEY_BACKSPACE, "Backspace"),
            Map.entry(GLFW.GLFW_KEY_INSERT, "Insert"),
            Map.entry(GLFW.GLFW_KEY_DELETE, "Delete"),
            Map.entry(GLFW.GLFW_KEY_RIGHT, "Right"),
            Map.entry(GLFW.GLFW_KEY_LEFT, "Left"),
            Map.entry(GLFW.GLFW_KEY_DOWN, "Down"),
            Map.entry(GLFW.GLFW_KEY_UP, "Up"),
            Map.entry(GLFW.GLFW_KEY_PAGE_UP, "Page Up"),
            Map.entry(GLFW.GLFW_KEY_PAGE_DOWN, "Page Down"),
            Map.entry(GLFW.GLFW_KEY_HOME, "Home"),
            Map.entry(GLFW.GLFW_KEY_END, "End"),
            Map.entry(GLFW.GLFW_KEY_CAPS_LOCK, "Caps Lock"),
            Map.entry(GLFW.GLFW_KEY_LEFT_SHIFT, "Left Shift"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_SHIFT, "Right Shift"),
            Map.entry(GLFW.GLFW_KEY_LEFT_CONTROL, "Left Ctrl"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_CONTROL, "Right Ctrl"),
            Map.entry(GLFW.GLFW_KEY_LEFT_ALT, "Left Alt"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_ALT, "Right Alt"),
            Map.entry(GLFW.GLFW_KEY_LEFT_SUPER, "Left Super"),
            Map.entry(GLFW.GLFW_KEY_RIGHT_SUPER, "Right Super"),
            Map.entry(GLFW.GLFW_KEY_MENU, "Menu")
    );

    private KeyNames() {
    }

    public static String of(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) {
            return "None";
        }
        String special = SPECIAL.get(key);
        if (special != null) {
            return special;
        }
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) {
            return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        }
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) {
            return "Num " + (key - GLFW.GLFW_KEY_KP_0);
        }
        String printable = GLFW.glfwGetKeyName(key, 0);
        if (printable != null && !printable.isEmpty()) {
            return printable.toUpperCase(Locale.ROOT);
        }
        return "Key " + key;
    }
}
