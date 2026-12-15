package dev.sandbox.qol.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.sandbox.qol.SandboxQol;
import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.Priority;
import dev.sandbox.qol.event.TickEvent;
import dev.sandbox.qol.feature.Feature;
import dev.sandbox.qol.feature.FeatureManager;
import dev.sandbox.qol.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Persists feature state (enabled, keybind, HUD flag, settings) and client settings to
 * {@code config/sandboxqol.json}. Writes are atomic and only happen when the serialized content
 * actually changed, so GUI edits are saved within a few seconds without any dirty tracking.
 */
public final class ConfigManager {
    private static final int FORMAT_VERSION = 1;
    private static final int AUTOSAVE_INTERVAL_TICKS = 100;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final FeatureManager features;
    private final ClientSettings settings;

    private String lastWritten = "";
    private boolean loaded;
    private int ticksSinceSave;

    public ConfigManager(EventBus bus, FeatureManager features, ClientSettings settings) {
        this.file = FabricLoader.getInstance().getConfigDir().resolve(SandboxQol.MOD_ID + ".json");
        this.features = features;
        this.settings = settings;
        bus.subscribe(TickEvent.Post.class, Priority.LOWEST, event -> {
            if (++ticksSinceSave >= AUTOSAVE_INTERVAL_TICKS) {
                ticksSinceSave = 0;
                save();
            }
        });
    }

    public Path getFile() {
        return file;
    }

    /** Reads the config file and applies it. Call once, after every feature is registered. */
    public void load() {
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement parsed = JsonParser.parseReader(reader);
                if (!parsed.isJsonObject()) {
                    throw new JsonParseException("Root element is not an object");
                }
                apply(parsed.getAsJsonObject());
            } catch (IOException | JsonParseException e) {
                SandboxQol.LOGGER.error("Could not read {}; keeping defaults", file, e);
                backupUnreadable();
            }
        }
        loaded = true;
        lastWritten = "";
        save();
    }

    /** Writes the config if anything changed since the last write. Safe to call at any time. */
    public void save() {
        if (!loaded) {
            return;
        }
        String json = GSON.toJson(render());
        if (json.equals(lastWritten)) {
            return;
        }
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            lastWritten = json;
        } catch (IOException e) {
            SandboxQol.LOGGER.error("Could not write {}", file, e);
        }
    }

    private JsonObject render() {
        JsonObject root = new JsonObject();
        root.addProperty("version", FORMAT_VERSION);
        root.add("client", settings.toJson());

        JsonObject featureRoot = new JsonObject();
        for (Feature feature : features.all()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("enabled", feature.isEnabled());
            entry.addProperty("key", feature.getKeyCode());
            entry.addProperty("hud", feature.isHudVisible());

            JsonObject settingValues = new JsonObject();
            for (Setting<?> setting : feature.getSettings()) {
                settingValues.add(setting.getName(), setting.serialize());
            }
            entry.add("settings", settingValues);
            featureRoot.add(feature.getName(), entry);
        }
        root.add("features", featureRoot);
        return root;
    }

    private void apply(JsonObject root) {
        JsonObject client = child(root, "client");
        if (client != null) {
            settings.fromJson(client);
        }

        JsonObject featureRoot = child(root, "features");
        if (featureRoot == null) {
            return;
        }
        for (Feature feature : features.all()) {
            JsonObject entry = child(featureRoot, feature.getName());
            if (entry == null) {
                continue;
            }
            try {
                applyFeature(feature, entry);
            } catch (RuntimeException e) {
                SandboxQol.LOGGER.error("Ignoring invalid config entry for {}", feature.getName(), e);
            }
        }
    }

    private void applyFeature(Feature feature, JsonObject entry) {
        JsonObject values = child(entry, "settings");
        if (values != null) {
            for (Setting<?> setting : feature.getSettings()) {
                if (values.has(setting.getName())) {
                    setting.deserialize(values.get(setting.getName()));
                }
            }
        }
        if (isNumber(entry.get("key"))) {
            feature.setKeyCode(entry.get("key").getAsInt());
        }
        if (isBoolean(entry.get("hud"))) {
            feature.setHudVisible(entry.get("hud").getAsBoolean());
        }
        if (isBoolean(entry.get("enabled"))) {
            feature.setEnabled(entry.get("enabled").getAsBoolean());
        }
    }

    private void backupUnreadable() {
        Path backup = file.resolveSibling(file.getFileName() + ".bak");
        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
            SandboxQol.LOGGER.warn("Moved unreadable config to {}", backup);
        } catch (IOException e) {
            SandboxQol.LOGGER.error("Could not back up unreadable config", e);
        }
    }

    private static JsonObject child(JsonObject parent, String key) {
        JsonElement element = parent.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static boolean isNumber(JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber();
    }

    private static boolean isBoolean(JsonElement element) {
        return element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean();
    }
}
