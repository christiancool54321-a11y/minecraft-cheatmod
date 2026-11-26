package com.example.cheatmenu.core;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Entry point the loader modules call. */
public final class CheatMenu {
    public static final ModuleRegistry registry = new ModuleRegistry();
    public static Platform platform;
    public static MenuModel menu;
    public static int ticks;
    private static Object lastPlayer;

    private CheatMenu() {}

    public static void init(Platform p) {
        platform = p;
        BuiltinModules.register(registry);
        try { Files.createDirectories(p.configDir()); } catch (Exception ignored) {}
        AddonManager.reload(registry, p);
        Config.load(registry, p);
        menu = new MenuModel(registry);
    }

    /** Call every client tick. */
    public static void tick() {
        Platform p = platform;
        if (p == null || !p.ready()) { lastPlayer = null; Cmd.clear(); return; }

        Object ref = p.playerRef();
        if (ref != lastPlayer) {                      // new world / respawn: re-apply everything that's on
            lastPlayer = ref;
            for (CheatModule m : registry.all()) if (m.isEnabled()) guard(m, p, () -> m.runEnable(p));
        }
        ticks++;
        if (ticks % 2 == 0) Cmd.pump(p);
        for (CheatModule m : registry.all()) if (m.isEnabled()) guard(m, p, () -> m.runTick(p));
    }

    public static void toggle(CheatModule m) {
        Platform p = platform;
        if (p == null || !p.ready()) return;
        guard(m, p, () -> m.toggle(p));
    }

    public static void settingChanged(CheatModule m) {
        Platform p = platform;
        if (p != null && p.ready()) guard(m, p, () -> m.runChanged(p));
    }

    public static void panic(Platform p) { for (CheatModule m : registry.all()) if (m.isEnabled()) m.forceOff(p); }
    public static void saveConfig() { if (platform != null) Config.save(registry, platform); }

    public static List<String> hudLines() {
        List<String> out = new ArrayList<>();
        Platform p = platform;
        if (p == null || !p.ready()) return out;
        for (CheatModule m : registry.all()) if (m.isEnabled() && m.hasHud()) { try { out.add(m.hudText(p)); } catch (Throwable ignored) {} }
        return out;
    }

    public static List<String> activeList() {
        List<String> out = new ArrayList<>();
        for (CheatModule m : registry.all()) if (m.isEnabled() && !m.hasHud()) out.add(m.displayName());
        return out;
    }

    private static void guard(CheatModule m, Platform p, Runnable r) {
        try { r.run(); }
        catch (Throwable t) { m.forceOff(p); p.localMessage(m.name + " crashed and was turned off: " + t); }
    }
}
