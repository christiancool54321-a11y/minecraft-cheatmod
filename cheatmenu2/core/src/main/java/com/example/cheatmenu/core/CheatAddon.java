package com.example.cheatmenu.core;

/**
 * Implement this in your own jar and list the class in
 * META-INF/services/com.example.cheatmenu.core.CheatAddon.
 * Drop the jar in .minecraft/cheatmenu/addons/ and press "Reload Addons" - no rebuild of the main mod.
 */
public interface CheatAddon {
    void register(ModuleRegistry registry);
}
