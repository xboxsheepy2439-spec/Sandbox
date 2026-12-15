package dev.sandbox.qol.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class EnumSetting<E extends Enum<E>> extends Setting<E> {
    private final Class<E> type;
    private final E[] constants;

    public EnumSetting(String name, String description, E defaultValue) {
        super(name, description, defaultValue);
        this.type = defaultValue.getDeclaringClass();
        this.constants = type.getEnumConstants();
    }

    public E[] getConstants() {
        return constants.clone();
    }

    public void cycle(boolean forward) {
        int next = (get().ordinal() + (forward ? 1 : constants.length - 1)) % constants.length;
        set(constants[next]);
    }

    @Override
    protected E sanitize(E candidate) {
        return candidate == null ? getDefault() : candidate;
    }

    @Override
    public JsonElement serialize() {
        return new JsonPrimitive(get().name());
    }

    @Override
    public void deserialize(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return;
        }
        try {
            set(Enum.valueOf(type, element.getAsString()));
        } catch (IllegalArgumentException ignored) {
            // Unknown constant (renamed or removed in a newer version): keep the current value.
        }
    }
}
