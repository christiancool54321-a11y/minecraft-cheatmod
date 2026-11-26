package com.example.myaddon;

import com.example.cheatmenu.core.*;

public class MyAddon implements CheatAddon {
    @Override
    public void register(ModuleRegistry r) {
        // A brand-new cheat, written without touching the main mod:
        r.add(CheatModule.of("Moon Jump", Category.MOVEMENT, "Floaty jumps from an addon jar.")
                .num("Power", 0.8, 0.42, 3, 0.1)
                .tick((p, m) -> { if (p.jump() && p.onGround()) p.setVelocity(p.vx(), m.n("Power"), p.vz()); }));

        // You can also reuse the built-in factories:
        r.add(BuiltinModules.button("Give Stack Of Gold", Category.ITEMS, "64 gold ingots", "give @s minecraft:gold_ingot 64"));
    }
}
