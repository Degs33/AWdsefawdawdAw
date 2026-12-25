package com.dawnward;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public final class GadgetServer {
    private static final class Shot {
        ServerPlayer owner;
        ServerLevel level;
        Vec3 pos, velocity;
        boolean grenade;
        int age, vortex;
    }

    private static final class Stuck {
        double x, z;
        int until;
    }

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static final Map<UUID, Stuck> FOAMED = new HashMap<>();
    private static final Map<UUID, Mob> GRABBED = new HashMap<>();

    public static boolean fire(ServerPlayer p, Gadget gadget) {
        switch (gadget) {
            case PULSE_BLASTER -> {
                shoot(p, p.getLookAngle().scale(2.2), false);
                sound(p, SoundEvents.BEACON_DEACTIVATE, 2.0F);
            }
            case SINGULARITY_GRENADE -> {
                shoot(p, p.getLookAngle().scale(1.0).add(0, 0.2, 0), true);
                sound(p, SoundEvents.ENDER_PEARL_THROW, 0.6F);
            }
            case ARC_CASTER -> {
                LivingEntity next = aimed(p, 20);
                if (next == null) return false;
                Vec3 from = hand(p);
                Set<LivingEntity> hit = new HashSet<>();
                for (int i = 0; i < 5 && next != null; i++) {
                    Vec3 to = next.getBoundingBox().getCenter();
                    line(p.serverLevel(), Dawnward.MOTE.get(), from, to, 0.25);
                    next.hurt(p.damageSources().indirectMagic(p, p), 9 - i);
                    hit.add(next);
                    from = to;
                    Vec3 here = to;
                    next = p.serverLevel().getEntitiesOfClass(LivingEntity.class, next.getBoundingBox().inflate(6),
                                    e -> e instanceof Mob && e.isAlive() && !hit.contains(e))
                            .stream().min(Comparator.comparingDouble(e -> e.position().distanceToSqr(here)))
                            .orElse(null);
                }
                sound(p, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.8F);
            }
            case GRAVITY_GAUNTLET -> {
                Mob mob = GRABBED.remove(p.getUUID());
                if (mob != null) {
                    mob.setDeltaMovement(p.getLookAngle().scale(2.4));
                    mob.hurtMarked = true;
                    mob.hurt(p.damageSources().playerAttack(p), 4);
                    sound(p, SoundEvents.PISTON_EXTEND, 0.6F);
                } else if (aimed(p, 16) instanceof Mob target && target.getMaxHealth() <= 100) {
                    GRABBED.put(p.getUUID(), target);
                    sound(p, SoundEvents.BEACON_ACTIVATE, 1.6F);
                } else {
                    return false;
                }
            }
            default -> { }
        }
        return true;
    }

    /** Foam hose: a cone of foam that pins every mob it coats. */
    public static void spray(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        Vec3 nozzle = hand(p);
        for (int i = 0; i < 6; i++) {
            Vec3 v = look.add((p.getRandom().nextDouble() - 0.5) * 0.3,
                    (p.getRandom().nextDouble() - 0.5) * 0.3, (p.getRandom().nextDouble() - 0.5) * 0.3);
            // A count of zero makes the offsets act as velocity.
            level.sendParticles(Dawnward.FOAM.get(), nozzle.x, nozzle.y, nozzle.z, 0, v.x, v.y, v.z, 0.8);
        }
        for (Mob mob : level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(8))) {
            Vec3 to = mob.getBoundingBox().getCenter().subtract(p.getEyePosition());
            if (to.length() > 7 || to.normalize().dot(look) < 0.9 || !p.hasLineOfSight(mob)) continue;
            Stuck stuck = FOAMED.computeIfAbsent(mob.getUUID(), id -> new Stuck());
            if (stuck.until < level.getServer().getTickCount()) {
                stuck.x = mob.getX();
                stuck.z = mob.getZ();
            }
            stuck.until = level.getServer().getTickCount() + 160;
        }
        if (p.tickCount % 4 == 0) sound(p, SoundEvents.BUCKET_EMPTY_POWDER_SNOW, 1.4F);
    }

    public static void charge(ServerPlayer p, int ticks) {
        Vec3 at = hand(p);
        p.serverLevel().sendParticles(Dawnward.MOTE.get(), at.x, at.y, at.z, Math.min(8, ticks / 4), 0.2, 0.2, 0.2, 0);
        if (ticks == 20) sound(p, SoundEvents.BEACON_POWER_SELECT, 1.8F);
    }

    /** Rail lance: pierces every mob in a line and kicks the shooter back. */
    public static void rail(ServerPlayer p) {
        Vec3 start = p.getEyePosition();
        Vec3 end = block(p.serverLevel(), p, start, start.add(p.getLookAngle().scale(48))).getLocation();
        line(p.serverLevel(), Dawnward.MOTE.get(), hand(p), end, 0);
        for (Mob mob : p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(start, end).inflate(1))) {
            if (mob.getBoundingBox().inflate(0.4).clip(start, end).isPresent()) {
                mob.hurt(p.damageSources().indirectMagic(p, p), 18);
            }
        }
        p.setDeltaMovement(p.getDeltaMovement().subtract(p.getLookAngle().scale(0.7)));
        p.hurtMarked = true;
        sound(p, SoundEvents.TRIDENT_THUNDER, 1.6F);
    }

    private static void shoot(ServerPlayer p, Vec3 velocity, boolean grenade) {
        Shot s = new Shot();
        s.owner = p;
        s.level = p.serverLevel();
        s.pos = hand(p);
        s.velocity = velocity;
        s.grenade = grenade;
        SHOTS.add(s);
    }

    private static Vec3 hand(ServerPlayer p) {
        return p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.35, 0);
    }

    private static BlockHitResult block(ServerLevel level, ServerPlayer p, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    private static LivingEntity aimed(ServerPlayer p, double range) {
        Vec3 start = p.getEyePosition();
        Vec3 end = block(p.serverLevel(), p, start, start.add(p.getLookAngle().scale(range))).getLocation();
        return p.serverLevel().getEntitiesOfClass(Mob.class, new AABB(start, end).inflate(1),
                        e -> e.isAlive() && e.getBoundingBox().inflate(0.4).clip(start, end).isPresent())
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null);
    }

    private static void line(ServerLevel level, SimpleParticleType type, Vec3 from, Vec3 to, double jitter) {
        int steps = (int) (from.distanceTo(to) * 4) + 1;
        for (int i = 0; i <= steps; i++) {
            Vec3 at = from.lerp(to, (double) i / steps);
            level.sendParticles(type, at.x, at.y, at.z, 1, jitter / 3, jitter / 3, jitter / 3, 0);
        }
    }

    private static void sound(ServerPlayer p, SoundEvent sound, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, 0.8F, pitch);
    }

    /** Returns false once the shot is finished. */
    private static boolean step(Shot s) {
        if (s.vortex > 0) {
            for (int i = 0; i < 16; i++) {
                double a = s.vortex * 0.4 + i * Math.PI / 8;
                double d = 0.3 + (i % 4) * 0.6;
                s.level.sendParticles(Dawnward.MOTE.get(), s.pos.x + Math.cos(a) * d, s.pos.y,
                        s.pos.z + Math.sin(a) * d, 1, 0, 0, 0, 0);
            }
            for (Mob mob : s.level.getEntitiesOfClass(Mob.class, new AABB(s.pos, s.pos).inflate(8))) {
                Vec3 pull = s.pos.subtract(mob.position()).normalize().scale(0.18);
                mob.setDeltaMovement(mob.getDeltaMovement().scale(0.8).add(pull));
                mob.hurtMarked = true;
            }
            if (--s.vortex > 0) return true;
            s.level.sendParticles(Dawnward.MOTE.get(), s.pos.x, s.pos.y, s.pos.z, 200, 1, 1, 1, 0.3);
            for (Mob mob : s.level.getEntitiesOfClass(Mob.class, new AABB(s.pos, s.pos).inflate(4))) {
                mob.hurt(s.owner.damageSources().indirectMagic(s.owner, s.owner), 14);
            }
            return false;
        }
        Vec3 next = s.pos.add(s.velocity);
        BlockHitResult wall = block(s.level, s.owner, s.pos, next);
        if (wall.getType() == HitResult.Type.BLOCK) next = wall.getLocation();
        Mob struck = null;
        for (Mob mob : s.level.getEntitiesOfClass(Mob.class, new AABB(s.pos, next).inflate(1))) {
            if (mob.getBoundingBox().inflate(0.3).clip(s.pos, next).isPresent()) struck = mob;
        }
        line(s.level, Dawnward.MOTE.get(), s.pos, next, 0);
        s.pos = next;
        boolean hit = struck != null || wall.getType() == HitResult.Type.BLOCK;
        if (s.grenade) {
            s.velocity = s.velocity.add(0, -0.05, 0);
            if (hit) {
                s.pos = next.subtract(s.velocity.normalize().scale(0.5));
                s.vortex = 60;
            }
            return s.vortex > 0 || ++s.age < 100;
        }
        if (struck != null) struck.hurt(s.owner.damageSources().indirectMagic(s.owner, s.owner), 8);
        return !hit && ++s.age < 30;
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        SHOTS.removeIf(s -> !step(s));
        GRABBED.entrySet().removeIf(entry -> {
            ServerPlayer p = event.getServer().getPlayerList().getPlayer(entry.getKey());
            Mob mob = entry.getValue();
            if (p == null || !p.isAlive() || !mob.isAlive() || mob.level() != p.level()
                    || !(p.getMainHandItem().getItem() instanceof GadgetItem)) return true;
            Vec3 target = p.getEyePosition().add(p.getLookAngle().scale(4)).add(0, -mob.getBbHeight() / 2, 0);
            mob.setDeltaMovement(target.subtract(mob.position()).scale(0.4));
            mob.hurtMarked = true;
            mob.resetFallDistance();
            return false;
        });
    }

    @SubscribeEvent
    public static void foamed(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob.level() instanceof ServerLevel level)) return;
        Stuck stuck = FOAMED.get(mob.getUUID());
        if (stuck == null) return;
        if (stuck.until < level.getServer().getTickCount() || !mob.isAlive()) {
            FOAMED.remove(mob.getUUID());
            return;
        }
        mob.getNavigation().stop();
        mob.setPos(stuck.x, mob.getY(), stuck.z);
        mob.setDeltaMovement(0, Math.min(0, mob.getDeltaMovement().y), 0);
        if (mob.tickCount % 4 == 0) {
            level.sendParticles(Dawnward.FOAM.get(), mob.getX(), mob.getY() + mob.getBbHeight() * 0.4, mob.getZ(),
                    10, mob.getBbWidth() * 0.35, mob.getBbHeight() * 0.25, mob.getBbWidth() * 0.35, 0);
        }
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        SHOTS.clear();
        FOAMED.clear();
        GRABBED.clear();
    }

    private GadgetServer() {}
}
