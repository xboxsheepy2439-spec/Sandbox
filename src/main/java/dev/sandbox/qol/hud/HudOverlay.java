package dev.sandbox.qol.hud;

import dev.sandbox.qol.config.ClientSettings;
import dev.sandbox.qol.event.EventBus;
import dev.sandbox.qol.event.Render2DEvent;
import dev.sandbox.qol.feature.Feature;
import dev.sandbox.qol.feature.FeatureManager;
import dev.sandbox.qol.gui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Draws the active feature list (top right) and FPS/coordinates (top left). */
public final class HudOverlay {
    private static final int LINE_HEIGHT = 10;

    private final FeatureManager features;
    private final ClientSettings settings;

    public HudOverlay(EventBus bus, FeatureManager features, ClientSettings settings) {
        this.features = features;
        this.settings = settings;
        bus.subscribe(Render2DEvent.class, this::render);
    }

    private void render(Render2DEvent event) {
        if (!settings.hudEnabled.isTrue()) {
            return;
        }
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        TextRenderer font = mc.textRenderer;
        DrawContext context = event.getContext();

        if (settings.showFeatureList.isTrue()) {
            drawFeatureList(context, font, mc.getWindow().getScaledWidth());
        }

        int y = 3;
        if (settings.showFps.isTrue()) {
            context.drawTextWithShadow(font, mc.getCurrentFps() + " FPS", 3, y, Theme.TEXT);
            y += LINE_HEIGHT;
        }
        if (settings.showCoords.isTrue()) {
            String coords = String.format(Locale.ROOT, "XYZ %.1f / %.1f / %.1f",
                    mc.player.getX(), mc.player.getY(), mc.player.getZ());
            context.drawTextWithShadow(font, coords, 3, y, Theme.TEXT);
        }
    }

    private void drawFeatureList(DrawContext context, TextRenderer font, int screenWidth) {
        List<Feature> visible = new ArrayList<>();
        for (Feature feature : features.all()) {
            if (feature.isEnabled() && feature.isHudVisible()) {
                visible.add(feature);
            }
        }
        if (visible.isEmpty()) {
            return;
        }
        visible.sort((a, b) -> Integer.compare(font.getWidth(label(b)), font.getWidth(label(a))));

        int y = 3;
        for (Feature feature : visible) {
            String label = label(feature);
            int width = font.getWidth(label);
            int x = screenWidth - width - 4;
            context.fill(x - 2, y - 1, screenWidth, y + LINE_HEIGHT - 1, Theme.HUD_BAR);
            context.fill(screenWidth - 1, y - 1, screenWidth, y + LINE_HEIGHT - 1,
                    Theme.categoryColor(feature.getCategory()));
            context.drawTextWithShadow(font, label, x, y, Theme.categoryColor(feature.getCategory()));
            y += LINE_HEIGHT;
        }
    }

    private static String label(Feature feature) {
        String info = feature.getHudInfo();
        return info == null || info.isEmpty() ? feature.getName() : feature.getName() + " " + info;
    }
}
