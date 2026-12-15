package dev.sandbox.qol.feature;

import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.KeyEvent;
import dev.sandbox.qol.event.Priority;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Owns every registered {@link Feature} and routes keybind presses to them. */
public final class FeatureManager {
    private final List<Feature> features = new ArrayList<>();
    private final Map<Class<? extends Feature>, Feature> byClass = new LinkedHashMap<>();
    private final Map<String, Feature> byName = new LinkedHashMap<>();

    public FeatureManager(EventBus bus) {
        bus.subscribe(KeyEvent.class, Priority.HIGH, this::onKey);
    }

    public <T extends Feature> T register(T feature) {
        String key = feature.getName().toLowerCase(Locale.ROOT);
        if (byName.containsKey(key) || byClass.containsKey(feature.getClass())) {
            throw new IllegalArgumentException("Feature already registered: " + feature.getName());
        }
        features.add(feature);
        byClass.put(feature.getClass(), feature);
        byName.put(key, feature);
        return feature;
    }

    public List<Feature> all() {
        return Collections.unmodifiableList(features);
    }

    public List<Feature> inCategory(Category category) {
        List<Feature> result = new ArrayList<>();
        for (Feature feature : features) {
            if (feature.getCategory() == category) {
                result.add(feature);
            }
        }
        return result;
    }

    public List<Feature> enabled() {
        List<Feature> result = new ArrayList<>();
        for (Feature feature : features) {
            if (feature.isEnabled()) {
                result.add(feature);
            }
        }
        return result;
    }

    public <T extends Feature> T get(Class<T> type) {
        Feature feature = byClass.get(type);
        if (feature == null) {
            throw new IllegalStateException("Feature not registered: " + type.getSimpleName());
        }
        return type.cast(feature);
    }

    public Optional<Feature> find(String name) {
        return Optional.ofNullable(byName.get(name.toLowerCase(Locale.ROOT)));
    }

    private void onKey(KeyEvent event) {
        if (event.getAction() != GLFW.GLFW_PRESS || MinecraftClient.getInstance().currentScreen != null) {
            return;
        }
        for (Feature feature : features) {
            int bound = feature.getKeyCode();
            if (bound != GLFW.GLFW_KEY_UNKNOWN && bound == event.getKey()) {
                feature.toggle();
            }
        }
    }
}
