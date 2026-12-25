package com.dawnward;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

import java.util.Optional;
import java.util.UUID;

/** One entity covers all four ward states, so every player sees the same thing. */
public class WardEntity extends Entity {
    public enum Mode { HELD, THROWN, PLACED, BUBBLE }

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(WardEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(WardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(WardEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> HITS =
            SynchedEntityData.defineId(WardEntity.class, EntityDataSerializers.INT);

    // Client-side animation state
    public float shownRadius, previousRadius;
    public int rippleStart = -100;
    private int seenHits, lerpSteps;
    private Vec3 lerpTarget = Vec3.ZERO;

    private boolean returning;

    public WardEntity(EntityType<? extends WardEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER, Optional.empty());
        entityData.define(MODE, 0);
        entityData.define(RADIUS, 1.0F);
        entityData.define(HITS, 0);
    }

    public void setup(Player owner, Mode mode, float radius) {
        entityData.set(OWNER, Optional.of(owner.getUUID()));
        entityData.set(MODE, mode.ordinal());
        entityData.set(RADIUS, radius);
    }

    public Mode mode() { return Mode.values()[entityData.get(MODE)]; }
    public float radius() { return entityData.get(RADIUS); }
    public void setRadius(float r) { entityData.set(RADIUS, r); }
    public Player owner() {
        return entityData.get(OWNER).map(id -> level().getPlayerByUUID(id)).orElse(null);
    }
    public boolean ownedBy(Player p) {
        return entityData.get(OWNER).map(p.getUUID()::equals).orElse(false);
    }
    public void recall() { returning = true; }

    /** Where a HELD or BUBBLE ward belongs; also used by the renderer for smooth motion. */
    public Vec3 anchor(Player owner, float partial) {
        Vec3 eye = owner.getEyePosition(partial);
        if (mode() == Mode.BUBBLE) return eye.add(0, -0.7, 0);
        return eye.add(owner.getViewVector(partial).scale(1.3)).add(0, -0.25, 0);
    }

    public void ripple() {
        entityData.set(HITS, entityData.get(HITS) + 1);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.PLAYERS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        Player owner = owner();
        if (owner == null || !owner.isAlive()) {
            discard();
            return;
        }
        switch (mode()) {
            case HELD -> {
                if (tickCount > 2 && !(owner.isUsingItem() && owner.getUseItem().is(Dawnward.WARD_ITEM.get()))) {
                    discard();
                    return;
                }
                follow(owner);
            }
            case BUBBLE -> {
                if (tickCount > WardConfig.BUBBLE_TICKS.get()) {
                    discard();
                    return;
                }
                follow(owner);
            }
            case THROWN -> fly(owner);
            case PLACED -> { }
        }
        deflect(owner);
    }

    private void follow(Player owner) {
        setPos(anchor(owner, 1.0F));
        setYRot(owner.getYRot());
        setXRot(owner.getXRot());
    }

    private void fly(Player owner) {
        if (tickCount > 24) returning = true;
        Vec3 velocity = getDeltaMovement();
        if (returning) {
            Vec3 back = owner.getEyePosition().subtract(position());
            if (back.length() < 1.5 || tickCount > 200) {
                discard();
                return;
            }
            // Returning wards pass through blocks so they can never get stuck.
            velocity = velocity.scale(0.75).add(back.normalize().scale(0.45));
        } else {
            BlockHitResult hit = level().clip(new ClipContext(position(), position().add(velocity),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (hit.getType() == HitResult.Type.BLOCK) {
                Direction.Axis axis = hit.getDirection().getAxis();
                velocity = new Vec3(
                        axis == Direction.Axis.X ? -velocity.x : velocity.x,
                        axis == Direction.Axis.Y ? -velocity.y : velocity.y,
                        axis == Direction.Axis.Z ? -velocity.z : velocity.z);
                ripple();
            }
        }
        setDeltaMovement(velocity);
        setPos(position().add(velocity));
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(radius() * 0.6), e -> e != owner && e.isAlive())) {
            if (target.hurt(damageSources().thrown(this, owner), 6.0F)) {
                target.knockback(0.8, -velocity.x, -velocity.z);
                ripple();
            }
        }
    }

    private void deflect(Player owner) {
        float r = radius();
        Vec3 center = position();
        for (Projectile p : level().getEntitiesOfClass(Projectile.class, getBoundingBox().inflate(r + 4.0))) {
            Vec3 v = p.getDeltaMovement();
            if (p.getOwner() == owner || v.lengthSqr() < 0.01) continue;
            Vec3 from = p.position();
            Vec3 to = from.add(v);
            Vec3 normal;
            Vec3 contact;
            if (mode() == Mode.BUBBLE) {
                if (from.distanceTo(center) < r || to.distanceTo(center) > r) continue;
                normal = from.subtract(center).normalize();
                contact = center.add(normal.scale(r + 0.2));
            } else {
                Vec3 facing = Vec3.directionFromRotation(getXRot(), getYRot());
                double a = from.subtract(center).dot(facing);
                double b = to.subtract(center).dot(facing);
                if (a * b > 0 || a == b) continue;
                Vec3 cross = from.add(v.scale(a / (a - b)));
                if (cross.distanceTo(center) > r) continue;
                normal = a >= 0 ? facing : facing.reverse();
                contact = cross.add(normal.scale(0.2));
            }
            bounce(p, owner, normal, contact);
        }
    }

    public void bounce(Projectile p, Player owner, Vec3 normal, Vec3 contact) {
        Vec3 v = p.getDeltaMovement();
        Vec3 out = v.subtract(normal.scale(2 * v.dot(normal))).scale(0.8);
        p.setPos(contact);
        p.setDeltaMovement(out);
        p.setOwner(owner);
        p.hasImpulse = true;
        p.hurtMarked = true;
        if (p instanceof AbstractHurtingProjectile fireball) {
            Vec3 push = out.normalize().scale(0.1);
            fireball.xPower = push.x;
            fireball.yPower = push.y;
            fireball.zPower = push.z;
        }
        ripple();
    }

    private void clientTick() {
        if (lerpSteps > 0) {
            Vec3 next = position().add(lerpTarget.subtract(position()).scale(1.0 / lerpSteps--));
            setPos(next);
        }
        if (mode() == Mode.THROWN || (mode() == Mode.PLACED && tickCount % 4 == 0)) {
            for (int i = 0; i < 3; i++) {
                level().addParticle(Dawnward.MOTE.get(),
                        getRandomX(radius() * 2), getY() + (random.nextDouble() - 0.5) * radius(),
                        getRandomZ(radius() * 2), 0, 0.01, 0);
            }
        }
        previousRadius = shownRadius;
        shownRadius = Mth.lerp(0.3F, shownRadius, radius());
        int hits = entityData.get(HITS);
        if (hits != seenHits) {
            seenHits = hits;
            rippleStart = tickCount;
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        lerpTarget = new Vec3(x, y, z);
        lerpSteps = Math.max(1, steps);
        setRot(yaw, pitch);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
