package com.example.cheatmenu.core;

import static com.example.cheatmenu.core.Category.*;

import java.math.BigDecimal;
import java.util.function.BiConsumer;

public final class BuiltinModules {
    private BuiltinModules() {}

    // ================= reusable factories (addons/.module files use these too) =================

    public static String fmt(double v) { return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString(); }

    /** Server-side attribute cheat via /attribute (needs cheats / op). */
    public static CheatModule attr(String name, Category c, String desc, String id, double dflt, double def, double min, double max, double step) {
        BiConsumer<Platform, CheatModule> apply = (p, m) -> Cmd.run("attribute @s " + id + " base set " + fmt(m.n("Value")));
        return CheatModule.of(name, c, desc + " (command, needs cheats/op)").num("Value", def, min, max, step)
                .enable(apply).changed(apply)
                .disable((p, m) -> Cmd.run("attribute @s " + id + " base set " + fmt(dflt)));
    }

    /** Infinite potion effect via /effect (needs cheats / op). */
    public static CheatModule fx(String name, Category c, String desc, String id, int level) {
        BiConsumer<Platform, CheatModule> apply = (p, m) -> Cmd.run("effect give @s " + id + " infinite " + ((int) m.n("Level") - 1) + " true");
        return CheatModule.of(name, c, desc + " (command, needs cheats/op)").num("Level", level, 1, 255, 1)
                .enable(apply).changed(apply)
                .disable((p, m) -> Cmd.run("effect clear @s " + id));
    }

    /** Toggle that runs commands when switched on / off. */
    public static CheatModule toggle(String name, Category c, String desc, String[] on, String[] off) {
        return CheatModule.of(name, c, desc + " (command, needs cheats/op)")
                .enable((p, m) -> { for (String s : on) Cmd.run(s); })
                .disable((p, m) -> { for (String s : off) Cmd.run(s); });
    }

    /** One-click button that runs commands. */
    public static CheatModule button(String name, Category c, String desc, String... cmds) {
        return CheatModule.of(name, c, desc).action((p, m) -> { for (String s : cmds) Cmd.run(s); });
    }

    // ================= helpers for movement/combat =================

    static double[] dir(Platform p) {
        float f = p.forward(), s = p.strafe();
        if (f == 0 && s == 0) return null;
        double len = Math.sqrt(f * f + s * s); f /= len; s /= len;
        double yaw = Math.toRadians(p.yaw());
        return new double[]{ -Math.sin(yaw) * f + Math.cos(yaw) * s, Math.cos(yaw) * f + Math.sin(yaw) * s };
    }

    static float wrap(float a) { a %= 360f; if (a >= 180f) a -= 360f; if (a < -180f) a += 360f; return a; }

    static CheatModule targetOpts(CheatModule m) { return m.bool("Players", true).bool("Hostiles", true).bool("Passives", false); }

    static Platform.Ent nearest(Platform p, CheatModule m, double range) {
        Platform.Ent best = null;
        for (Platform.Ent e : p.entities(range)) {
            if (!e.living()) continue;
            boolean ok = e.player() ? m.b("Players") : e.hostile() ? m.b("Hostiles") : m.b("Passives");
            if (ok && (best == null || e.dist() < best.dist())) best = e;
        }
        return best;
    }

    // ================= the catalogue =================

    public static void register(ModuleRegistry r) {
        movement(r); combat(r); player(r); render(r); fun(r); effects(r); world(r); cheats(r); items(r); client(r);
    }

