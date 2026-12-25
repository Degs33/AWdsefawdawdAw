package com.dawnward.relic;

import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Shared particles, sounds, messages and aiming. */
final class Fx {
    static final ParticleOptions AMBER = new DustParticleOptions(new Vector3f(1.0F, 0.7F, 0.2F), 1.0F);
    static final ParticleOptions TEAL = new DustParticleOptions(new Vector3f(0.2F, 0.9F, 0.8F), 1.0F);

    static void puff(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0.01);
    }

    static void line(ServerLevel level, ParticleOptions type, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int points = (int) Math.min(64, step.length() * 3) + 1;
        for (int i = 0; i <= points; i++) puff(level, type, from.add(step.scale((double) i / points)), 1, 0);
    }

    static void ring(ServerLevel level, ParticleOptions type, Vec3 centre, double radius) {
        for (int i = 0; i < 32; i++) {
            double a = Math.PI * 2 * i / 32;
            puff(level, type, centre.add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius), 1, 0);
        }
    }

    static Vec3 middle(Entity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    static void sound(ServerPlayer player, SoundEvent sound, float pitch) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
            sound, SoundSource.PLAYERS, 1.0F, pitch);
    }

    static void say(ServerPlayer player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    static boolean usable(Entity entity) {
        return entity instanceof Mob mob && mob.isAlive()
            && !(mob instanceof EnderDragon) && !(mob instanceof WitherBoss);
    }

    /** The mob under the crosshair, or null. Walls block it. */
    static Mob aim(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = player.pick(range, 0, false).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end,
            new AABB(eye, end).inflate(1.0), Fx::usable, eye.distanceToSqr(end));
        if (hit == null) {
            say(player, "Aim at a creature");
            return null;
        }
        return (Mob) hit.getEntity();
    }

    static List<Mob> nearby(ServerLevel level, Vec3 at, double radius) {
        return level.getEntitiesOfClass(Mob.class, new AABB(at, at).inflate(radius), Fx::usable);
    }
}
