package dev.sandbox.qol.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class DoubleSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public DoubleSetting(String name, String description, double defaultValue, double min, double max, double step) {
        super(name, description, snap(defaultValue, min, max, step));
        if (min > max) {
            throw new IllegalArgumentException("min > max for setting " + name);
        }
        if (step <= 0) {
            throw new IllegalArgumentException("step must be positive for setting " + name);
        }
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    public double asDouble() {
        return get();
    }

    public float asFloat() {
        return get().floatValue();
    }

    public int asInt() {
        return (int) Math.round(get());
    }

    /** Position of the current value within [min, max] as a 0..1 fraction, for slider rendering. */
    public double getFraction() {
        return max == min ? 0.0 : (get() - min) / (max - min);
    }

    @Override
    protected Double sanitize(Double candidate) {
        if (candidate == null || candidate.isNaN() || candidate.isInfinite()) {
            return getDefault();
        }
        return snap(candidate, min, max, step);
    }

    private static double snap(double value, double min, double max, double step) {
        double clamped = Math.max(min, Math.min(max, value));
        double snapped = min + Math.round((clamped - min) / step) * step;
        snapped = Math.max(min, Math.min(max, snapped));
        return Math.round(snapped * 1_000_000.0) / 1_000_000.0;
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get());
    }

    @Override
    public void deserialize(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            set(element.getAsDouble());
        }
    }
}
