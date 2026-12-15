package dev.sandbox.qol.event;

import net.minecraft.client.util.math.MatrixStack;

/** Fired while the world is being rendered, with the camera-relative matrix stack. */
public final class Render3DEvent extends Event {
    private final MatrixStack matrices;
    private final float tickDelta;

    public Render3DEvent(MatrixStack matrices, float tickDelta) {
        this.matrices = matrices;
        this.tickDelta = tickDelta;
    }

    public MatrixStack getMatrices() {
        return matrices;
    }

    public float getTickDelta() {
        return tickDelta;
    }
}
