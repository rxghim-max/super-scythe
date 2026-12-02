package com.superscythe;

import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

public class ScytheTicker {
    public static void tick(ServerPlayerEntity p) {
        if (p.getMainHandStack().isOf(ModItems.SUPER_SCYTHE)) {
            // Passive: Strength I while held
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 10, 0, true, false, true));

            ServerWorld w = FX.world(p);
            Vec3d hand = FX.hand(p);
            if (p.age % 2 == 0) {
                w.spawnParticles(ParticleTypes.SQUID_INK, hand.x, hand.y, hand.z, 1, 0.15, 0.2, 0.15, 0.01);
                w.spawnParticles(ParticleTypes.SMOKE, hand.x, hand.y, hand.z, 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (p.age % 8 == 0) {
                w.spawnParticles(ParticleTypes.SOUL_FIRE_FLAME, hand.x, hand.y, hand.z, 1, 0.2, 0.3, 0.2, 0.005);
            }
            if (p.age % 120 == 0) {
                FX.sound(w, p, "minecraft:particle.soul_escape", 0.4f, 0.6f);
            }
            if (p.age % 20 == 0) {
                DarkTracker.actionBar(p);
            }
        }
        Grapple.tick(p);
    }
}
