package com.example.cheatmenu.fabric;

import com.example.cheatmenu.core.Platform;
import com.example.cheatmenu.fabric.mixin.MinecraftClientAccessor;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

/** Minecraft 1.21.4, Fabric (Yarn mappings). This is the ONLY file to port per version. */
public final class FabricPlatform implements Platform {
    private final MinecraftClient mc = MinecraftClient.getInstance();
    private ClientPlayerEntity p() { return mc.player; }

    public boolean ready() { return mc.player != null && mc.world != null && mc.getNetworkHandler() != null; }
    public Object playerRef() { return mc.player; }
    public Path configDir() { return FabricLoader.getInstance().getGameDir().resolve("cheatmenu"); }

    public double x() { return p().getX(); } public double y() { return p().getY(); } public double z() { return p().getZ(); }
    public double vx() { return p().getVelocity().x; } public double vy() { return p().getVelocity().y; } public double vz() { return p().getVelocity().z; }
    public void setVelocity(double x, double y, double z) { p().setVelocity(x, y, z); }
    public float yaw() { return p().getYaw(); } public float pitch() { return p().getPitch(); }
    public void setRotation(float yaw, float pitch) { p().setYaw(yaw); p().setPitch(pitch); }

    public boolean onGround() { return p().isOnGround(); }
    public boolean inWater() { return p().isTouchingWater(); }
    public boolean inLava() { return p().isInLava(); }
    public boolean climbing() { return p().isClimbing(); }
    public boolean gliding() { return p().isGliding(); }
    public boolean horizontalCollision() { return p().horizontalCollision; }
    public boolean sneaking() { return p().isSneaking(); }
    public boolean sprinting() { return p().isSprinting(); }
    public void setSprinting(boolean b) { p().setSprinting(b); }
    public void setSneakKey(boolean pressed) { mc.options.sneakKey.setPressed(pressed); }
    public float forward() { return p().input.movementForward; }
    public float strafe() { return p().input.movementSideways; }
    public boolean jump() { return p().input.playerInput.jump(); }
    public float fallDistance() { return (float) p().fallDistance; }
    public float health() { return p().getHealth(); }
    public float maxHealth() { return p().getMaxHealth(); }
    public int food() { return p().getHungerManager().getFoodLevel(); }
    public boolean dead() { return p().isDead(); }
    public void respawn() { p().requestRespawn(); }

    public boolean creative() { return p().isCreative(); }
    public void setAllowFlying(boolean b) { p().getAbilities().allowFlying = b; }
    public void setFlying(boolean b) { p().getAbilities().flying = b; }
    public void setFlySpeed(float s) { p().getAbilities().setFlySpeed(s); }

    public void sendOnGround(boolean g) {
        p().networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(g, p().horizontalCollision));
    }

    public List<Ent> entities(double range) {
        List<Ent> out = new ArrayList<>();
        Box box = p().getBoundingBox().expand(range);
        for (Entity e : mc.world.getOtherEntities(p(), box)) {
            double d = p().distanceTo(e);
            if (d > range) continue;
            boolean living = e instanceof LivingEntity le && le.isAlive();
            out.add(new Ent(e.getId(), Registries.ENTITY_TYPE.getId(e.getType()).toString(),
                    e.getX(), e.getY() + e.getHeight() / 2, e.getZ(), living, e instanceof Monster, e instanceof PlayerEntity, d));
        }
        return out;
    }
    public void attack(int id) { Entity e = mc.world.getEntityById(id); if (e != null) mc.interactionManager.attackEntity(p(), e); }
    public void swing() { p().swingHand(Hand.MAIN_HAND); }
    public int lookingAtEntity() { Entity t = mc.targetedEntity; return t instanceof LivingEntity ? t.getId() : -1; }
    public boolean isAir(int x, int y, int z) { return mc.world.getBlockState(new BlockPos(x, y, z)).isAir(); }
    public void breakBlock(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        mc.interactionManager.attackBlock(pos, Direction.UP);
        mc.interactionManager.updateBlockBreakingProgress(pos, Direction.UP);
    }
    public void setGlowing(int id, boolean g) { Entity e = mc.world.getEntityById(id); if (e != null) e.setGlowing(g); }

    public void addEffect(String id, int amp) {
        Registries.STATUS_EFFECT.getEntry(Identifier.of(id))
                .ifPresent(e -> p().addStatusEffect(new StatusEffectInstance(e, 600, amp, false, false, false)));
    }
    public void removeEffect(String id) { Registries.STATUS_EFFECT.getEntry(Identifier.of(id)).ifPresent(e -> p().removeStatusEffect(e)); }
    public void command(String c) { p().networkHandler.sendChatCommand(c); }
    public void localMessage(String m) { if (mc.player != null) mc.player.sendMessage(Text.literal("[CheatMenu] " + m), false); }
    public int fps() { return mc.getCurrentFps(); }
    public long dayTime() { return mc.world.getTimeOfDay(); }
    @Override public void setPlaceCooldown(int t) { ((MinecraftClientAccessor) mc).cheatmenu$setItemUseCooldown(t); }
}
