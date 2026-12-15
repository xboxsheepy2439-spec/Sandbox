package dev.sandbox.qol.feature;

public enum Category {
    COMBAT("Combat & Mechanics"),
    MOVEMENT("Movement & Physics"),
    VISUALS("Visuals & Rendering"),
    PLAYER("Player & Inventory"),
    WORLD("World & Debug");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
