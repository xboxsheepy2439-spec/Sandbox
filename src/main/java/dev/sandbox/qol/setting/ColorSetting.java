package dev.sandbox.qol.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A color stored as a packed 32-bit ARGB integer. */
public final class ColorSetting extends Setting<Integer> {
    public ColorSetting(String name, String description, int argb) {
        super(name, description, argb);
    }

    public ColorSetting(String name, String description, int red, int green, int blue, int alpha) {
        this(name, description, pack(red, green, blue, alpha));
    }

    public static int pack(int red, int green, int blue, int alpha) {
        return (clamp(alpha) << 24) | (clamp(red) << 16) | (clamp(green) << 8) | clamp(blue);
    }

    private static int clamp(int channel) {
        return Math.max(0, Math.min(255, channel));
    }

    public int argb() {
        return get();
    }

    public int red() {
        return (get() >> 16) & 0xFF;
    }

    public int green() {
        return (get() >> 8) & 0xFF;
    }

    public int blue() {
        return get() & 0xFF;
    }

    public int alpha() {
        return (get() >>> 24) & 0xFF;
    }

    public float redF() {
        return red() / 255.0f;
    }

    public float greenF() {
        return green() / 255.0f;
    }

    public float blueF() {
        return blue() / 255.0f;
    }

    public float alphaF() {
        return alpha() / 255.0f;
    }

    public void setChannels(int red, int green, int blue, int alpha) {
        set(pack(red, green, blue, alpha));
    }

    @Override
    protected Integer sanitize(Integer candidate) {
        return candidate == null ? getDefault() : candidate;
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get());
    }

    @Override
    public void deserialize(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            set(element.getAsInt());
        }
    }
}
