package com.example.cheatmenu.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** A cheat. Built with a fluent API so addons can define one in a few lines. */
public class CheatModule {
    public final String name, description;
    public final Category category;
    public String source = "builtin";
    public final List<Setting> settings = new ArrayList<>();

    // scratch state modules can use
    public int counter; public boolean flag; public double store;

    private boolean enabled;
    private BiConsumer<Platform, CheatModule> onEnable, onDisable, onTick, onChange, onAction;
    private Function<Platform, String> hud;

    private CheatModule(String name, Category category, String description) {
        this.name = name; this.category = category; this.description = description;
    }

    public static CheatModule of(String name, Category category, String description) {
        return new CheatModule(name, category, description);
    }

    // ---- builder ----
    public CheatModule num(String n, double def, double min, double max, double step) { settings.add(new Setting(n, false, def, min, max, step)); return this; }
    public CheatModule bool(String n, boolean def) { settings.add(new Setting(n, true, def ? 1 : 0, 0, 1, 1)); return this; }
    public CheatModule enable(BiConsumer<Platform, CheatModule> f) { onEnable = f; return this; }
    public CheatModule disable(BiConsumer<Platform, CheatModule> f) { onDisable = f; return this; }
    public CheatModule tick(BiConsumer<Platform, CheatModule> f) { onTick = f; return this; }
    public CheatModule changed(BiConsumer<Platform, CheatModule> f) { onChange = f; return this; }
    public CheatModule action(BiConsumer<Platform, CheatModule> f) { onAction = f; return this; }
    public CheatModule hud(Function<Platform, String> f) { hud = f; return this; }

    // ---- reading settings ----
    public Setting setting(String n) { for (Setting s : settings) if (s.name.equals(n)) return s; throw new IllegalArgumentException(name + " has no setting " + n); }
    public double n(String n) { return setting(n).value; }
    public boolean b(String n) { return setting(n).value > 0; }

    // ---- state ----
    public boolean isAction() { return onAction != null; }
    public boolean isEnabled() { return enabled; }
    public boolean hasHud() { return hud != null; }
    public String hudText(Platform p) { return hud == null ? null : hud.apply(p); }

    public String displayName() {
        for (Setting s : settings) if (!s.bool) return name + " " + s.display();
        return name;
    }

    public void toggle(Platform p) {
        if (isAction()) { onAction.accept(p, this); return; }
        enabled = !enabled;
        if (enabled) runEnable(p); else runDisable(p);
    }

    public void forceOff(Platform p) { if (enabled) { enabled = false; try { runDisable(p); } catch (Throwable ignored) {} } }
    public void runEnable(Platform p) { if (onEnable != null) onEnable.accept(p, this); }
    public void runDisable(Platform p) { if (onDisable != null) onDisable.accept(p, this); }
    public void runTick(Platform p) { if (onTick != null) onTick.accept(p, this); }
    public void runChanged(Platform p) { if (enabled && onChange != null) onChange.accept(p, this); }
}
