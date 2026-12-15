package dev.sandbox.qol.gui;

import dev.sandbox.qol.SandboxQol;
import dev.sandbox.qol.feature.Category;
import dev.sandbox.qol.feature.Feature;
import dev.sandbox.qol.setting.BooleanSetting;
import dev.sandbox.qol.setting.ColorSetting;
import dev.sandbox.qol.setting.DoubleSetting;
import dev.sandbox.qol.setting.EnumSetting;
import dev.sandbox.qol.setting.Setting;
import dev.sandbox.qol.util.KeyNames;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleConsumer;

/**
 * Category-panel ClickGUI. Left click toggles a feature, right click expands its settings, middle
 * click starts keybind capture. Panels can be dragged by their header, collapsed with right click,
 * and scrolled with the mouse wheel. Layout is rebuilt every frame, so rendering and hit-testing
 * always agree.
 */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 124;
    private static final int HEADER_HEIGHT = 16;
    private static final int ROW_HEIGHT = 13;
    private static final int PANEL_GAP = 6;
    private static final int PADDING = 4;
    private static final int INDENT = 5;
    private static final String[] CHANNEL_NAMES = {"Red", "Green", "Blue", "Alpha"};

    private enum RowType { FEATURE, BIND, HUD, BOOL, SLIDER, ENUM, COLOR, CHANNEL }

    private record Row(RowType type, Feature feature, Setting<?> setting, int channel) {
    }

    private static final class PanelState {
        private int x;
        private int y;
        private double scroll;
        private boolean collapsed;
    }

    private static final Map<Category, PanelState> PANELS = new EnumMap<>(Category.class);
    private static final Set<Feature> EXPANDED = new HashSet<>();
    private static final Set<ColorSetting> COLOR_OPEN = new HashSet<>();

    private Feature listening;
    private Category draggedPanel;
    private int dragOffsetX;
    private int dragOffsetY;
    private DoubleConsumer sliderSink;
    private int sliderLeft;
    private int sliderRight;
    private String tooltip;

    public ClickGuiScreen() {
        super(Text.literal("Sandbox QoL"));
    }

    public boolean isListening() {
        return listening != null;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return listening == null;
    }

    // ------------------------------------------------------------------ layout

    private static PanelState panel(Category category) {
        return PANELS.computeIfAbsent(category, key -> {
            PanelState state = new PanelState();
            state.x = 8 + key.ordinal() * (PANEL_WIDTH + PANEL_GAP);
            state.y = 8;
            return state;
        });
    }

    private static TextRenderer font() {
        return MinecraftClient.getInstance().textRenderer;
    }

    private List<Row> rows(Category category) {
        List<Row> rows = new ArrayList<>();
        for (Feature feature : SandboxQol.features().inCategory(category)) {
            rows.add(new Row(RowType.FEATURE, feature, null, 0));
            if (!EXPANDED.contains(feature)) {
                continue;
            }
            rows.add(new Row(RowType.BIND, feature, null, 0));
            rows.add(new Row(RowType.HUD, feature, null, 0));
            for (Setting<?> setting : feature.getSettings()) {
                if (!setting.isVisible()) {
                    continue;
                }
                if (setting instanceof BooleanSetting) {
                    rows.add(new Row(RowType.BOOL, feature, setting, 0));
                } else if (setting instanceof DoubleSetting) {
                    rows.add(new Row(RowType.SLIDER, feature, setting, 0));
                } else if (setting instanceof EnumSetting<?>) {
                    rows.add(new Row(RowType.ENUM, feature, setting, 0));
                } else if (setting instanceof ColorSetting color) {
                    rows.add(new Row(RowType.COLOR, feature, setting, 0));
                    if (COLOR_OPEN.contains(color)) {
                        for (int channel = 0; channel < 4; channel++) {
                            rows.add(new Row(RowType.CHANNEL, feature, setting, channel));
                        }
                    }
                }
            }
        }
        return rows;
    }

    private int bodyHeight(PanelState state, int rowCount) {
        int content = rowCount * ROW_HEIGHT;
        int available = Math.max(ROW_HEIGHT * 3, height - state.y - HEADER_HEIGHT - 8);
        return Math.min(content, available);
    }

    private void clampPanel(PanelState state, int rowCount) {
        state.x = Math.max(0, Math.min(state.x, Math.max(0, width - PANEL_WIDTH)));
        state.y = Math.max(0, Math.min(state.y, Math.max(0, height - HEADER_HEIGHT)));
        int maxScroll = Math.max(0, rowCount * ROW_HEIGHT - bodyHeight(state, rowCount));
        state.scroll = Math.max(0, Math.min(state.scroll, maxScroll));
    }

    // ------------------------------------------------------------------ rendering

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        pollDrag(mouseX, mouseY);
        tooltip = null;

        context.fill(0, 0, width, height, Theme.BACKDROP);

        for (Category category : Category.values()) {
            renderPanel(context, category, mouseX, mouseY);
        }

        if (tooltip != null && !tooltip.isEmpty()) {
            TextRenderer font = font();
            int textWidth = font.getWidth(tooltip);
            int x = Math.min(mouseX + 8, width - textWidth - 8);
            int y = Math.min(mouseY + 10, height - 16);
            context.fill(x - 3, y - 3, x + textWidth + 3, y + 11, Theme.TOOLTIP_BG);
            context.drawTextWithShadow(font, tooltip, x, y, Theme.TEXT);
        }
    }

    private void renderPanel(DrawContext context, Category category, int mouseX, int mouseY) {
        PanelState state = panel(category);
        List<Row> rows = rows(category);
        clampPanel(state, rows.size());

        int x = state.x;
        int y = state.y;
        context.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, Theme.HEADER);
        context.fill(x, y + HEADER_HEIGHT - 1, x + PANEL_WIDTH, y + HEADER_HEIGHT, Theme.categoryColor(category));
        context.drawTextWithShadow(font(), category.getDisplayName(), x + PADDING, y + 4, Theme.TEXT);

        if (state.collapsed || rows.isEmpty()) {
            return;
        }

        int bodyTop = y + HEADER_HEIGHT;
        int bodyHeight = bodyHeight(state, rows.size());
        int bodyBottom = bodyTop + bodyHeight;
        context.fill(x, bodyTop, x + PANEL_WIDTH, bodyBottom, Theme.BODY);

        boolean mouseInBody = mouseX >= x && mouseX < x + PANEL_WIDTH && mouseY >= bodyTop && mouseY < bodyBottom;

        context.enableScissor(x, bodyTop, x + PANEL_WIDTH, bodyBottom);
        for (int i = 0; i < rows.size(); i++) {
            int rowY = bodyTop + i * ROW_HEIGHT - (int) state.scroll;
            if (rowY + ROW_HEIGHT < bodyTop || rowY > bodyBottom) {
                continue;
            }
            boolean hovered = mouseInBody && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            renderRow(context, rows.get(i), x, rowY, hovered);
        }
        context.disableScissor();
    }

    private void renderRow(DrawContext context, Row row, int x, int y, boolean hovered) {
        TextRenderer font = font();
        int right = x + PANEL_WIDTH;
        int textY = y + 3;
        int labelWidth = PANEL_WIDTH - 2 * PADDING;

        switch (row.type()) {
            case FEATURE -> {
                Feature feature = row.feature();
                context.fill(x, y, right, y + ROW_HEIGHT, feature.isEnabled() ? Theme.ACCENT_DIM : Theme.ROW);
                if (hovered) {
                    context.fill(x, y, right, y + ROW_HEIGHT, Theme.ROW_HOVER);
                    tooltip = feature.getDescription();
                }
                context.drawTextWithShadow(font, font.trimToWidth(feature.getName(), labelWidth - 10),
                        x + PADDING, textY, feature.isEnabled() ? Theme.TEXT : Theme.TEXT_DIM);
                context.drawTextWithShadow(font, EXPANDED.contains(feature) ? "-" : "+",
                        right - PADDING - 5, textY, Theme.TEXT_DIM);
            }
            case BIND -> {
                background(context, x, y, right, hovered);
                String value = listening == row.feature() ? "..." : KeyNames.of(row.feature().getKeyCode());
                context.drawTextWithShadow(font, font.trimToWidth("Bind: " + value, labelWidth - INDENT),
                        x + PADDING + INDENT, textY, listening == row.feature() ? Theme.ACCENT : Theme.TEXT_DIM);
                if (hovered) {
                    tooltip = "Click or middle-click to bind, right-click to clear";
                }
            }
            case HUD -> {
                background(context, x, y, right, hovered);
                boolean on = row.feature().isHudVisible();
                context.drawTextWithShadow(font, "Show in HUD", x + PADDING + INDENT, textY, Theme.TEXT_DIM);
                drawRightAligned(context, font, on ? "ON" : "OFF", right - PADDING, textY, on ? Theme.ON : Theme.OFF);
            }
            case BOOL -> {
                BooleanSetting setting = (BooleanSetting) row.setting();
                background(context, x, y, right, hovered);
                context.drawTextWithShadow(font, font.trimToWidth(setting.getName(), labelWidth - 28),
                        x + PADDING + INDENT, textY, Theme.TEXT_DIM);
                drawRightAligned(context, font, setting.isTrue() ? "ON" : "OFF", right - PADDING, textY,
                        setting.isTrue() ? Theme.ON : Theme.OFF);
                if (hovered) {
                    tooltip = setting.getDescription();
                }
            }
            case SLIDER -> {
                DoubleSetting setting = (DoubleSetting) row.setting();
                background(context, x, y, right, hovered);
                int left = x + INDENT;
                int filled = (int) Math.round((PANEL_WIDTH - 2 * INDENT) * setting.getFraction());
                context.fill(left, y, left + filled, y + ROW_HEIGHT, Theme.ACCENT_DIM);
                String value = setting.getStep() >= 1.0
                        ? String.valueOf(setting.asInt())
                        : String.format(Locale.ROOT, "%.2f", setting.asDouble());
                context.drawTextWithShadow(font, font.trimToWidth(setting.getName(), labelWidth - 34),
                        x + PADDING + INDENT, textY, Theme.TEXT);
                drawRightAligned(context, font, value, right - PADDING - INDENT, textY, Theme.TEXT);
                if (hovered) {
                    tooltip = setting.getDescription();
                }
            }
            case ENUM -> {
                EnumSetting<?> setting = (EnumSetting<?>) row.setting();
                background(context, x, y, right, hovered);
                String label = setting.getName() + ": " + setting.get().name();
                context.drawTextWithShadow(font, font.trimToWidth(label, labelWidth - INDENT),
                        x + PADDING + INDENT, textY, Theme.TEXT_DIM);
                if (hovered) {
                    tooltip = setting.getDescription();
                }
            }
            case COLOR -> {
                ColorSetting setting = (ColorSetting) row.setting();
                background(context, x, y, right, hovered);
                context.drawTextWithShadow(font, font.trimToWidth(setting.getName(), labelWidth - 22),
                        x + PADDING + INDENT, textY, Theme.TEXT_DIM);
                context.fill(right - PADDING - 12, y + 2, right - PADDING, y + ROW_HEIGHT - 2,
                        0xFF000000 | (setting.argb() & 0x00FFFFFF));
                if (hovered) {
                    tooltip = setting.getDescription();
                }
            }
            case CHANNEL -> {
                ColorSetting setting = (ColorSetting) row.setting();
                background(context, x, y, right, hovered);
                int value = switch (row.channel()) {
                    case 0 -> setting.red();
                    case 1 -> setting.green();
                    case 2 -> setting.blue();
                    default -> setting.alpha();
                };
                int left = x + INDENT;
                int filled = (int) Math.round((PANEL_WIDTH - 2 * INDENT) * (value / 255.0));
                context.fill(left, y, left + filled, y + ROW_HEIGHT, Theme.ACCENT_DIM);
                context.drawTextWithShadow(font, CHANNEL_NAMES[row.channel()],
                        x + PADDING + INDENT * 2, textY, Theme.TEXT);
                drawRightAligned(context, font, String.valueOf(value), right - PADDING - INDENT, textY, Theme.TEXT);
            }
        }
    }

    private static void background(DrawContext context, int x, int y, int right, boolean hovered) {
        context.fill(x, y, right, y + ROW_HEIGHT, Theme.ROW_SETTING);
        if (hovered) {
            context.fill(x, y, right, y + ROW_HEIGHT, Theme.ROW_HOVER);
        }
    }

    private static void drawRightAligned(DrawContext context, TextRenderer font, String text, int right, int y,
                                         int color) {
        context.drawTextWithShadow(font, text, right - font.getWidth(text), y, color);
    }

    // ------------------------------------------------------------------ input

    /** Mouse-button release and drag are read from GLFW so this screen needs only the click callback. */
    private void pollDrag(int mouseX, int mouseY) {
        if (draggedPanel == null && sliderSink == null) {
            return;
        }
        long handle = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!down) {
            draggedPanel = null;
            sliderSink = null;
            return;
        }
        if (draggedPanel != null) {
            PanelState state = panel(draggedPanel);
            state.x = mouseX - dragOffsetX;
            state.y = mouseY - dragOffsetY;
        } else {
            applySlider(mouseX);
        }
    }

    private void beginSlider(PanelState state, double mouseX, DoubleConsumer sink) {
        sliderLeft = state.x + INDENT;
        sliderRight = state.x + PANEL_WIDTH - INDENT;
        sliderSink = sink;
        applySlider(mouseX);
    }

    private void applySlider(double mouseX) {
        double fraction = (mouseX - sliderLeft) / (double) (sliderRight - sliderLeft);
        sliderSink.accept(Math.max(0.0, Math.min(1.0, fraction)));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();

        if (listening != null) {
            listening = null;
            return true;
        }

        for (Category category : Category.values()) {
            PanelState state = panel(category);
            List<Row> rows = rows(category);

            boolean inHeader = mouseX >= state.x && mouseX < state.x + PANEL_WIDTH
                    && mouseY >= state.y && mouseY < state.y + HEADER_HEIGHT;
            if (inHeader) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    draggedPanel = category;
                    dragOffsetX = (int) mouseX - state.x;
                    dragOffsetY = (int) mouseY - state.y;
                } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    state.collapsed = !state.collapsed;
                }
                return true;
            }

            if (state.collapsed || rows.isEmpty()) {
                continue;
            }
            int bodyTop = state.y + HEADER_HEIGHT;
            int bodyBottom = bodyTop + bodyHeight(state, rows.size());
            boolean inBody = mouseX >= state.x && mouseX < state.x + PANEL_WIDTH
                    && mouseY >= bodyTop && mouseY < bodyBottom;
            if (!inBody) {
                continue;
            }
            int index = (int) ((mouseY - bodyTop + state.scroll) / ROW_HEIGHT);
            if (index >= 0 && index < rows.size()) {
                handleRowClick(rows.get(index), state, mouseX, button);
            }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    private void handleRowClick(Row row, PanelState state, double mouseX, int button) {
        boolean left = button == GLFW.GLFW_MOUSE_BUTTON_LEFT;
        boolean right = button == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
        boolean middle = button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE;

        switch (row.type()) {
            case FEATURE -> {
                if (left) {
                    row.feature().toggle();
                } else if (right) {
                    if (!EXPANDED.remove(row.feature())) {
                        EXPANDED.add(row.feature());
                    }
                } else if (middle) {
                    listening = row.feature();
                }
            }
            case BIND -> {
                if (left || middle) {
                    listening = row.feature();
                } else if (right) {
                    row.feature().setKeyCode(GLFW.GLFW_KEY_UNKNOWN);
                }
            }
            case HUD -> {
                if (left) {
                    row.feature().setHudVisible(!row.feature().isHudVisible());
                }
            }
            case BOOL -> {
                if (left) {
                    ((BooleanSetting) row.setting()).toggle();
                }
            }
            case SLIDER -> {
                if (left) {
                    DoubleSetting setting = (DoubleSetting) row.setting();
                    beginSlider(state, mouseX,
                            fraction -> setting.set(setting.getMin() + fraction * (setting.getMax() - setting.getMin())));
                }
            }
            case ENUM -> {
                if (left || right) {
                    ((EnumSetting<?>) row.setting()).cycle(left);
                }
            }
            case COLOR -> {
                if (left) {
                    ColorSetting setting = (ColorSetting) row.setting();
                    if (!COLOR_OPEN.remove(setting)) {
                        COLOR_OPEN.add(setting);
                    }
                }
            }
            case CHANNEL -> {
                if (left) {
                    ColorSetting setting = (ColorSetting) row.setting();
                    int channel = row.channel();
                    beginSlider(state, mouseX, fraction -> {
                        int[] values = {setting.red(), setting.green(), setting.blue(), setting.alpha()};
                        values[channel] = (int) Math.round(fraction * 255.0);
                        setting.setChannels(values[0], values[1], values[2], values[3]);
                    });
                }
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        for (Category category : Category.values()) {
            PanelState state = panel(category);
            if (state.collapsed) {
                continue;
            }
            List<Row> rows = rows(category);
            int bodyTop = state.y + HEADER_HEIGHT;
            int bodyBottom = bodyTop + bodyHeight(state, rows.size());
            if (mouseX >= state.x && mouseX < state.x + PANEL_WIDTH && mouseY >= bodyTop && mouseY < bodyBottom) {
                state.scroll -= verticalAmount * ROW_HEIGHT * 2;
                clampPanel(state, rows.size());
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (listening == null) {
            return super.keyPressed(input);
        }
        int key = input.key();
        if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
            listening.setKeyCode(GLFW.GLFW_KEY_UNKNOWN);
        } else if (key != GLFW.GLFW_KEY_ESCAPE && key != SandboxQol.settings().getGuiKey()) {
            listening.setKeyCode(key);
        }
        listening = null;
        return true;
    }
}
