package dev.sandbox.qol.event;

/** Raw GLFW keyboard input. Cancelling prevents the game from handling the key. */
public final class KeyEvent extends CancellableEvent {
    private final int key;
    private final int scancode;
    private final int action;
    private final int modifiers;

    public KeyEvent(int key, int scancode, int action, int modifiers) {
        this.key = key;
        this.scancode = scancode;
        this.action = action;
        this.modifiers = modifiers;
    }

    public int getKey() {
        return key;
    }

    public int getScancode() {
        return scancode;
    }

    /** One of {@code GLFW.GLFW_PRESS}, {@code GLFW_RELEASE}, {@code GLFW_REPEAT}. */
    public int getAction() {
        return action;
    }

    public int getModifiers() {
        return modifiers;
    }
}
