package com.superscythe;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

/** Small helpers. Sounds are looked up by id so they survive vanilla renames. */
final class FX {
    private FX() {}

    static ServerWorld world(Entity e) { return (ServerWorld) e.getEntityWorld(); }
    static Vec3d pos(Entity e) { return new Vec3d(e.getX(), e.getY(), e.getZ()); }
    static Vec3d eye(PlayerEntity p) { return new Vec3d(p.getX(), p.getEyeY(), p.getZ()); }
    static Vec3d look(PlayerEntity p) { return Vec3d.fromPolar(p.getPitch(), p.getYaw()); }
    static Vec3d hand(PlayerEntity p) {
        return pos(p).add(0, p.getHeight() * 0.7, 0).add(look(p).multiply(0.6));
    }

    static void sound(ServerWorld w, double x, double y, double z, String id, float vol, float pitch) {
        SoundEvent ev = Registries.SOUND_EVENT.get(Identifier.of(id));
        if (ev != null) w.playSound(null, x, y, z, ev, SoundCategory.PLAYERS, vol, pitch);
    }

    static void sound(ServerWorld w, Entity e, String id, float vol, float pitch) {
        sound(w, e.getX(), e.getY(), e.getZ(), id, vol, pitch);
    }
}
