package com.example.cheatmenu.core;

import java.nio.file.Path;
import java.util.List;

/**
 * Everything the cheats need from the game. Each loader/version implements this ONCE;
 * all modules (built-in and addons) are written against it and never touch Minecraft classes.
 */
public interface Platform {
    record Ent(int id, String type, double x, double y, double z,
               boolean living, boolean hostile, boolean player, double dist) {}

    // --- session ---
    boolean ready();                 // player + world exist
    Object playerRef();              // changes when the player entity is replaced (respawn / new world)
    Path configDir();

    // --- player state ---
    double x(); double y(); double z();
    double vx(); double vy(); double vz();
    void setVelocity(double x, double y, double z);
    float yaw(); float pitch();
    void setRotation(float yaw, float pitch);
    boolean onGround(); boolean inWater(); boolean inLava(); boolean climbing();
    boolean gliding(); boolean horizontalCollision(); boolean sneaking(); boolean sprinting();
    void setSprinting(boolean b);
    void setSneakKey(boolean pressed);
    float forward(); float strafe(); boolean jump();
    float fallDistance();
    float health(); float maxHealth(); int food();
    boolean dead(); void respawn();

    // --- abilities ---
    boolean creative();
    void setAllowFlying(boolean b); void setFlying(boolean b); void setFlySpeed(float s);

    // --- world / combat ---
    void sendOnGround(boolean onGround);
    List<Ent> entities(double range);
    void attack(int entityId);
    void swing();
    int lookingAtEntity();           // -1 if none
    boolean isAir(int x, int y, int z);
    void breakBlock(int x, int y, int z);
    void setGlowing(int entityId, boolean glowing);

    // --- effects / chat / misc ---
    void addEffect(String id, int amplifier);     // client-side visual effect
    void removeEffect(String id);
    void command(String command);                  // sends "/command" (no leading slash)
    void localMessage(String message);
    int fps();
    long dayTime();
    default void setPlaceCooldown(int ticks) {}    // optional (needs a mixin on most versions)
}
