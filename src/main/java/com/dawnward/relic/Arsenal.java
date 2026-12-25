package com.dawnward.relic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.DragonFireball;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The second wave of items. None of them has a cooldown. */
public enum Arsenal {
    METEOR_HAMMER((p, l) -> {
        push(p, new Vec3(p.getLookAngle().x, 1.3, p.getLookAngle().z));
        Tasks.run(100, age -> {
            p.fallDistance = 0;
            Fx.puff(l, ParticleTypes.FLAME, p.position(), 8, 0.3);
            return here(p, l) && (age < 8 || !p.onGround());
        }, () -> {
            if (!here(p, l)) return;
            Fx.puff(l, ParticleTypes.EXPLOSION_EMITTER, p.position(), 1, 0);
            sound(p, SoundEvents.GENERIC_EXPLODE, 0.7F);
            blast(p, p.position(), 7, 14, 1.4);
        });
    }),
    BLACK_HOLE_POCKET((p, l) -> {
        Vec3 at = spot(p, 24).add(0, 1.5, 0);
        Tasks.run(80, age -> {
            for (Entity e : l.getEntities(p, box(at, 10), x -> Fx.usable(x) || x instanceof ItemEntity)) {
                push(e, e.getDeltaMovement().scale(0.6).add(at.subtract(e.position()).normalize().scale(0.25)));
            }
            sphere(l, ParticleTypes.PORTAL, at, 2.5 - (age % 20) * 0.1, 30, age);
            sphere(l, ParticleTypes.SQUID_INK, at, 0.5, 12, -age);
            return true;
        }, () -> {
            Fx.puff(l, ParticleTypes.SONIC_BOOM, at, 1, 0);
            blast(p, at, 6, 12, 1.8);
        });
    }),
    STORM_CALLER((p, l) -> {
        Vec3 from = p.position();
        Vec3 way = flat(p);
        Tasks.run(30, age -> {
            if (age % 4 == 0) bolt(p, l, from.add(way.scale(age * 0.7)), 8);
            return true;
        }, () -> {});
    }),
    LASER_YOYO((p, l) -> {
        Vec3 look = p.getLookAngle();
        Tasks.run(30, age -> {
            Vec3 at = p.getEyePosition().add(look.scale(14 * Math.sin(Math.PI * age / 30)));
            Fx.line(l, Fx.TEAL, p.getEyePosition().add(0, -0.3, 0), at);
            sphere(l, ParticleTypes.END_ROD, at, 0.6, 8, age);
            blast(p, at, 1.4, 5, 0.2);
            return here(p, l);
        }, () -> {});
    }),
    BUZZSAW_DISC((p, l) -> {
        Mob first = Fx.aim(p, 24);
        if (first == null) return;
        Set<Mob> done = new HashSet<>();
        Mob[] next = {first};
        Vec3[] at = {p.getEyePosition()};
        Tasks.run(120, age -> {
            Vec3 to = Fx.middle(next[0]).subtract(at[0]);
            at[0] = to.length() < 1.2 ? Fx.middle(next[0]) : at[0].add(to.normalize().scale(1.2));
            ringAt(l, Fx.AMBER, at[0], 0.7, age);
            if (to.length() >= 1.2) return next[0].isAlive();
            done.add(next[0]);
            hurt(p, next[0], 9);
            next[0] = Fx.nearby(l, at[0], 10).stream().filter(m -> !done.contains(m)).findFirst().orElse(null);
            return next[0] != null && done.size() < 6;
        }, () -> {});
    }),
    ORBIT_BLADES((p, l) -> Tasks.run(200, age -> {
        for (int i = 0; i < 5; i++) {
            double a = age * 0.3 + i * Math.PI * 2 / 5;
            Vec3 at = p.position().add(Math.cos(a) * 2.5, 1, Math.sin(a) * 2.5);
            Fx.line(l, ParticleTypes.CRIT, at.add(0, -0.4, 0), at.add(0, 0.4, 0));
            if (age % 4 == 0) blast(p, at, 1, 5, 0.4);
        }
        return here(p, l);
    }, () -> {})),
    PHOENIX_FEATHER((p, l) -> {
        Vec3 from = p.getEyePosition();
        Vec3 way = p.getLookAngle();
        Vec3 side = flat(p).yRot((float) (Math.PI / 2));
        Tasks.run(40, age -> {
            Vec3 head = from.add(way.scale(age * 0.8));
            double flap = Math.sin(age * 0.6) * 1.2;
            for (int s : new int[] {-1, 1}) Fx.line(l, ParticleTypes.FLAME, head, head.add(side.scale(3 * s)).add(0, flap, 0).subtract(way));
            for (Mob m : Fx.nearby(l, head, 3)) {
                m.setSecondsOnFire(6);
                hurt(p, m, 6);
            }
            return true;
        }, () -> {});
    }),
    FROST_PATH((p, l) -> {
        Tasks.run(200, age -> {
            BlockPos under = p.blockPosition().below();
            for (BlockPos pos : BlockPos.betweenClosed(under.offset(-2, 0, -2), under.offset(2, 0, 2))) {
                if (l.getBlockState(pos).is(Blocks.WATER)) l.setBlock(pos, Blocks.FROSTED_ICE.defaultBlockState(), 3);
            }
            Fx.puff(l, ParticleTypes.SNOWFLAKE, p.position(), 6, 0.5);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 10, 2, false, false));
            return here(p, l);
        }, () -> {});
    }),
    EARTH_WALL((p, l) -> {
        Vec3 way = flat(p);
        Vec3 side = way.yRot((float) (Math.PI / 2));
        for (int x = -3; x <= 3; x++) {
            for (int y = 0; y < 4; y++) {
                BlockPos pos = BlockPos.containing(p.position().add(way.scale(3)).add(side.scale(x)).add(0, y, 0));
                if (TempBlocks.place(p, pos, Blocks.DEEPSLATE_BRICKS.defaultBlockState(), 200)) crumbs(l, Vec3.atCenterOf(pos), Blocks.DIRT);
            }
        }
        sound(p, SoundEvents.ANVIL_LAND, 0.5F);
    }),
    CAGE_KEY((p, l) -> {
        Mob m = Fx.aim(p, 20);
        if (m == null) return;
        BlockPos c = m.blockPosition();
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 3; y++) {
                    if (Math.abs(x) == 2 || Math.abs(z) == 2 || y == 3) {
                        TempBlocks.place(p, c.offset(x, y, z), Blocks.TINTED_GLASS.defaultBlockState(), 300);
                    }
                }
            }
        }
        sound(p, SoundEvents.ANVIL_PLACE, 1.3F);
    }),
    QUAKE_GAUNTLET((p, l) -> {
        Vec3 from = p.position();
        Vec3 way = flat(p);
        Set<Mob> done = new HashSet<>();
        Tasks.run(24, age -> {
            Vec3 at = from.add(way.scale(age));
            crumbs(l, at.add(0, 0.3, 0), Blocks.STONE);
            for (Mob m : Fx.nearby(l, at, 2.5)) {
                if (done.add(m)) {
                    hurt(p, m, 8);
                    push(m, new Vec3(0, 1.0, 0));
                }
            }
            return true;
        }, () -> {});
    }),
    TORNADO_JAR((p, l) -> {
        Vec3 from = p.position().add(flat(p).scale(3));
        Vec3 way = flat(p);
        Tasks.run(120, age -> {
            Vec3 at = from.add(way.scale(age * 0.15));
            for (int i = 0; i < 24; i++) {
                double a = age * 0.5 + i * 0.8;
                double r = 0.4 + i * 0.12;
                Fx.puff(l, ParticleTypes.CLOUD, at.add(Math.cos(a) * r, i * 0.25, Math.sin(a) * r), 1, 0);
            }
            for (Mob m : Fx.nearby(l, at, 4)) {
                Vec3 in = at.subtract(m.position()).normalize();
                push(m, new Vec3(in.x * 0.3 - in.z * 0.5, 0.25, in.z * 0.3 + in.x * 0.5));
            }
            return true;
        }, () -> {});
    }),
    ORBITAL_LENS((p, l) -> {
        Vec3 at = spot(p, 48);
        Tasks.run(60, age -> {
            if (age < 30) ringAt(l, Fx.AMBER, at.add(0, 0.2, 0), 4 - age * 0.12, age);
            else {
                Fx.line(l, ParticleTypes.END_ROD, at, at.add(0, 22, 0));
                sphere(l, ParticleTypes.FLAME, at, 1.5, 16, age);
                if (age % 5 == 0) blast(p, at, 4, 10, 0.3);
            }
            return true;
        }, () -> {});
    }),
    STAR_RAIN((p, l) -> {
        Vec3 at = spot(p, 32);
        Tasks.run(60, age -> {
            if (age % 4 == 0) {
                Vec3 hit = at.add(l.random.nextDouble() * 10 - 5, 0, l.random.nextDouble() * 10 - 5);
                Fx.line(l, ParticleTypes.END_ROD, hit.add(4, 12, 4), hit);
                Fx.puff(l, ParticleTypes.EXPLOSION, hit, 1, 0);
                blast(p, hit, 2.5, 8, 0.6);
            }
            return true;
        }, () -> {});
    }),
    DRAGON_HORN((p, l) -> {
        sound(p, SoundEvents.ENDER_DRAGON_GROWL, 1.2F);
        Vec3 look = p.getLookAngle();
        for (int i = 2; i < 14; i += 3) ringAt(l, ParticleTypes.CLOUD, p.getEyePosition().add(look.scale(i)), i * 0.25, i);
        for (Mob m : Fx.nearby(l, p.position(), 14)) {
            if (m.position().subtract(p.position()).normalize().dot(look) > 0.7) {
                hurt(p, m, 4);
                push(m, look.scale(2.2).add(0, 0.6, 0));
            }
        }
    }),
    MAGNET_FIST((p, l) -> {
        for (Entity e : l.getEntities(p, box(p.position(), 24), x -> x instanceof ItemEntity || x instanceof ExperienceOrb)) {
            Fx.line(l, Fx.TEAL, e.position(), p.position().add(0, 1, 0));
            e.teleportTo(p.getX(), p.getY(), p.getZ());
        }
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F);
    }),
    HARPOON((p, l) -> {
        Mob m = Fx.aim(p, 32);
        if (m == null) return;
        Fx.line(l, ParticleTypes.CRIT, p.getEyePosition(), Fx.middle(m));
        hurt(p, m, 4);
        push(m, p.position().subtract(m.position()).scale(0.18).add(0, 0.4, 0));
        sound(p, SoundEvents.TRIDENT_THROW, 0.8F);
    }),
    ROCKET_FLARE((p, l) -> {
        push(p, p.getLookAngle().scale(0.8).add(0, 1.2, 0));
        Tasks.run(60, age -> {
            p.fallDistance = 0;
            Fx.puff(l, ParticleTypes.FIREWORK, p.position(), 5, 0.1);
            return here(p, l) && (age < 10 || !p.onGround());
        }, () -> {});
        sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F);
    }),
    BLINK_DAGGER((p, l) -> {
        Mob m = Fx.aim(p, 32);
        if (m == null) return;
        Vec3 behind = m.position().subtract(Vec3.directionFromRotation(0, m.getYRot()).scale(1.5));
        if (!l.noCollision(p, p.getBoundingBox().move(behind.subtract(p.position())))) behind = m.position();
        Fx.line(l, ParticleTypes.PORTAL, p.position().add(0, 1, 0), behind.add(0, 1, 0));
        p.teleportTo(behind.x, behind.y, behind.z);
        hurt(p, m, 12);
        sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.5F);
    }),
    DECOY_DOLL((p, l) -> {
        ArmorStand doll = EntityType.ARMOR_STAND.create(l);
        if (doll == null) return;
        doll.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
        doll.setInvulnerable(true);
        doll.addTag("dawnward_decoy");
        l.addFreshEntity(doll);
        Tasks.run(120, age -> {
            if (age % 5 == 0) for (Mob m : Fx.nearby(l, doll.position(), 16)) if (m instanceof Enemy) m.setTarget(doll);
            return doll.isAlive();
        }, () -> {
            Fx.puff(l, ParticleTypes.EXPLOSION_EMITTER, doll.position(), 1, 0);
            blast(p, doll.position(), 6, 12, 1.2);
            doll.discard();
        });
    }),
    JUGGLER_PINS((p, l) -> {
        List<Mob> mobs = Fx.nearby(l, p.position(), 9);
        Tasks.run(80, age -> {
            if (age % 20 == 1) mobs.forEach(m -> {
                push(m, new Vec3(0, 0.9, 0));
                Fx.puff(l, ParticleTypes.NOTE, m.position(), 4, 0.5);
            });
            return true;
        }, () -> {});
    }),
    PRISM_RICOCHET((p, l) -> {
        Vec3 from = p.getEyePosition();
        Vec3 way = p.getLookAngle();
        for (int bounce = 0; bounce < 6; bounce++) {
            BlockHitResult hit = l.clip(new net.minecraft.world.level.ClipContext(from, from.add(way.scale(24)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
            Vec3 to = hit.getLocation();
            Fx.line(l, bounce % 2 == 0 ? Fx.TEAL : Fx.AMBER, from, to);
            for (Mob m : l.getEntitiesOfClass(Mob.class, new AABB(from, to).inflate(1), Fx::usable)) {
                if (m.getBoundingBox().inflate(0.3).clip(from, to).isPresent()) hurt(p, m, 8);
            }
            if (hit.getType() == HitResult.Type.MISS) break;
            Direction.Axis axis = hit.getDirection().getAxis();
            way = new Vec3(axis == Direction.Axis.X ? -way.x : way.x, axis == Direction.Axis.Y ? -way.y : way.y,
                axis == Direction.Axis.Z ? -way.z : way.z);
            from = to.add(way.scale(0.05));
        }
        sound(p, SoundEvents.BEACON_ACTIVATE, 2.0F);
    }),
    TIME_WATCH((p, l) -> {
        List<Mob> mobs = new ArrayList<>(Fx.nearby(l, p.position(), 20));
        mobs.removeIf(m -> !Tasks.hold(m));
        List<Projectile> shots = l.getEntitiesOfClass(Projectile.class, box(p.position(), 20), s -> s.getDeltaMovement().lengthSqr() > 0.05);
        List<Vec3> speeds = shots.stream().map(Entity::getDeltaMovement).toList();
        sound(p, SoundEvents.BELL_BLOCK, 0.5F);
        Tasks.run(100, age -> {
            shots.forEach(s -> { s.setNoGravity(true); push(s, Vec3.ZERO); });
            if (age % 5 == 0) ringAt(l, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 3, age);
            return true;
        }, () -> {
            mobs.forEach(Tasks::release);
            for (int i = 0; i < shots.size(); i++) {
                shots.get(i).setNoGravity(false);
                push(shots.get(i), speeds.get(i));
            }
        });
    }),
    SKY_SLAM((p, l) -> {
        List<Mob> mobs = Fx.nearby(l, p.position(), 10);
        Tasks.run(40, age -> {
            mobs.forEach(m -> {
                push(m, new Vec3(0, age < 30 ? 0.22 : -2.0, 0));
                if (age % 4 == 0) Fx.puff(l, ParticleTypes.REVERSE_PORTAL, m.position(), 3, 0.3);
            });
            return true;
        }, () -> mobs.forEach(m -> {
            crumbs(l, m.position(), Blocks.STONE);
            hurt(p, m, 14);
        }));
    }),
    WRECKING_BALL((p, l) -> Tasks.run(100, age -> {
        double a = age * 0.25;
        double r = Math.min(6, age * 0.2);
        Vec3 at = p.position().add(Math.cos(a) * r, 1, Math.sin(a) * r);
        Fx.line(l, ParticleTypes.SMOKE, p.position().add(0, 1, 0), at);
        sphere(l, ParticleTypes.LARGE_SMOKE, at, 0.6, 14, age);
        for (Mob m : Fx.nearby(l, at, 1.8)) {
            hurt(p, m, 9);
            push(m, at.subtract(p.position()).normalize().scale(1.6).add(0, 0.5, 0));
        }
        return here(p, l);
    }, () -> {})),
    FLAME_WHIP((p, l) -> {
        float yaw = p.getYRot();
        Set<Mob> done = new HashSet<>();
        Tasks.run(10, age -> {
            Vec3 tip = p.getEyePosition().add(Vec3.directionFromRotation(p.getXRot(), yaw - 90 + age * 18).scale(7));
            Fx.line(l, ParticleTypes.FLAME, p.getEyePosition().add(0, -0.4, 0), tip);
            for (Mob m : Fx.nearby(l, p.position(), 7)) {
                Vec3 to = Fx.middle(m).subtract(p.getEyePosition()).normalize();
                if (to.dot(tip.subtract(p.getEyePosition()).normalize()) > 0.92 && done.add(m)) {
                    hurt(p, m, 7);
                    m.setSecondsOnFire(5);
                }
            }
            return here(p, l);
        }, () -> {});
    }),
    VINE_SNARE((p, l) -> {
        Vec3 at = spot(p, 24);
        List<Mob> mobs = new ArrayList<>(Fx.nearby(l, at, 6));
        mobs.removeIf(m -> !Tasks.hold(m));
        Tasks.run(120, age -> {
            if (age % 4 == 0) mobs.forEach(m -> {
                Vec3 base = m.position();
                for (int i = 0; i < 10; i++) Fx.puff(l, ParticleTypes.HAPPY_VILLAGER, base.add(Math.cos(i) * 0.6, i * 0.15, Math.sin(i) * 0.6), 1, 0);
            });
            return true;
        }, () -> mobs.forEach(Tasks::release));
    }),
    TIDAL_HORN((p, l) -> {
        Vec3 from = p.position();
        Vec3 way = flat(p);
        Vec3 side = way.yRot((float) (Math.PI / 2));
        Tasks.run(30, age -> {
            Vec3 mid = from.add(way.scale(age * 0.6));
            for (int x = -4; x <= 4; x++) {
                Fx.puff(l, ParticleTypes.SPLASH, mid.add(side.scale(x)).add(0, 0.8, 0), 14, 0.3);
                Fx.puff(l, ParticleTypes.BUBBLE_POP, mid.add(side.scale(x)).add(0, 1.4, 0), 3, 0.3);
            }
            for (Mob m : Fx.nearby(l, mid, 4)) {
                m.clearFire();
                push(m, way.scale(0.9).add(0, 0.3, 0));
            }
            return true;
        }, () -> {});
    }),
    HIVE_BOMB((p, l) -> {
        Mob target = Fx.aim(p, 24);
        if (target == null) return;
        List<Entity> bees = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Bee bee = summon(EntityType.BEE, p, l, bees);
            if (bee != null) bee.setTarget(target);
        }
        dismissLater(l, bees, 300);
    }),
    GOLEM_WHISTLE((p, l) -> {
        List<Entity> pack = new ArrayList<>();
        IronGolem golem = summon(EntityType.IRON_GOLEM, p, l, pack);
        if (golem != null) golem.setPlayerCreated(true);
        dismissLater(l, pack, 600);
    }),
    WOLF_TOTEM((p, l) -> {
        List<Entity> pack = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Wolf wolf = summon(EntityType.WOLF, p, l, pack);
            if (wolf != null) wolf.tame(p);
        }
        dismissLater(l, pack, 600);
    }),
    BOOM_TUBE((p, l) -> {
        PrimedTnt tnt = new PrimedTnt(l, p.getX(), p.getEyeY(), p.getZ(), p);
        tnt.setDeltaMovement(p.getLookAngle().scale(1.6));
        tnt.setFuse(30);
        l.addFreshEntity(tnt);
        sound(p, SoundEvents.FIRECHARGE_USE, 0.6F);
    }),
    ARROW_STORM((p, l) -> {
        for (int i = 0; i < 14; i++) {
            Arrow arrow = new Arrow(l, p);
            arrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            arrow.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 2.8F, 9);
            l.addFreshEntity(arrow);
        }
        sound(p, SoundEvents.CROSSBOW_SHOOT, 1.0F);
    }),
    FIRE_CANNON((p, l) -> {
        Vec3 d = p.getLookAngle();
        LargeFireball ball = new LargeFireball(l, p, d.x, d.y, d.z, 2);
        ball.setPos(p.getX() + d.x * 2, p.getEyeY() + d.y * 2, p.getZ() + d.z * 2);
        l.addFreshEntity(ball);
        sound(p, SoundEvents.BLAZE_SHOOT, 0.7F);
    }),
    SKULL_FLUTE((p, l) -> {
        for (int i = -1; i <= 1; i++) {
            Vec3 d = p.getLookAngle().yRot(i * 0.2F);
            WitherSkull skull = new WitherSkull(l, p, d.x, d.y, d.z);
            skull.setPos(p.getX() + d.x, p.getEyeY() + d.y, p.getZ() + d.z);
            l.addFreshEntity(skull);
        }
        sound(p, SoundEvents.WITHER_SHOOT, 1.0F);
    }),
    BREATH_FLASK((p, l) -> {
        Vec3 d = p.getLookAngle();
        DragonFireball ball = new DragonFireball(l, p, d.x, d.y, d.z);
        ball.setPos(p.getX() + d.x * 2, p.getEyeY() + d.y * 2, p.getZ() + d.z * 2);
        l.addFreshEntity(ball);
    }),
    SHULKER_REMOTE((p, l) -> {
        Mob m = Fx.aim(p, 32);
        if (m == null) return;
        for (Direction.Axis axis : Direction.Axis.values()) l.addFreshEntity(new ShulkerBullet(l, p, m, axis));
        sound(p, SoundEvents.SHULKER_SHOOT, 1.0F);
    }),
    FANG_GLOVE((p, l) -> {
        Vec3 way = flat(p);
        for (int i = 1; i <= 14; i++) {
            Vec3 at = p.position().add(way.scale(i * 1.2));
            l.addFreshEntity(new EvokerFangs(l, at.x, at.y, at.z, (float) Math.atan2(way.z, way.x), i, p));
        }
    }),
    DRILL_SPEAR((p, l) -> {
        Direction d = p.getDirection();
        for (int i = 1; i <= 10; i++) {
            BlockPos mid = p.blockPosition().relative(d, i);
            for (int side = -1; side <= 1; side++) {
                for (int y = 0; y <= 2; y++) mine(p, l, mid.relative(d.getClockWise(), side).above(y));
            }
        }
        sound(p, SoundEvents.GRINDSTONE_USE, 0.7F);
    }),
    CRATER_ORB((p, l) -> {
        BlockPos c = BlockPos.containing(spot(p, 24));
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-3, -3, -3), c.offset(3, 3, 3))) {
            if (pos.distSqr(c) <= 10) mine(p, l, pos);
        }
        Fx.puff(l, ParticleTypes.EXPLOSION_EMITTER, Vec3.atCenterOf(c), 1, 0);
    }),
    LUMBER_HALO((p, l) -> {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-6, -1, -6), c.offset(6, 16, 6))) {
            if (l.getBlockState(pos).is(BlockTags.LOGS)) mine(p, l, pos);
        }
        for (int i = 0; i < 4; i++) ringAt(l, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, i, 0), 6, i);
    }),
    HARVEST_SCYTHE((p, l) -> {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-5, -1, -5), c.offset(5, 1, 5))) {
            BlockState state = l.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && l.mayInteract(p, pos)) {
                net.minecraft.world.level.block.Block.dropResources(state, l, pos);
                l.setBlock(pos, crop.getStateForAge(0), 3);
            }
        }
        ringAt(l, ParticleTypes.SWEEP_ATTACK, p.position().add(0, 0.5, 0), 4, 0);
    }),
    GLASS_DOME((p, l) -> {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-4, 0, -4), c.offset(4, 4, 4))) {
            double d = Math.sqrt(pos.distSqr(c));
            if (d >= 3.5 && d < 4.5) TempBlocks.place(p, pos, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(), 300);
        }
        sound(p, SoundEvents.BEACON_ACTIVATE, 1.2F);
    }),
    FLUID_SPONGE((p, l) -> {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-6, -4, -6), c.offset(6, 4, 6))) {
            BlockState state = l.getBlockState(pos);
            if ((state.is(Blocks.WATER) || state.is(Blocks.LAVA)) && l.mayInteract(p, pos)) {
                l.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                if (l.random.nextInt(8) == 0) Fx.puff(l, ParticleTypes.CLOUD, Vec3.atCenterOf(pos), 2, 0.2);
            }
        }
        sound(p, SoundEvents.BUCKET_FILL, 0.6F);
    }),
    CLOUD_UMBRELLA((p, l) -> {
        BlockPos c = BlockPos.containing(p.getEyePosition().add(p.getLookAngle().scale(6)));
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-2, 0, -2), c.offset(2, 0, 2))) {
            TempBlocks.place(p, pos, Blocks.WHITE_STAINED_GLASS.defaultBlockState(), 240);
        }
        Fx.puff(l, ParticleTypes.CLOUD, Vec3.atCenterOf(c), 60, 1.2);
    }),
    WEB_SHOOTER((p, l) -> {
        Vec3 at = spot(p, 24);
        BlockPos c = BlockPos.containing(at);
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-1, 0, -1), c.offset(1, 1, 1))) {
            TempBlocks.place(p, pos, Blocks.COBWEB.defaultBlockState(), 160);
        }
        Fx.line(l, ParticleTypes.ITEM_SNOWBALL, p.getEyePosition(), at);
    }),
    MIRROR_WARD((p, l) -> Tasks.run(160, age -> {
        for (Projectile s : l.getEntitiesOfClass(Projectile.class, box(p.position(), 4), x -> x.getOwner() != p)) {
            Vec3 away = s.position().subtract(p.getEyePosition()).normalize();
            s.setOwner(p);
            push(s, away.scale(1.5));
        }
        for (int i = 0; i < 3; i++) ringAt(l, Fx.TEAL, p.position().add(0, 0.3 + i * 0.7, 0), 2, age + i);
        return here(p, l);
    }, () -> {})),
    SKY_HAMMER((p, l) -> {
        Vec3 at = spot(p, 32);
        Tasks.run(24, age -> {
            Vec3 head = at.add(0, Math.max(0.5, 16 - age * 0.8), 0);
            sphere(l, Fx.AMBER, head, 1.6, 50, 0);
            Fx.line(l, ParticleTypes.END_ROD, head, head.add(0, 4, 0));
            return true;
        }, () -> {
            Fx.puff(l, ParticleTypes.EXPLOSION_EMITTER, at, 1, 0);
            sound(p, SoundEvents.ANVIL_LAND, 0.5F);
            blast(p, at, 6, 18, 1.2);
        });
    });

    private final BiConsumer<ServerPlayer, ServerLevel> action;

    Arsenal(BiConsumer<ServerPlayer, ServerLevel> action) {
        this.action = action;
    }

    void use(ServerPlayer player) {
        action.accept(player, player.serverLevel());
    }

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    static boolean here(ServerPlayer p, ServerLevel l) {
        return p.isAlive() && !p.isRemoved() && p.serverLevel() == l;
    }

    static Vec3 flat(ServerPlayer p) {
        return Vec3.directionFromRotation(0, p.getYRot());
    }

    static Vec3 spot(ServerPlayer p, double range) {
        return p.pick(range, 0, false).getLocation();
    }

    static AABB box(Vec3 at, double radius) {
        return new AABB(at, at).inflate(radius);
    }

    static void push(Entity e, Vec3 velocity) {
        e.setDeltaMovement(velocity);
        e.hurtMarked = true;
    }

    static void hurt(ServerPlayer p, LivingEntity target, float amount) {
        target.hurt(p.damageSources().indirectMagic(p, p), amount);
    }

    static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent sound, float pitch) {
        Fx.sound(p, sound, pitch);
    }

    /** Hurts and throws every mob around a point. Your own summoned helpers are spared. */
    static void blast(ServerPlayer p, Vec3 at, double radius, float damage, double force) {
        for (Mob m : Fx.nearby(p.serverLevel(), at, radius)) {
            if (m.getTags().contains("dawnward_summon")) continue;
            hurt(p, m, damage);
            push(m, m.position().subtract(at).normalize().scale(force).add(0, force * 0.4, 0));
        }
    }

    static void ringAt(ServerLevel l, ParticleOptions type, Vec3 centre, double radius, int turn) {
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * 2 * i / 16 + turn * 0.3;
            Fx.puff(l, type, centre.add(Math.cos(a) * radius, 0, Math.sin(a) * radius), 1, 0);
        }
    }

    static void sphere(ServerLevel l, ParticleOptions type, Vec3 centre, double radius, int points, int turn) {
        for (int i = 0; i < points; i++) {
            double y = 1 - 2 * (i + 0.5) / points;
            double r = Math.sqrt(1 - y * y);
            double a = i * 2.39996 + turn * 0.25;
            Fx.puff(l, type, centre.add(Math.cos(a) * r * radius, y * radius, Math.sin(a) * r * radius), 1, 0);
        }
    }

    private static void crumbs(ServerLevel l, Vec3 at, net.minecraft.world.level.block.Block block) {
        Fx.puff(l, new BlockParticleOption(ParticleTypes.BLOCK, block.defaultBlockState()), at, 25, 0.5);
    }

    private static void bolt(ServerPlayer p, ServerLevel l, Vec3 at, float damage) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(l);
        if (bolt == null) return;
        bolt.moveTo(at);
        bolt.setVisualOnly(true);
        l.addFreshEntity(bolt);
        blast(p, at, 3, damage, 0.4);
    }

    /** Breaks a block with its normal drops. Skips bedrock, containers and temporary blocks. */
    private static void mine(ServerPlayer p, ServerLevel l, BlockPos pos) {
        BlockState state = l.getBlockState(pos);
        if (state.isAir() || state.getDestroySpeed(l, pos) < 0 || state.hasBlockEntity()
                || !p.mayBuild() || !l.mayInteract(p, pos) || TempBlocks.isTemporary(l, pos)) return;
        l.destroyBlock(pos.immutable(), true, p);
    }

    private static <T extends Mob> T summon(EntityType<T> type, ServerPlayer p, ServerLevel l, List<Entity> group) {
        T mob = type.create(l);
        if (mob == null) return null;
        mob.moveTo(p.getX() + l.random.nextDouble() * 3 - 1.5, p.getY() + 0.5, p.getZ() + l.random.nextDouble() * 3 - 1.5);
        mob.addTag("dawnward_summon");
        l.addFreshEntity(mob);
        group.add(mob);
        Fx.puff(l, ParticleTypes.POOF, mob.position(), 20, 0.5);
        return mob;
    }

    private static void dismissLater(ServerLevel l, List<Entity> group, int ticks) {
        Tasks.run(ticks, age -> true, () -> group.forEach(e -> {
            Fx.puff(l, ParticleTypes.POOF, e.position(), 20, 0.5);
            e.discard();
        }));
    }
}
