package com.example.cheatmenu.core;

import java.math.BigDecimal;

public final class Setting {
    public final String name;
    public final boolean bool;
    public double value;
    public final double min, max, step;

    public Setting(String name, boolean bool, double value, double min, double max, double step) {
        this.name = name; this.bool = bool; this.value = value; this.min = min; this.max = max; this.step = step;
    }

    public void adjust(int dir) {
        if (bool) { flip(); return; }
        double v = Math.round((value + dir * step) * 10000.0) / 10000.0;
        value = Math.max(min, Math.min(max, v));
    }

    public void flip() { value = value > 0 ? 0 : 1; }

    public String display() {
        if (bool) return value > 0 ? "ON" : "OFF";
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
