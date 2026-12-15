package dev.sandbox.qol.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String name, String description, boolean defaultValue) {
        super(name, description, defaultValue);
    }

    public boolean isTrue() {
        return get();
    }

    public void toggle() {
        set(!get());
    }

    @Override
    protected Boolean sanitize(Boolean candidate) {
        return candidate != null && candidate;
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get());
    }

    @Override
    public void deserialize(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
            set(element.getAsBoolean());
        }
    }
}
