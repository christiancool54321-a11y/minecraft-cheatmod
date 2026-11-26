package com.example.cheatmenu.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Saves module setting values (not on/off state) to cheatmenu/config.properties. */
public final class Config {
    private Config() {}

    private static Path file(Platform p) { return p.configDir().resolve("config.properties"); }

    public static void load(ModuleRegistry r, Platform p) {
        Path f = file(p);
        if (!Files.exists(f)) return;
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(f)) { props.load(in); } catch (IOException e) { return; }
        for (CheatModule m : r.all())
            for (Setting s : m.settings) {
                String v = props.getProperty(m.name + "." + s.name);
                if (v == null) continue;
                try { s.value = Math.max(s.min, Math.min(s.max, Double.parseDouble(v))); } catch (NumberFormatException ignored) {}
            }
    }

    public static void save(ModuleRegistry r, Platform p) {
        Properties props = new Properties();
        for (CheatModule m : r.all()) for (Setting s : m.settings) props.setProperty(m.name + "." + s.name, String.valueOf(s.value));
        try {
            Files.createDirectories(p.configDir());
            try (OutputStream out = Files.newOutputStream(file(p))) { props.store(out, "Cheat Menu settings"); }
        } catch (IOException ignored) {}
    }
}
