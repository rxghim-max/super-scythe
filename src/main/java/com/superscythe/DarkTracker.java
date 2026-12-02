package com.superscythe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Tracks the nearest player you have killed. Kill list is kept in memory (resets on server restart). */
public class DarkTracker {
    private static final Map<UUID, Set<UUID>> KILLS = new HashMap<>();
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
    private static final DustParticleEffect TRAIL = new DustParticleEffect(0x8000E6, 1.3f);

    public static void onDeath(LivingEntity victim, DamageSource source) {
        Entity killer = source.getAttacker();
        if (killer instanceof ServerPlayerEntity k && victim instanceof ServerPlayerEntity v && k != v) {
            KILLS.computeIfAbsent(k.getUuid(), x -> new HashSet<>()).add(v.getUuid());
        }
    }

    public static ServerPlayerEntity nearest(ServerPlayerEntity p) {
        Set<UUID> victims = KILLS.get(p.getUuid());
        MinecraftServer server = FX.world(p).getServer();
        if (victims == null || server == null) return null;
        ServerPlayerEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (UUID id : victims) {
            ServerPlayerEntity t = server.getPlayerManager().getPlayer(id);
            if (t == null || t == p || !t.isAlive()) continue;
            double d = t.getEntityWorld() == p.getEntityWorld() ? t.squaredDistanceTo(p) : 1.0e12 + t.squaredDistanceTo(p);
            if (d < bestD) { bestD = d; best = t; }
        }
        return best;
    }

    /** Sneak + right-click: full ping with chat info and a particle trail. */
    public static void pulse(ServerPlayerEntity p) {
        ServerWorld w = FX.world(p);
        ServerPlayerEntity t = nearest(p);
        FX.sound(w, p, "minecraft:entity.warden.heartbeat", 1.0f, 0.7f);
        if (t == null) {
            p.sendMessage(Text.literal("Dark Tracker: no marked prey is online.").formatted(Formatting.DARK_PURPLE), true);
            return;
        }
        String coords = t.getBlockX() + ", " + t.getBlockY() + ", " + t.getBlockZ();
        if (t.getEntityWorld() == p.getEntityWorld()) {
            int dist = (int) Math.sqrt(t.squaredDistanceTo(p));
            p.sendMessage(Text.literal("☠ Dark Tracker: " + t.getName().getString() + " — " + dist
                    + " blocks away [" + coords + "]").formatted(Formatting.DARK_PURPLE), false);
            Vec3d dir = FX.pos(t).subtract(FX.pos(p));
            dir = new Vec3d(dir.x, 0, dir.z).normalize();
            for (int i = 2; i < 20; i++) {
                Vec3d pos = FX.pos(p).add(dir.multiply(i * 0.8)).add(0, 0.2 + 0.05 * i, 0);
                w.spawnParticles(TRAIL, pos.x, pos.y, pos.z, 2, 0.05, 0.05, 0.05, 0);
                w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.x, pos.y, pos.z, 1, 0.05, 0.05, 0.05, 0.01);
            }
        } else {
            String dim = FX.world(t).getRegistryKey().getValue().getPath();
            p.sendMessage(Text.literal("☠ Dark Tracker: " + t.getName().getString() + " is in the " + dim
                    + " [" + coords + "]").formatted(Formatting.DARK_PURPLE), false);
        }
        w.spawnParticles(ParticleTypes.SQUID_INK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
    }

    /** Passive compass in the action bar while holding the scythe. */
    public static void actionBar(ServerPlayerEntity p) {
        ServerPlayerEntity t = nearest(p);
        if (t == null) return;
        if (t.getEntityWorld() != p.getEntityWorld()) {
            p.sendMessage(Text.literal("☠ " + t.getName().getString() + " (other dimension)").formatted(Formatting.DARK_PURPLE), true);
            return;
        }
        double dx = t.getX() - p.getX(), dz = t.getZ() - p.getZ();
        double targetYaw = Math.toDegrees(Math.atan2(-dx, dz));
        double diff = MathHelper.wrapDegrees(targetYaw - p.getYaw());
        int idx = ((int) Math.round(diff / 45.0) % 8 + 8) % 8;
        int dist = (int) Math.sqrt(t.squaredDistanceTo(p));
        p.sendMessage(Text.literal("☠ " + t.getName().getString() + "  " + ARROWS[idx] + "  " + dist + "m")
                .formatted(Formatting.DARK_PURPLE), true);
    }
}
