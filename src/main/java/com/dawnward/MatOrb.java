package com.dawnward;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** A planet, sun or moon launched by armor and swords. */
public class MatOrb extends ThrowableItemProjectile {
    public MatOrb(EntityType<? extends MatOrb> type, Level level) {
        super(type, level);
    }

    public MatOrb(LivingEntity owner, Level level) {
        super(Content.ORB.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Content.ORBS.get(Mat.VOIDGLASS.ordinal()).get();
    }

    @Override
    protected float getGravity() {
        return 0;
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(Dawnward.MOTE.get(), getX(), getY(), getZ(), 2, 0.1, 0.1, 0.1, 0);
            if (tickCount > 40) discard();
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(Dawnward.MOTE.get(), getX(), getY(), getZ(), 60, 1.2, 0.6, 1.2, 0.2);
            for (LivingEntity e : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3),
                    e -> e instanceof Enemy)) {
                e.hurt(damageSources().thrown(this, getOwner()), 7);
            }
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
