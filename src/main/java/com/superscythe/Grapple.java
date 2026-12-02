package com.superscythe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Chain Pull + wall swing.
 * - Aim at a player and right-click: the chain latches on and drags you straight to them.
 * - Aim at a wall/ceiling and right-click: the chain anchors there and you swing/glide on a rope.
 *   Hold SNEAK to reel the rope in. Walls slide you upward (wall-run). Right-click again to let go.
 */
public final class Grapple {
    private static final Map<UUID, Grapple> ACTIVE = new HashMap<>();
    private static final double RANGE = 40.0;
    private static final int MAX_TICKS = 200;

    private static final DustParticleEffect DARK = new DustParticleEffect(0x1A1A21, 1.2f);
    private static final DustParticleEffect PURPLE = new DustParticleEffect(0x7319D9, 0.9f);

    private final Vec3d anchor;
    private final UUID target; // null = wall mode
    private double length;
    private int ticks;
    private Vec3d lastPos;
    private Vec3d pendingVel;

    private Grapple(Vec3d anchor, UUID target, double length) {
        this.anchor = anchor;
        this.target = target;
        this.length = length;
    }

    public static boolean isActive(ServerPlayerEntity p) { return ACTIVE.containsKey(p.getUuid()); }

    public static void retainOnline(MinecraftServer server) {
        ACTIVE.keySet().removeIf(id -> server.getPlayerManager().getPlayer(id) == null);
    }