    private static void movement(ModuleRegistry r) {
        r.add(CheatModule.of("Fly", MOVEMENT, "Creative-style flight (client-side).").num("Speed", 1, 0.5, 10, 0.5)
                .enable((p, m) -> { p.setAllowFlying(true); p.setFlying(true); })
                .tick((p, m) -> { p.setAllowFlying(true); p.setFlySpeed((float) (0.05 * m.n("Speed"))); })
                .disable((p, m) -> { p.setFlySpeed(0.05f); if (!p.creative()) { p.setAllowFlying(false); p.setFlying(false); } }));

        r.add(CheatModule.of("Speed", MOVEMENT, "Faster ground movement (client-side).").num("Multiplier", 1.5, 1, 5, 0.25)
                .tick((p, m) -> {
                    if (!p.onGround() || p.sneaking()) return;
                    double[] d = dir(p); if (d == null) return;
                    double s = 0.2873 * m.n("Multiplier");
                    p.setVelocity(d[0] * s, p.vy(), d[1] * s);
                }));

        r.add(CheatModule.of("AutoSprint", MOVEMENT, "Always sprint while moving forward.")
                .tick((p, m) -> { if (p.forward() > 0 && !p.sneaking() && !p.horizontalCollision()) p.setSprinting(true); }));

        r.add(CheatModule.of("HighJump", MOVEMENT, "Jump higher (client-side).").num("Power", 0.6, 0.42, 2, 0.1)
                .tick((p, m) -> { if (p.jump() && p.onGround()) p.setVelocity(p.vx(), m.n("Power"), p.vz()); }));

        r.add(CheatModule.of("Bhop", MOVEMENT, "Auto-jump with speed while moving.").num("Multiplier", 1.3, 1, 3, 0.1)
                .tick((p, m) -> {
                    double[] d = dir(p); if (d == null || p.sneaking()) return;
                    double s = 0.2873 * m.n("Multiplier");
                    if (p.onGround()) p.setVelocity(d[0] * s, 0.42, d[1] * s);
                }));

        r.add(CheatModule.of("AirJump", MOVEMENT, "Jump again in mid-air.").num("Jumps", 1, 1, 10, 1)
                .tick((p, m) -> {
                    boolean j = p.jump();
                    if (p.onGround()) m.counter = 0;
                    else if (j && !m.flag && m.counter < (int) m.n("Jumps")) { p.setVelocity(p.vx(), 0.42, p.vz()); m.counter++; }
                    m.flag = j;
                }));

        r.add(CheatModule.of("LongJump", MOVEMENT, "Big forward leap when you jump.").num("Power", 1.2, 0.5, 4, 0.1)
                .tick((p, m) -> {
                    double[] d = dir(p);
                    if (d != null && p.jump() && p.onGround()) p.setVelocity(d[0] * 0.5 * m.n("Power"), 0.45, d[1] * 0.5 * m.n("Power"));
                }));

        r.add(CheatModule.of("Glide", MOVEMENT, "Fall slowly.").num("Fall Speed", 0.1, 0.02, 0.5, 0.02)
                .tick((p, m) -> { if (!p.onGround() && !p.inWater() && p.vy() < -m.n("Fall Speed")) p.setVelocity(p.vx(), -m.n("Fall Speed"), p.vz()); }));

        r.add(CheatModule.of("Hover", MOVEMENT, "Hold sneak in the air to hover.")
                .tick((p, m) -> { if (!p.onGround() && p.sneaking()) p.setVelocity(p.vx(), 0, p.vz()); }));

        r.add(CheatModule.of("Jetpack", MOVEMENT, "Hold jump in the air to climb.").num("Power", 1, 0.5, 3, 0.25)
                .tick((p, m) -> { if (p.jump() && !p.onGround()) p.setVelocity(p.vx(), Math.min(p.vy() + 0.06 * m.n("Power"), 0.5 * m.n("Power")), p.vz()); }));

        r.add(CheatModule.of("Spider", MOVEMENT, "Climb walls.").num("Speed", 1, 0.5, 3, 0.25)
                .tick((p, m) -> { if (p.horizontalCollision()) p.setVelocity(p.vx(), 0.2 * m.n("Speed"), p.vz()); }));

        r.add(CheatModule.of("FastLadder", MOVEMENT, "Climb ladders faster.").num("Speed", 1, 0.5, 3, 0.25)
                .tick((p, m) -> { if (p.climbing() && (p.forward() != 0 || p.jump())) p.setVelocity(p.vx(), 0.25 * m.n("Speed"), p.vz()); }));

        r.add(CheatModule.of("WaterWalk", MOVEMENT, "Float on water (sneak to sink).")
                .tick((p, m) -> { if (p.inWater() && !p.sneaking()) p.setVelocity(p.vx(), 0.12, p.vz()); }));

        r.add(CheatModule.of("Dolphin", MOVEMENT, "Swim faster.").num("Multiplier", 1.5, 1, 4, 0.25)
                .tick((p, m) -> {
                    double[] d = dir(p); if (d == null || !p.inWater()) return;
                    double s = 0.2 * m.n("Multiplier");
                    p.setVelocity(d[0] * s, p.vy(), d[1] * s);
                }));

        r.add(CheatModule.of("AutoWalk", MOVEMENT, "Walk forward on your own.").num("Speed", 1, 0.5, 3, 0.25)
                .tick((p, m) -> {
                    double yaw = Math.toRadians(p.yaw()), s = 0.2 * m.n("Speed");
                    p.setVelocity(-Math.sin(yaw) * s, p.vy(), Math.cos(yaw) * s);
                }));

        r.add(CheatModule.of("AutoJump", MOVEMENT, "Jump over obstacles automatically.")
                .tick((p, m) -> { if (p.onGround() && p.horizontalCollision() && p.forward() > 0) p.setVelocity(p.vx(), 0.42, p.vz()); }));

        r.add(CheatModule.of("Sneak", MOVEMENT, "Always sneak.")
                .tick((p, m) -> p.setSneakKey(true))
                .disable((p, m) -> p.setSneakKey(false)));

        r.add(CheatModule.of("NoFall", MOVEMENT, "Cancel fall damage (client packet).")
                .tick((p, m) -> { if (p.fallDistance() > 2f && !p.gliding()) p.sendOnGround(true); }));

        r.add(CheatModule.of("ElytraBoost", MOVEMENT, "Hold jump while gliding to accelerate.").num("Boost", 1.05, 1.01, 1.5, 0.01)
                .tick((p, m) -> {
                    if (!p.gliding() || !p.jump()) return;
                    double b = m.n("Boost");
                    p.setVelocity(p.vx() * b, p.vy() * b, p.vz() * b);
                }));

        r.add(CheatModule.of("Freeze", MOVEMENT, "Stop all movement.").tick((p, m) -> p.setVelocity(0, 0, 0)));

        r.add(attr("Step", MOVEMENT, "Walk up blocks.", "minecraft:step_height", 0.6, 2, 0.6, 10, 0.5));
        r.add(attr("LowGravity", MOVEMENT, "Reduced gravity.", "minecraft:gravity", 0.08, 0.02, 0, 0.08, 0.01));
        r.add(attr("JumpStrength", MOVEMENT, "Higher jumps.", "minecraft:jump_strength", 0.42, 1, 0.42, 8, 0.1));
        r.add(attr("MoveSpeed", MOVEMENT, "Walking speed.", "minecraft:movement_speed", 0.1, 0.3, 0.1, 1, 0.05));
        r.add(attr("SwimSpeed", MOVEMENT, "Water movement efficiency.", "minecraft:water_movement_efficiency", 0, 1, 0, 1, 0.1));
        r.add(attr("MoveEfficiency", MOVEMENT, "Ignore slow blocks (soul sand, etc).", "minecraft:movement_efficiency", 0, 1, 0, 1, 0.1));
        r.add(attr("SneakSpeed", MOVEMENT, "Faster sneaking.", "minecraft:sneaking_speed", 0.3, 1, 0.3, 1, 0.1));
    }

