package com.dawnward.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A thrown planet. Its look comes from the item it carries. */
public class PlanetShot extends ThrowableItemProjectile {
    public PlanetShot(EntityType<? extends PlanetShot> type, Level level) {
        super(type, level);
    }

    public PlanetShot(LivingEntity owner, Level level) {
        super(ArsenalRegistry.SHOT, owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ArsenalRegistry.planetItem(Planet.EARTH);
    }

    @Override
    protected float getGravity() {
        return 0;
    }

    private Planet planet() {
        for (Planet planet : Planet.values()) {
            if (getItem().is(ArsenalRegistry.planetItem(planet))) return planet;
        }
        return Planet.EARTH;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        int c = planet().color;
        DustParticleOptions trail = new DustParticleOptions(
            new Vector3f((c >> 16 & 255) / 255F, (c >> 8 & 255) / 255F, (c & 255) / 255F), 1.5F);
        Fx.puff(level, trail, position(), 6, 0.15);
        if (planet() == Planet.SATURN) Arsenal.ringAt(level, trail, position(), 1.2, tickCount);
        if (tickCount > 80) discard();
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel level) || !(getOwner() instanceof ServerPlayer p)
                || p.serverLevel() != level) {
            if (!level().isClientSide) discard();
            return;
        }
        Planet planet = planet();
        Vec3 at = hit.getLocation();
        double radius = planet == Planet.JUPITER || planet == Planet.SATURN ? 7 : 4;
        double force = planet == Planet.NEPTUNE ? -0.9 : planet == Planet.JUPITER ? 2.0 : 0.6;
        for (Mob mob : Fx.nearby(level, at, radius)) {
            if (planet == Planet.MARS) mob.setSecondsOnFire(6);
            if (planet == Planet.URANUS) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 4));
                mob.setTicksFrozen(400);
            }
        }
        Arsenal.blast(p, at, radius, planet.damage, force);
        if (planet == Planet.VENUS) {
            AreaEffectCloud cloud = new AreaEffectCloud(level, at.x, at.y, at.z);
            cloud.setOwner(p);
            cloud.setRadius(3.5F);
            cloud.setDuration(120);
            cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
            level.addFreshEntity(cloud);
        }
        if (planet == Planet.EARTH) {
            p.heal(6);
            BlockPos c = BlockPos.containing(at);
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-3, -2, -3), c.offset(3, 1, 3))) {
                if (level.mayInteract(p, pos)) BoneMealItem.growCrop(new ItemStack(net.minecraft.world.item.Items.BONE_MEAL), level, pos.immutable());
            }
        }
        for (int i = 1; i <= 3; i++) Arsenal.sphere(level, ParticleTypes.END_ROD, at, radius * i / 3, 24, i * 3);
        Fx.puff(level, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0);
        level.playSound(null, BlockPos.containing(at), SoundEvents.GENERIC_EXPLODE,
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.2F);
        discard();
    }
}