    private static void setVelocity(ServerPlayerEntity p, Vec3d v) {
        p.setVelocity(v);
        p.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(p));
    }

    /** Returns true if a chain was fired. */
    public static boolean fire(ServerPlayerEntity p) {
        ServerWorld w = FX.world(p);
        Vec3d start = FX.eye(p);
        Vec3d dir = FX.look(p);
        Vec3d end = start.add(dir.multiply(RANGE));

        BlockHitResult block = w.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        double blockDistSq = block.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : start.squaredDistanceTo(block.getPos());

        Box box = p.getBoundingBox().stretch(dir.multiply(RANGE)).expand(1.0);
        EntityHitResult eHit = ProjectileUtil.raycast(p, start, end, box,
                e -> e instanceof PlayerEntity && e != p && e.isAlive() && !e.isSpectator(), RANGE * RANGE);

        Grapple g;
        if (eHit != null && start.squaredDistanceTo(eHit.getPos()) < blockDistSq) {
            Entity t = eHit.getEntity();
            g = new Grapple(FX.pos(t), t.getUuid(), 0);
            FX.sound(w, p, "minecraft:entity.warden.attack_impact", 0.8f, 1.4f);
            FX.sound(w, t, "minecraft:block.chain.break", 1.0f, 0.6f);
            w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, t.getX(), t.getY() + t.getHeight() * 0.5, t.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
        } else if (block.getType() != HitResult.Type.MISS) {
            Vec3d a = block.getPos().add(
                    block.getSide().getOffsetX() * 0.1, block.getSide().getOffsetY() * 0.1, block.getSide().getOffsetZ() * 0.1);
            g = new Grapple(a, null, Math.max(3.0, start.distanceTo(a)));
            g.pendingVel = a.subtract(start).normalize().multiply(0.9).add(0, 0.2, 0); // initial yank
            w.spawnParticles(ParticleTypes.LARGE_SMOKE, a.x, a.y, a.z, 12, 0.2, 0.2, 0.2, 0.02);
            w.spawnParticles(ParticleTypes.CRIT, a.x, a.y, a.z, 15, 0.2, 0.2, 0.2, 0.3);
            FX.sound(w, p, "minecraft:block.chain.place", 1.2f, 0.7f);
            FX.sound(w, a.x, a.y, a.z, "minecraft:block.anvil.land", 0.4f, 1.6f);
        } else {
            FX.sound(w, p, "minecraft:item.trident.throw", 0.7f, 0.6f);
            return false;
        }
        FX.sound(w, p, "minecraft:entity.wither.shoot", 0.5f, 1.8f);
        ACTIVE.put(p.getUuid(), g);
        return true;
    }

    public static void release(ServerPlayerEntity p, boolean sound) {
        Grapple g = ACTIVE.remove(p.getUuid());
        if (g == null) return;
        p.fallDistance = 0;
        if (sound) {
            ServerWorld w = FX.world(p);
            FX.sound(w, p, "minecraft:block.chain.break", 1.0f, 0.8f);
            FX.sound(w, p, "minecraft:item.trident.return", 0.6f, 0.7f);
        }
    }

    public static void tick(ServerPlayerEntity p) {
        Grapple g = ACTIVE.get(p.getUuid());
        if (g == null) return;
        ServerWorld w = FX.world(p);

        if (!p.isAlive() || p.isSpectator() || !p.getMainHandStack().isOf(ModItems.SUPER_SCYTHE) || ++g.ticks > MAX_TICKS) {
            release(p, true);
            return;
        }

        Vec3d now = FX.pos(p);
        Vec3d body = now.add(0, p.getHeight() * 0.6, 0);
        // Players move client-side, so measure real velocity from position change
        Vec3d v = g.pendingVel != null ? g.pendingVel : (g.lastPos == null ? p.getVelocity() : now.subtract(g.lastPos));
        g.pendingVel = null;
        g.lastPos = now;
        Vec3d anchorNow = g.anchor;

        if (g.target != null) {
            // ---- CHAIN PULL: drag straight to the target ----
            Entity t = w.getEntity(g.target);
            if (t == null || !t.isAlive()) { release(p, true); return; }
            anchorNow = FX.pos(t).add(0, t.getHeight() * 0.5, 0);
            Vec3d to = anchorNow.subtract(body);
            double dist = to.length();
            if (dist < 2.5 || dist > RANGE + 15) { release(p, true); return; }
            setVelocity(p, to.normalize().multiply(1.7));
            p.fallDistance = 0;
            w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1, p.getZ(), 2, 0.3, 0.4, 0.3, 0.02);
        } else {
            // ---- WALL SWING: rope physics ----
            Vec3d toA = anchorNow.subtract(body);
            double dist = toA.length();
            if (dist < 0.5) { release(p, true); return; }
            Vec3d dir = toA.multiply(1.0 / dist);

            if (p.isSneaking()) g.length = Math.max(2.5, g.length - 0.25); // reel in

            if (dist > g.length) {
                double radial = v.dotProduct(dir);                 // >0 = moving toward anchor
                if (radial < 0) v = v.subtract(dir.multiply(radial)); // kill outward motion
                v = v.add(dir.multiply(Math.min(0.4, (dist - g.length) * 0.25)));
            }
            v = v.add(FX.look(p).multiply(0.035)); // steer / glide where you look
            v = v.add(0, 0.05, 0);                 // counter gravity a little
            if (p.horizontalCollision) v = v.add(0, 0.09, 0); // slide up along the wall
            double speed = v.length();
            if (speed > 2.2) v = v.multiply(2.2 / speed);

            setVelocity(p, v);
            p.fallDistance = 0;
        }

        drawChain(w, FX.hand(p), anchorNow);
        if (g.ticks % 6 == 0) FX.sound(w, p, "minecraft:block.chain.step", 0.5f, 0.8f + (float) Math.random() * 0.3f);
    }

    private static void drawChain(ServerWorld w, Vec3d from, Vec3d to) {
        double len = from.distanceTo(to);
        Vec3d step = to.subtract(from).normalize().multiply(0.5);
        int n = (int) (len / 0.5);
        for (int i = 0; i <= n; i++) {
            Vec3d pos = from.add(step.multiply(i));
            w.spawnParticles(i % 2 == 0 ? DARK : PURPLE, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
            if (i % 6 == 0) w.spawnParticles(ParticleTypes.SQUID_INK, pos.x, pos.y, pos.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
