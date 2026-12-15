package dev.sandbox.qol.util;

/**
 * Lets a feature send a packet without it being re-dispatched as a {@code PacketEvent.Send}, which
 * would otherwise recurse into the same listener.
 */
public final class PacketBypass {
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private PacketBypass() {
    }

    public static boolean isActive() {
        return DEPTH.get()[0] > 0;
    }

    public static void run(Runnable action) {
        int[] depth = DEPTH.get();
        depth[0]++;
        try {
            action.run();
        } finally {
            depth[0]--;
        }
    }
}
