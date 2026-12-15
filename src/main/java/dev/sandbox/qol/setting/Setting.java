package dev.sandbox.qol.setting;

import com.google.gson.JsonElement;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** A named, typed, persistable value belonging to a feature. */
public abstract class Setting<T> {
    private final String name;
    private final String description;
    private final T defaultValue;
    private T value;
    private BooleanSupplier visibility = () -> true;
    private Consumer<T> changeListener;

    protected Setting(String name, String description, T defaultValue) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final T get() {
        return value;
    }

    public final T getDefault() {
        return defaultValue;
    }

    public final void set(T newValue) {
        T sanitized = sanitize(newValue);
        if (Objects.equals(sanitized, value)) {
            return;
        }
        this.value = sanitized;
        if (changeListener != null) {
            changeListener.accept(sanitized);
        }
    }

    public final void reset() {
        set(defaultValue);
    }

    /** Hides this setting in the GUI while the supplier returns false. */
    public final Setting<T> visibleWhen(BooleanSupplier supplier) {
        this.visibility = Objects.requireNonNull(supplier, "supplier");
        return this;
    }

    public final boolean isVisible() {
        return visibility.getAsBoolean();
    }

    public final Setting<T> onChange(Consumer<T> listener) {
        this.changeListener = listener;
        return this;
    }

    /** Normalizes a candidate value (clamping, snapping, null handling) before it is stored. */
    protected T sanitize(T candidate) {
        return candidate;
    }

    public abstract JsonElement serialize();

    /** Restores the value from JSON; malformed input leaves the current value untouched. */
    public abstract void deserialize(JsonElement element);
}
