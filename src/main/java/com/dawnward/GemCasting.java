package com.dawnward;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-side effects for every gem item. */
public final class GemCasting {
    private record Hook(ServerLevel level, Vec3 anchor, int start) {}

    private static final Map<UUID, Hook> HOOKS = new HashMap<>();
    /** Players whose next landing is harmless, with the time they were launched. */
    private static final Map<UUID, Integer> SAFE = new HashMap<>();

    public static boolean cast(ServerPlayer p, GemPower power) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        boolean done = true;
        switch (power) {
            case COMET_HOOK -> {
                if (HOOKS.remove(p.getUUID()) == null) {
                    BlockHitResult hit = aim(p, 32);
                    done = hit.getType() == HitResult.Type.BLOCK;
                    if (done) {
                        HOOKS.put(p.getUUID(), new Hook(level, hit.getLocation(), p.tickCount));
                        SAFE.put(p.getUUID(), p.tickCount);
                    }
                }
            }
            case BLINK_SHARD -> {
                Vec3 target = aim(p, 16).getLocation().subtract(look.scale(0.8));
                AABB box = p.getBoundingBox().move(target.subtract(p.position()));
                done = level.noCollision(p, box);
                if (done) {
                    burst(level, p.position().add(0, 1, 0), 40);
                    p.teleportTo(target.x, target.y, target.z);
                    p.resetFallDistance();
                }
            }
            case GALE_FAN -> {
                for (LivingEntity e : foes(p, p.position(), 8)) {
                    Vec3 to = e.position().subtract(p.position()).normalize();
                    if (to.dot(look) > 0.4) push(e, to.scale(1.8).add(0, 0.5, 0));
                }
            }
            case FROST_LANTERN -> foes(p, p.position(), 7).forEach(e -> {
                e.setTicksFrozen(300);
                effect(e, MobEffects.MOVEMENT_SLOWDOWN, 120, 3);
                burst(level, e.getEyePosition(), 12);
            });
            case EMBER_BRAND -> foes(p, p.position(), 6).forEach(e -> {
                e.setSecondsOnFire(6);
                burst(level, e.getEyePosition(), 12);
            });
            case MENDING_CHIME -> {
                for (Player ally : level.getEntitiesOfClass(Player.class, p.getBoundingBox().inflate(8))) {
                    ally.heal(8);
                    burst(level, ally.position().add(0, 1, 0), 30);
                }
            }
            case SKYBOUND_ANKLET -> {
                done = p.onGround();
                if (done) launch(p, new Vec3(look.x * 0.4, 1.4, look.z * 0.4));
            }
            case DASH_CRYSTAL -> launch(p, look.scale(1.8).add(0, 0.2, 0));
            case GRAVITY_ORB -> {
                Vec3 spot = aim(p, 24).getLocation();
                burst(level, spot, 80);
                foes(p, spot, 8).forEach(e -> push(e, spot.subtract(e.position()).scale(0.22).add(0, 0.25, 0)));
            }
            case STARFALL_ROD -> {
                Vec3 spot = aim(p, 32).getLocation();
                for (int i = 0; i < 24; i++) burst(level, spot.add(0, i * 0.5, 0), 4);
                burst(level, spot, 100);
                foes(p, spot, 3).forEach(e -> e.hurt(p.damageSources().indirectMagic(p, p), 10));
            }
            case MOONVEIL -> effect(p, MobEffects.INVISIBILITY, 300, 0);
            case TIDE_PEARL -> {
                effect(p, MobEffects.WATER_BREATHING, 600, 0);
                effect(p, MobEffects.DOLPHINS_GRACE, 600, 0);
            }
            case SUN_PRISM -> {
                Vec3 eye = p.getEyePosition();
                Vec3 end = aim(p, 24).getLocation();
                int steps = (int) (eye.distanceTo(end) * 3);
                for (int i = 3; i < steps; i++) {
                    Vec3 at = eye.lerp(end, (double) i / steps);
                    level.sendParticles(Dawnward.MOTE.get(), at.x, at.y - 0.2, at.z, 1, 0, 0, 0, 0);
                }
                for (LivingEntity e : foes(p, p.position(), 26)) {
                    if (e.getBoundingBox().inflate(0.3).clip(eye, end).isPresent()) {
                        e.hurt(p.damageSources().indirectMagic(p, p), 7);
                    }
                }
            }
            case SEEKER_LENS -> foes(p, p.position(), 32).forEach(e -> effect(e, MobEffects.GLOWING, 200, 0));
            case DRIFT_BELL -> effect(p, MobEffects.SLOW_FALLING, 300, 0);
            case STONE_SIGIL -> {
                effect(p, MobEffects.DAMAGE_RESISTANCE, 300, 1);
                effect(p, MobEffects.ABSORPTION, 600, 1);
            }
            case VERDANT_SEED -> {
                BlockPos center = p.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 1, 4))) {
                    BlockState state = level.getBlockState(pos);
                    if (state.getBlock() instanceof BonemealableBlock plant
                            && plant.isValidBonemealTarget(level, pos, state, false)) {
                        plant.performBonemeal(level, p.getRandom(), pos.immutable(), state);
                        burst(level, Vec3.atCenterOf(pos), 3);
                    }
                }
            }
            case LIFT_CRYSTAL -> foes(p, p.position(), 7).forEach(e -> effect(e, MobEffects.LEVITATION, 60, 1));
            case SWAP_MIRROR -> {
                Vec3 eye = p.getEyePosition();
                Vec3 end = aim(p, 24).getLocation();
                EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end,
                        p.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1),
                        e -> e instanceof LivingEntity && !(e instanceof Player) && e.isPickable(), 576);
                done = hit != null;
                if (done) {
                    Entity other = hit.getEntity();
                    Vec3 mine = p.position();
                    Vec3 theirs = other.position();
                    p.teleportTo(theirs.x, theirs.y, theirs.z);
                    other.teleportTo(mine.x, mine.y, mine.z);
                    burst(level, mine.add(0, 1, 0), 30);
                }
            }
            case CLEARWATER_DROP -> {
                p.clearFire();
                List<MobEffectInstance> active = new ArrayList<>(p.getActiveEffects());
                for (MobEffectInstance e : active) {
                    if (e.getEffect().getCategory() == MobEffectCategory.HARMFUL) p.removeEffect(e.getEffect());
                }
            }
        }
        if (done) {
            burst(level, p.position().add(0, 1, 0), 30);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 1.5F, 0.6F + power.ordinal() * 0.05F);
        }
        return done;
    }

    private static BlockHitResult aim(ServerPlayer p, double range) {
        return (BlockHitResult) p.pick(range, 1.0F, false);
    }

    /** Creatures in range, never players. */
    private static List<LivingEntity> foes(ServerPlayer p, Vec3 center, double range) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                AABB.ofSize(center, range * 2, range * 2, range * 2),
                e -> !(e instanceof Player) && e.isAlive() && e.position().distanceTo(center) <= range);
    }

    private static void effect(LivingEntity e, MobEffect type, int ticks, int strength) {
        e.addEffect(new MobEffectInstance(type, ticks, strength));
    }

    private static void push(Entity e, Vec3 velocity) {
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
    }

    private static void launch(ServerPlayer p, Vec3 velocity) {
        push(p, velocity);
        SAFE.put(p.getUUID(), p.tickCount);
    }

    private static void burst(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(Dawnward.MOTE.get(), at.x, at.y, at.z, count, 0.4, 0.4, 0.4, 0.05);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Hook hook = HOOKS.get(p.getUUID());
        if (hook != null) {
            Vec3 pull = hook.anchor().subtract(p.position().add(0, 1, 0));
            boolean holding = p.getMainHandItem().getItem() == Dawnward.hook()
                    || p.getOffhandItem().getItem() == Dawnward.hook();
            if (!holding || !p.isAlive() || p.serverLevel() != hook.level()
                    || pull.length() < 1.5 || p.tickCount - hook.start() > 60) {
                HOOKS.remove(p.getUUID());
                push(p, p.getLookAngle().scale(0.3).add(0, 0.5, 0));
            } else {
                push(p, pull.normalize().scale(Math.min(1.3, pull.length() * 0.3)));
                p.resetFallDistance();
                // The rope: a line of motes from hand to anchor.
                Vec3 from = p.position().add(0, 1, 0);
                int steps = (int) pull.length() + 2;
                for (int i = 1; i <= steps; i++) {
                    Vec3 at = from.lerp(hook.anchor(), (double) i / steps);
                    hook.level().sendParticles(Dawnward.MOTE.get(), at.x, at.y, at.z, 1, 0, 0, 0, 0);
                }
            }
        }
        Integer launched = SAFE.get(p.getUUID());
        if (launched != null && !HOOKS.containsKey(p.getUUID()) && p.tickCount - launched > 10
                && (p.onGround() || p.isInWater())) {
            SAFE.remove(p.getUUID());
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && SAFE.remove(p.getUUID()) != null) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        HOOKS.remove(event.getEntity().getUUID());
        SAFE.remove(event.getEntity().getUUID());
    }

    private GemCasting() {}
}
