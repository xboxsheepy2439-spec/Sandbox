package dev.sandbox.qol.event;

/** Listener ordering constants. Higher values run first. */
public final class Priority {
    public static final int HIGHEST = 100;
    public static final int HIGH = 50;
    public static final int NORMAL = 0;
    public static final int LOW = -50;
    public static final int LOWEST = -100;

    private Priority() {
    }
}
