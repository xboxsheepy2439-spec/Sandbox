package dev.sandbox.qol.feature;

import dev.sandbox.qol.SandboxQol;
import dev.sandbox.qol.event.Event;
import dev.sandbox.qol.event.Priority;
import dev.sandbox.qol.event.Subscription;
import dev.sandbox.qol.setting.BooleanSetting;
import dev.sandbox.qol.setting.ColorSetting;
import dev.sandbox.qol.setting.DoubleSetting;
import dev.sandbox.qol.setting.EnumSetting;
import dev.sandbox.qol.setting.Setting;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Base class for every toggleable module. Subclasses register event handlers with
 * {@link #listen} from {@link #onEnable()}; those subscriptions are removed automatically when the
 * feature is disabled.
 */
public abstract class Feature {
    protected final MinecraftClient mc = MinecraftClient.getInstance();

    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting<?>> settings = new ArrayList<>();
    private final List<Subscription> subscriptions = new ArrayList<>();

    private int keyCode = GLFW.GLFW_KEY_UNKNOWN;
    private boolean enabled;
    private boolean hudVisible = true;

    protected Feature(String name, String description, Category category) {
        this.name = Objects.requireNonNull(name, "name");
        this.description = Objects.requireNonNull(description, "description");
        this.category = Objects.requireNonNull(category, "category");
    }

    protected Feature(String name, String description, Category category, int defaultKey) {
        this(name, description, category);
        this.keyCode = defaultKey;
    }

    public final String getName() {
        return name;
    }

    public final String getDescription() {
        return description;
    }

    public final Category getCategory() {
        return category;
    }

    public final List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public final int getKeyCode() {
        return keyCode;
    }

    public final void setKeyCode(int keyCode) {
        this.keyCode = keyCode;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final boolean isHudVisible() {
        return hudVisible;
    }

    public final void setHudVisible(boolean hudVisible) {
        this.hudVisible = hudVisible;
    }

    public final void toggle() {
        setEnabled(!enabled);
    }

    public final void setEnabled(boolean value) {
        if (enabled == value) {
            return;
        }
        enabled = value;
        if (value) {
            try {
                onEnable();
            } catch (Throwable t) {
                SandboxQol.LOGGER.error("Feature {} failed to enable", name, t);
                unsubscribeAll();
                enabled = false;
            }
        } else {
            unsubscribeAll();
            try {
                onDisable();
            } catch (Throwable t) {
                SandboxQol.LOGGER.error("Feature {} failed to disable cleanly", name, t);
            }
        }
    }

    /** Register event handlers here via {@link #listen}. Runs after {@link #isEnabled()} becomes true. */
    protected void onEnable() {
    }

    /** Restore any state changed while enabled. Event handlers are already detached. */
    protected void onDisable() {
    }

    /** Short suffix shown next to the name in the HUD list, or null for none. */
    public String getHudInfo() {
        return null;
    }

    protected final <T extends Event> void listen(Class<T> type, Consumer<? super T> handler) {
        listen(type, Priority.NORMAL, handler);
    }

    protected final <T extends Event> void listen(Class<T> type, int priority, Consumer<? super T> handler) {
        if (!enabled) {
            throw new IllegalStateException("listen() is only valid while the feature is enabled: " + name);
        }
        subscriptions.add(SandboxQol.events().subscribe(type, priority, handler));
    }

    private void unsubscribeAll() {
        for (Subscription subscription : subscriptions) {
            subscription.unsubscribe();
        }
        subscriptions.clear();
    }

    protected final BooleanSetting bool(String settingName, String settingDescription, boolean defaultValue) {
        return add(new BooleanSetting(settingName, settingDescription, defaultValue));
    }

    protected final DoubleSetting number(String settingName, String settingDescription, double defaultValue,
                                         double min, double max, double step) {
        return add(new DoubleSetting(settingName, settingDescription, defaultValue, min, max, step));
    }

    protected final <E extends Enum<E>> EnumSetting<E> choice(String settingName, String settingDescription,
                                                              E defaultValue) {
        return add(new EnumSetting<>(settingName, settingDescription, defaultValue));
    }

    protected final ColorSetting color(String settingName, String settingDescription, int argb) {
        return add(new ColorSetting(settingName, settingDescription, argb));
    }

    private <S extends Setting<?>> S add(S setting) {
        for (Setting<?> existing : settings) {
            if (existing.getName().equalsIgnoreCase(setting.getName())) {
                throw new IllegalArgumentException("Duplicate setting '" + setting.getName() + "' in " + name);
            }
        }
        settings.add(setting);
        return setting;
    }
}