    private static void combat(ModuleRegistry r) {
        r.add(targetOpts(CheatModule.of("KillAura", COMBAT, "Attack nearby entities automatically.")
                .num("Range", 4, 1, 6, 0.25).num("CPS", 8, 1, 20, 1))
                .tick((p, m) -> {
                    int period = Math.max(1, (int) Math.round(20.0 / m.n("CPS")));
                    if (CheatMenu.ticks % period != 0) return;
                    Platform.Ent e = nearest(p, m, m.n("Range"));
                    if (e != null) { p.attack(e.id()); p.swing(); }
                }));

        r.add(CheatModule.of("TriggerBot", COMBAT, "Attack whatever you're looking at.").num("CPS", 5, 1, 20, 1)
                .tick((p, m) -> {
                    int period = Math.max(1, (int) Math.round(20.0 / m.n("CPS")));
                    int id = p.lookingAtEntity();
                    if (id >= 0 && CheatMenu.ticks % period == 0) { p.attack(id); p.swing(); }
                }));

        r.add(targetOpts(CheatModule.of("Aimbot", COMBAT, "Turn toward the nearest target.")
                .num("Range", 12, 2, 40, 1).num("Smooth", 0.3, 0.05, 1, 0.05))
                .tick((p, m) -> {
                    Platform.Ent e = nearest(p, m, m.n("Range")); if (e == null) return;
                    double dx = e.x() - p.x(), dz = e.z() - p.z(), dy = e.y() - (p.y() + 1.62);
                    float ty = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90), tp = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                    float s = (float) m.n("Smooth");
                    p.setRotation(p.yaw() + wrap(ty - p.yaw()) * s, Math.max(-90, Math.min(90, p.pitch() + (tp - p.pitch()) * s)));
                }));

