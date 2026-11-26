package com.example.cheatmenu.core;

public enum Category {
    MOVEMENT("Movement"), COMBAT("Combat"), PLAYER("Player"), RENDER("Render"), FUN("Fun"),
    EFFECTS("Effects"), WORLD("World"), CHEATS("Cheats"), ITEMS("Items"), CLIENT("Client");

    public final String label;
    Category(String label) { this.label = label; }

    public static Category parse(String s) {
        if (s == null) return PLAYER;
        try { return valueOf(s.trim().toUpperCase(java.util.Locale.ROOT)); } catch (Exception e) { return PLAYER; }
    }
}
