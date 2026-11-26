package com.example.cheatmenu.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/** What addons receive. Call add(...) with modules built through CheatModule.of(...). */
public final class ModuleRegistry {
    private final List<CheatModule> modules = new CopyOnWriteArrayList<>();

    public boolean add(CheatModule m) {
        if (find(m.name) != null) return false;      // names are unique
        modules.add(m);
        return true;
    }
    public List<CheatModule> all() { return modules; }
    public CheatModule find(String name) { for (CheatModule m : modules) if (m.name.equalsIgnoreCase(name)) return m; return null; }
    public List<CheatModule> byCategory(Category c) { return modules.stream().filter(m -> m.category == c).toList(); }
    public void removeIf(Predicate<CheatModule> f) { modules.removeIf(f); }
}