        r.add(CheatModule.of("AutoRespawn", COMBAT, "Respawn instantly when you die.")
                .tick((p, m) -> { if (p.dead()) p.respawn(); }));

        r.add(attr("Reach", COMBAT, "Longer attack range.", "minecraft:entity_interaction_range", 3, 6, 3, 64, 0.5));
        r.add(attr("AttackSpeed", COMBAT, "No attack cooldown.", "minecraft:attack_speed", 4, 100, 4, 1024, 4));
        r.add(attr("AttackDamage", COMBAT, "Base attack damage.", "minecraft:attack_damage", 1, 20, 1, 2048, 1));
        r.add(attr("AntiKnockback", COMBAT, "Knockback resistance.", "minecraft:knockback_resistance", 0, 1, 0, 1, 0.1));
        r.add(attr("Armor", COMBAT, "Bonus armor points.", "minecraft:armor", 0, 30, 0, 30, 1));
    }

    private static void player(ModuleRegistry r) {
        r.add(CheatModule.of("FastPlace", PLAYER, "No block placement delay (needs loader support).")
                .tick((p, m) -> p.setPlaceCooldown(0)));

        r.add(CheatModule.of("AntiAFK", PLAYER, "Swing now and then so you don't get kicked.").num("Seconds", 30, 5, 300, 5)
                .tick((p, m) -> { if (CheatMenu.ticks % (int) (m.n("Seconds") * 20) == 0) p.swing(); }));

        r.add(CheatModule.of("Nuker", PLAYER, "Break blocks around you.").num("Radius", 2, 1, 5, 1)
                .tick((p, m) -> {
                    int rad = (int) m.n("Radius"), bx = (int) Math.floor(p.x()), by = (int) Math.floor(p.y()), bz = (int) Math.floor(p.z());
                    int done = 0;
                    for (int dx = -rad; dx <= rad && done < 3; dx++)
                        for (int dy = 0; dy <= rad && done < 3; dy++)
                            for (int dz = -rad; dz <= rad && done < 3; dz++)
                                if (!p.isAir(bx + dx, by + dy, bz + dz)) { p.breakBlock(bx + dx, by + dy, bz + dz); done++; }
                }));

        r.add(attr("BlockReach", PLAYER, "Longer block reach.", "minecraft:block_interaction_range", 4.5, 8, 4.5, 64, 0.5));
        r.add(attr("FastBreak", PLAYER, "Mine faster.", "minecraft:block_break_speed", 1, 5, 1, 1024, 1));
        r.add(attr("MiningEfficiency", PLAYER, "Extra mining efficiency.", "minecraft:mining_efficiency", 0, 10, 0, 1024, 1));
        r.add(attr("UnderwaterMining", PLAYER, "Mine at full speed underwater.", "minecraft:submerged_mining_speed", 0.2, 1, 0.2, 1, 0.1));
        r.add(attr("SafeFall", PLAYER, "Blocks you can fall without damage.", "minecraft:safe_fall_distance", 3, 256, 3, 1024, 1));
        r.add(attr("FallDamage", PLAYER, "Fall damage multiplier (0 = none).", "minecraft:fall_damage_multiplier", 1, 0, 0, 1, 0.1));
        r.add(attr("WaterBreathing", PLAYER, "Bonus air supply.", "minecraft:oxygen_bonus", 0, 100, 0, 1024, 5));
        r.add(attr("NoBurn", PLAYER, "Burning time multiplier (0 = no burn).", "minecraft:burning_time", 1, 0, 0, 1, 0.1));
        r.add(attr("MaxHealth", PLAYER, "Max health (2 = 1 heart).", "minecraft:max_health", 20, 100, 1, 1024, 10));
        r.add(attr("Luck", PLAYER, "Luck attribute (loot).", "minecraft:luck", 0, 100, -1024, 1024, 10));
        r.add(attr("Scale", PLAYER, "Player size.", "minecraft:scale", 1, 2, 0.0625, 16, 0.25));
        r.add(attr("ExplosionResist", PLAYER, "Explosion knockback resistance.", "minecraft:explosion_knockback_resistance", 0, 1, 0, 1, 0.1));
    }

    private static void render(ModuleRegistry r) {
        r.add(CheatModule.of("Fullbright", RENDER, "See in the dark (client night vision).")
                .tick((p, m) -> { if (CheatMenu.ticks % 100 == 0 || m.counter++ == 0) p.addEffect("minecraft:night_vision", 0); })
                .disable((p, m) -> { m.counter = 0; p.removeEffect("minecraft:night_vision"); }));

        r.add(CheatModule.of("ESP", RENDER, "Outline entities through walls (glow).").num("Range", 48, 8, 128, 8)
                .tick((p, m) -> { if (CheatMenu.ticks % 10 == 0) for (Platform.Ent e : p.entities(m.n("Range"))) if (e.living()) p.setGlowing(e.id(), true); })
                .disable((p, m) -> { for (Platform.Ent e : p.entities(128)) p.setGlowing(e.id(), false); }));

        r.add(CheatModule.of("Coordinates", RENDER, "Show XYZ on screen.")
                .hud(p -> String.format("XYZ %.1f / %.1f / %.1f", p.x(), p.y(), p.z())));
        r.add(CheatModule.of("FPS", RENDER, "Show FPS.").hud(p -> p.fps() + " FPS"));
        r.add(CheatModule.of("Speedometer", RENDER, "Show speed in blocks/second.")
                .hud(p -> String.format("%.1f b/s", Math.hypot(p.vx(), p.vz()) * 20)));
        r.add(CheatModule.of("Direction", RENDER, "Show compass direction.").hud(p -> {
            int i = ((int) Math.floor(((p.yaw() % 360 + 360) % 360 + 45) / 90)) % 4;
            return new String[]{"South (+Z)", "West (-X)", "North (-Z)", "East (+X)"}[i];
        }));
        r.add(CheatModule.of("HealthHud", RENDER, "Show health and food numbers.")
                .hud(p -> String.format("HP %.1f/%.1f  Food %d", p.health(), p.maxHealth(), p.food())));
        r.add(CheatModule.of("Clock", RENDER, "Show in-game time.").hud(p -> {
            long t = (p.dayTime() + 6000) % 24000;
            return String.format("%02d:%02d", t / 1000, (t % 1000) * 60 / 1000);
        }));
    }

    private static void fun(ModuleRegistry r) {
        r.add(CheatModule.of("Spin", FUN, "Spin around.").num("Speed", 20, 1, 90, 1)
                .tick((p, m) -> p.setRotation(p.yaw() + (float) m.n("Speed"), p.pitch())));
        r.add(CheatModule.of("Derp", FUN, "Random head movement.")
                .tick((p, m) -> p.setRotation((float) (Math.random() * 360), (float) (Math.random() * 180 - 90))));
        r.add(CheatModule.of("Headbang", FUN, "Nod your head.").num("Speed", 1, 0.25, 4, 0.25)
                .tick((p, m) -> p.setRotation(p.yaw(), (float) (Math.sin(CheatMenu.ticks * 0.3 * m.n("Speed")) * 60))));
        r.add(CheatModule.of("Dance", FUN, "Rapid sneak toggling.")
                .tick((p, m) -> p.setSneakKey(CheatMenu.ticks % 4 < 2))
                .disable((p, m) -> p.setSneakKey(false)));
        r.add(CheatModule.of("SwingSpam", FUN, "Swing constantly.").tick((p, m) -> { if (CheatMenu.ticks % 3 == 0) p.swing(); }));
    }

    private static void effects(ModuleRegistry r) {
        String[][] list = {
                {"Speed Effect", "minecraft:speed", "2"}, {"Haste", "minecraft:haste", "3"}, {"Strength", "minecraft:strength", "3"},
                {"Jump Boost", "minecraft:jump_boost", "3"}, {"Regeneration", "minecraft:regeneration", "2"},
                {"Fire Resistance", "minecraft:fire_resistance", "1"}, {"Water Breathing Effect", "minecraft:water_breathing", "1"},
                {"Night Vision", "minecraft:night_vision", "1"}, {"Invisibility", "minecraft:invisibility", "1"},
                {"Glowing", "minecraft:glowing", "1"}, {"Slow Falling", "minecraft:slow_falling", "1"},
                {"Levitation", "minecraft:levitation", "1"}, {"Dolphins Grace", "minecraft:dolphins_grace", "1"},
                {"Conduit Power", "minecraft:conduit_power", "1"}, {"Absorption", "minecraft:absorption", "5"},
                {"Health Boost", "minecraft:health_boost", "5"}, {"Saturation Effect", "minecraft:saturation", "1"},
                {"Luck Effect", "minecraft:luck", "5"}, {"Hero Of The Village", "minecraft:hero_of_the_village", "5"},
        };
        for (String[] e : list) r.add(fx(e[0], EFFECTS, "Infinite " + e[0] + ".", e[1], Integer.parseInt(e[2])));
        r.add(fx("God Mode", EFFECTS, "Max Resistance - take no damage.", "minecraft:resistance", 5));
    }

    private static void world(ModuleRegistry r) {
        r.add(toggle("AlwaysDay", WORLD, "Freeze time at day.", new String[]{"gamerule doDaylightCycle false", "time set day"}, new String[]{"gamerule doDaylightCycle true"}));
        r.add(toggle("AlwaysNight", WORLD, "Freeze time at night.", new String[]{"gamerule doDaylightCycle false", "time set midnight"}, new String[]{"gamerule doDaylightCycle true"}));
        r.add(toggle("NoWeather", WORLD, "Clear weather forever.", new String[]{"gamerule doWeatherCycle false", "weather clear"}, new String[]{"gamerule doWeatherCycle true"}));
        r.add(toggle("NoMobSpawning", WORLD, "Stop mob spawning.", new String[]{"gamerule doMobSpawning false"}, new String[]{"gamerule doMobSpawning true"}));
        r.add(toggle("NoMobGriefing", WORLD, "Creepers/endermen can't break blocks.", new String[]{"gamerule mobGriefing false"}, new String[]{"gamerule mobGriefing true"}));
        r.add(toggle("KeepInventory", WORLD, "Keep items on death.", new String[]{"gamerule keepInventory true"}, new String[]{"gamerule keepInventory false"}));
        r.add(toggle("InstantRespawn", WORLD, "Skip the death screen.", new String[]{"gamerule doImmediateRespawn true"}, new String[]{"gamerule doImmediateRespawn false"}));
        r.add(toggle("NoFireSpread", WORLD, "Fire doesn't spread.", new String[]{"gamerule doFireTick false"}, new String[]{"gamerule doFireTick true"}));
        r.add(toggle("SilentCommands", WORLD, "Hide command feedback in chat.", new String[]{"gamerule sendCommandFeedback false"}, new String[]{"gamerule sendCommandFeedback true"}));
        r.add(toggle("Peaceful", WORLD, "Peaceful difficulty.", new String[]{"difficulty peaceful"}, new String[]{"difficulty normal"}));
        r.add(CheatModule.of("TickSpeed", WORLD, "Random tick speed (crops, leaves). (command, needs cheats/op)").num("Value", 100, 0, 4096, 10)
                .enable((p, m) -> Cmd.run("gamerule randomTickSpeed " + (int) m.n("Value")))
                .changed((p, m) -> Cmd.run("gamerule randomTickSpeed " + (int) m.n("Value")))
                .disable((p, m) -> Cmd.run("gamerule randomTickSpeed 3")));

        r.add(button("Set Day", WORLD, "time set day", "time set day"));
        r.add(button("Set Noon", WORLD, "time set noon", "time set noon"));
        r.add(button("Set Night", WORLD, "time set night", "time set night"));
        r.add(button("Set Midnight", WORLD, "time set midnight", "time set midnight"));
        r.add(button("Clear Weather", WORLD, "weather clear", "weather clear"));
        r.add(button("Rain", WORLD, "weather rain", "weather rain"));
        r.add(button("Thunder", WORLD, "weather thunder", "weather thunder"));
        r.add(button("Kill Items", WORLD, "Remove dropped items.", "kill @e[type=minecraft:item]"));
        r.add(button("Kill Arrows", WORLD, "Remove arrows.", "kill @e[type=minecraft:arrow]"));
        r.add(button("Lightning", WORLD, "Strike lightning where you stand.", "summon minecraft:lightning_bolt ~ ~ ~"));
    }

    private static void cheats(ModuleRegistry r) {
        r.add(button("Creative", CHEATS, "gamemode creative", "gamemode creative"));
        r.add(button("Survival", CHEATS, "gamemode survival", "gamemode survival"));
        r.add(button("Adventure", CHEATS, "gamemode adventure", "gamemode adventure"));
        r.add(button("Spectator", CHEATS, "gamemode spectator", "gamemode spectator"));
        r.add(button("Heal", CHEATS, "Instant full heal.", "effect give @s minecraft:instant_health 1 10 true"));
        r.add(button("Feed", CHEATS, "Refill hunger.", "effect give @s minecraft:saturation 5 20 true"));
        r.add(button("+10 Levels", CHEATS, "xp add @s 10 levels", "xp add @s 10 levels"));
        r.add(button("+100 Levels", CHEATS, "xp add @s 100 levels", "xp add @s 100 levels"));
        r.add(button("Reset XP", CHEATS, "xp set @s 0 levels", "xp set @s 0 levels", "xp set @s 0 points"));
        r.add(button("Clear Effects", CHEATS, "Remove all effects.", "effect clear @s"));
        r.add(button("Set Spawn", CHEATS, "Set spawn point here.", "spawnpoint @s ~ ~ ~"));
        r.add(button("TP Up 50", CHEATS, "Teleport 50 blocks up.", "tp @s ~ ~50 ~"));
        r.add(button("TP Forward 20", CHEATS, "Teleport 20 blocks ahead.", "tp @s ^ ^ ^20"));
        r.add(button("TP Surface", CHEATS, "Teleport to the surface above you.", "execute positioned over world_surface run tp @s ~ ~ ~"));
    }

    private static void items(ModuleRegistry r) {
        String[][] one = {
                {"Elytra", "elytra", "1"}, {"Fireworks", "firework_rocket", "64"}, {"Totem", "totem_of_undying", "1"},
                {"God Apples", "enchanted_golden_apple", "64"}, {"Ender Pearls", "ender_pearl", "16"}, {"TNT", "tnt", "64"},
                {"Steak", "cooked_beef", "64"}, {"Torches", "torch", "64"}, {"Water Bucket", "water_bucket", "1"},
                {"Lava Bucket", "lava_bucket", "1"}, {"Command Block", "command_block", "1"}, {"Debug Stick", "debug_stick", "1"},
                {"Barrier", "barrier", "64"}, {"Beacon", "beacon", "1"}, {"Shulker Box", "shulker_box", "1"},
                {"Obsidian", "obsidian", "64"}, {"Diamonds", "diamond", "64"}, {"Netherite Ingots", "netherite_ingot", "64"},
        };
        for (String[] i : one) r.add(button(i[0], ITEMS, "Give " + i[2] + " " + i[1], "give @s minecraft:" + i[1] + " " + i[2]));
        r.add(button("Netherite Tools", ITEMS, "Sword, pickaxe, axe, shovel.",
                "give @s minecraft:netherite_sword", "give @s minecraft:netherite_pickaxe", "give @s minecraft:netherite_axe", "give @s minecraft:netherite_shovel"));
        r.add(button("Netherite Armor", ITEMS, "Full set.",
                "give @s minecraft:netherite_helmet", "give @s minecraft:netherite_chestplate", "give @s minecraft:netherite_leggings", "give @s minecraft:netherite_boots"));
        r.add(button("Bow + Arrows", ITEMS, "Bow and 64 arrows.", "give @s minecraft:bow", "give @s minecraft:arrow 64"));
    }

    private static void client(ModuleRegistry r) {
        r.add(CheatModule.of("Reload Addons", CLIENT, "Reload jars in cheatmenu/addons and .module files in cheatmenu/modules.")
                .action((p, m) -> { int n = AddonManager.reload(CheatMenu.registry, p); Config.load(CheatMenu.registry, p); p.localMessage("Reloaded - " + n + " addon module(s)."); }));
        r.add(CheatModule.of("Save Config", CLIENT, "Save module settings.").action((p, m) -> { Config.save(CheatMenu.registry, p); p.localMessage("Config saved."); }));
        r.add(CheatModule.of("Panic", CLIENT, "Turn every cheat off.").action((p, m) -> { CheatMenu.panic(p); p.localMessage("All cheats off."); }));
    }
}
