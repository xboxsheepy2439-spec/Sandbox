package dev.sandbox.qol.gui;

import dev.sandbox.qol.feature.Category;

/** Shared ARGB colors for the GUI and HUD. Alpha must be set or text and fills are invisible. */
public final class Theme {
    public static final int BACKDROP = 0x66000000;
    public static final int HEADER = 0xF01C1C24;
    public static final int BODY = 0xC8101014;
    public static final int ROW = 0x00000000;
    public static final int ROW_SETTING = 0x40000000;
    public static final int ROW_HOVER = 0x30FFFFFF;
    public static final int ACCENT = 0xFF3C82F5;
    public static final int ACCENT_DIM = 0x903C82F5;
    public static final int TEXT = 0xFFFFFFFF;
    public static final int TEXT_DIM = 0xFFA8A8B0;
    public static final int ON = 0xFF55FF55;
    public static final int OFF = 0xFFFF5555;
    public static final int TOOLTIP_BG = 0xE0101014;
    public static final int HUD_BAR = 0x80000000;

    private Theme() {
    }

    public static int categoryColor(Category category) {
        return switch (category) {
            case COMBAT -> 0xFFFF6B6B;
            case MOVEMENT -> 0xFF6BCBFF;
            case VISUALS -> 0xFFC58BFF;
            case PLAYER -> 0xFF7DFF9A;
            case WORLD -> 0xFFFFD36B;
        };
    }
}
