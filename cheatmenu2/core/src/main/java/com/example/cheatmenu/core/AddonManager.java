package com.example.cheatmenu.core;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.ServiceLoader;
import java.util.stream.Stream;

/**
 * Loads extra modules at runtime so the main mod never has to be rebuilt or re-uploaded:
 *   cheatmenu/addons/*.jar     - Java addons implementing CheatAddon (ServiceLoader)
 *   cheatmenu/modules/*.module - no-code modules (properties files, see README)
 */
public final class AddonManager {
    private static final List<URLClassLoader> LOADERS = new ArrayList<>();
    private AddonManager() {}

    /** @return number of addon modules registered */
    public static synchronized int reload(ModuleRegistry r, Platform p) {
        // unload previous addon modules
        for (CheatModule m : r.all()) if (!m.source.equals("builtin")) m.forceOff(p);
        r.removeIf(m -> !m.source.equals("builtin"));
        for (URLClassLoader l : LOADERS) { try { l.close(); } catch (IOException ignored) {} }
        LOADERS.clear();

        Path base = p.configDir();
        Path jars = base.resolve("addons"), mods = base.resolve("modules");
        try { Files.createDirectories(jars); Files.createDirectories(mods); } catch (IOException ignored) {}

        int before = r.all().size();

        for (Path jar : list(jars, ".jar")) {
            try {
                URLClassLoader cl = new URLClassLoader(new URL[]{jar.toUri().toURL()}, CheatMenu.class.getClassLoader());
                LOADERS.add(cl);
                int start = r.all().size();
                for (CheatAddon a : ServiceLoader.load(CheatAddon.class, cl)) a.register(r);
                for (int i = start; i < r.all().size(); i++) r.all().get(i).source = jar.getFileName().toString();
            } catch (Throwable t) {
                p.localMessage("Addon " + jar.getFileName() + " failed: " + t);
            }
        }

        for (Path f : list(mods, ".module")) {
            try {
                CheatModule m = fromFile(f);
                m.source = f.getFileName().toString();
                if (!r.add(m)) p.localMessage("Skipped " + f.getFileName() + " (name already used).");
            } catch (Throwable t) {
                p.localMessage("Module file " + f.getFileName() + " invalid: " + t.getMessage());
            }
        }
        return r.all().size() - before;
    }

    private static List<Path> list(Path dir, String ext) {
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(x -> x.getFileName().toString().toLowerCase().endsWith(ext)).sorted().toList();
        } catch (IOException e) { return List.of(); }
    }

    private static String[] cmds(String s) {
        if (s == null || s.isBlank()) return new String[0];
        String[] parts = s.split("\\|");
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].trim();
        return parts;
    }

    static CheatModule fromFile(Path f) throws IOException {
        Properties pr = new Properties();
        try (InputStream in = Files.newInputStream(f)) { pr.load(in); }
        String name = req(pr, "name"), desc = pr.getProperty("description", "");
        Category cat = Category.parse(pr.getProperty("category", "CHEATS"));
        switch (req(pr, "type").toLowerCase()) {
            case "command": return BuiltinModules.toggle(name, cat, desc, cmds(pr.getProperty("on_enable")), cmds(pr.getProperty("on_disable")));
            case "action": return BuiltinModules.button(name, cat, desc, cmds(req(pr, "run")));
            case "effect": return BuiltinModules.fx(name, cat, desc, req(pr, "effect"), Integer.parseInt(pr.getProperty("level", "1")));
            case "attribute": return BuiltinModules.attr(name, cat, desc, req(pr, "attribute"),
                    Double.parseDouble(req(pr, "default")), Double.parseDouble(req(pr, "value")),
                    Double.parseDouble(pr.getProperty("min", "0")), Double.parseDouble(pr.getProperty("max", "1024")),
                    Double.parseDouble(pr.getProperty("step", "1")));
            default: throw new IllegalArgumentException("type must be command, action, effect or attribute");
        }
    }

    private static String req(Properties p, String k) {
        String v = p.getProperty(k);
        if (v == null || v.isBlank()) throw new IllegalArgumentException("missing '" + k + "'");
        return v.trim();
    }
}
