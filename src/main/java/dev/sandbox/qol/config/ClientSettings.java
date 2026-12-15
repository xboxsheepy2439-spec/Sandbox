package dev.sandbox.qol.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sandbox.qol.setting.BooleanSetting;
import dev.sandbox.qol.setting.Setting;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Settings that belong to the client as a whole rather than to a single feature. */
public final class ClientSettings {
    public final BooleanSetting hudEnabled =
            new BooleanSetting("HUD Overlay", "Show the on-screen overlay", true);
    public final BooleanSetting showFeatureList =
            new BooleanSetting("Feature List", "List active features in the overlay", true);
    public final BooleanSetting showFps =
            new BooleanSetting("FPS", "Show the frame rate in the overlay", true);
    public final BooleanSetting showCoords =
            new BooleanSetting("Coordinates", "Show player coordinates in the overlay", true);

    private final List<Setting<?>> all = List.of(hudEnabled, showFeatureList, showFps, showCoords);
    private int guiKey = GLFW.GLFW_KEY_RIGHT_SHIFT;

    public List<Setting<?>> getSettings() {
        return all;
    }

    public int getGuiKey() {
        return guiKey;
    }

    public void setGuiKey(int guiKey) {
        this.guiKey = guiKey;
    }

    public JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("guiKey", guiKey);
        for (Setting<?> setting : all) {
            object.add(setting.getName(), setting.serialize());
        }
        return object;
    }

    public void fromJson(JsonObject object) {
        JsonElement key = object.get("guiKey");
        if (key != null && key.isJsonPrimitive() && key.getAsJsonPrimitive().isNumber()) {
            guiKey = key.getAsInt();
        }
        for (Setting<?> setting : all) {
            if (object.has(setting.getName())) {
                setting.deserialize(object.get(setting.getName()));
            }
        }
    }
}
