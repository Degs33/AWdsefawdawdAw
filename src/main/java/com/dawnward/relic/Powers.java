package com.dawnward.relic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What each relic does. Each method returns its cooldown in ticks (0 for none). */
final class Powers {
    static final Map<UUID, Float> DEBT = new HashMap<>();
    static final Map<Mob, Float> PHOTOS = new HashMap<>();
    static final Map<Mob, Mob> TETHERS = new HashMap<>();
    private static final Map<UUID, Mob> FIRST_END = new HashMap<>();
    private static final Map<UUID, List<Projectile>> ORCHESTRA = new HashMap<>();
    private static final Map<UUID, long[]> BEATS = new HashMap<>();

    static void clear() {
        DEBT.clear();
        PHOTOS.clear();
        TETHERS.clear();
        FIRST_END.clear();
        ORCHESTRA.clear();
        BEATS.clear();
    }

    static int use(Relic relic, ServerPlayer p, ItemStack stack) {
        return switch (relic) {
            case GRUDGE_BOTTLE -> grudge(p, stack);
            case IOU_CONTRACT -> iou(p);
            case BALANCE_SCALES -> scales(p);
            case TETHER_SPOOL -> tether(p);
            case MARIONETTE_CROSS -> marionette(p);
            case YESTERDAY_STAKE -> stake(p);
            case AFTERIMAGE_REEL -> afterimage(p);
            case CONDUCTOR_BATON -> baton(p);
            case STILL_CAMERA -> camera(p);
            case SHADOW_STAPLER -> stapler(p);
            case RUMOR_QUILL -> rumor(p);
            case ECHO_SHELL -> echo(p);
            case TRAIT_MASK -> mask(p);
            case HEX_SPOON -> spoon(p);
            case PICKPOCKET_LINE -> pickpocket(p);
            case FALL_JAR -> fallJar(p, stack);
            case LEVEL_LINE -> levelLine(p);
            case BRIDGE_LOOM -> loom(p);
            case LADDER_SPOOL -> ladder(p);
            case CINDER_GLOVE -> cinder(p);
            case HOLLOW_KNOCKER -> knocker(p);
            case WEATHER_JAR -> weather(p, stack);
            case HOMECOMING_KNOT -> knot(p, stack);
            case CHAOS_DIE -> die(p);
            case BEAT_METRONOME -> metronome(p);
        };
    }

    private static boolean here(ServerPlayer p, ServerLevel level) {
        return p.isAlive() && !p.isRemoved() && p.serverLevel() == level;
    }

    private static void hurt(ServerPlayer p, Entity target, float amount) {
        target.hurt(p.damageSources().indirectMagic(p, p), amount);
    }

    private static void launch(ServerPlayer p, Vec3 velocity) {
        p.setDeltaMovement(velocity);
        p.hurtMarked = true;
    }

    private static int grudge(ServerPlayer p, ItemStack stack) {
        float stored = stack.getOrCreateTag().getFloat("grudge");
        if (stored <= 0) {
            Fx.say(p, "No grudge yet. Carry it while you get hurt.");
            return 0;
        }
        Mob target = Fx.aim(p, 24);
        if (target == null) return 0;
        stack.getOrCreateTag().putFloat("grudge", 0);
        Fx.line(p.serverLevel(), Fx.AMBER, p.getEyePosition(), Fx.middle(target));
        hurt(p, target, stored);
        Fx.sound(p, SoundEvents.GLASS_BREAK, 0.6F);
        return 40;
    }

    private static int iou(ServerPlayer p) {
        UUID id = p.getUUID();
        ServerLevel level = p.serverLevel();
        if (DEBT.containsKey(id)) return 0;
        DEBT.put(id, 0F);
        Fx.say(p, "Signed. Kill something within 10 seconds to cancel your debt.");
        Fx.sound(p, SoundEvents.BOOK_PAGE_TURN, 0.8F);
        Tasks.run(200, age -> {
            if (age % 5 == 0) Fx.ring(level, Fx.AMBER, p.position(), 0.8);
            return DEBT.containsKey(id) && here(p, level);
        }, () -> {
            Float owed = DEBT.remove(id);
            if (owed != null && owed > 0 && p.isAlive()) {
                Fx.say(p, "Your debt is due");
                p.hurt(p.damageSources().magic(), owed);
            }
        });
        return 600;
    }

    private static int scales(ServerPlayer p) {
        Mob target = Fx.aim(p, 16);
        if (target == null) return 0;
        float mine = p.getHealth() / p.getMaxHealth();
        float theirs = target.getHealth() / target.getMaxHealth();
        p.setHealth(Math.max(1, theirs * p.getMaxHealth()));
        target.setHealth(Math.max(1, mine * target.getMaxHealth()));
        Fx.line(p.serverLevel(), Fx.TEAL, p.getEyePosition(), Fx.middle(target));
        Fx.sound(p, SoundEvents.BEACON_ACTIVATE, 1.6F);
        return 1200;
    }

    private static int tether(ServerPlayer p) {
        Mob target = Fx.aim(p, 24);
        if (target == null) return 0;
        Mob first = FIRST_END.remove(p.getUUID());
        if (first == null || !first.isAlive() || first == target || first.level() != target.level()) {
            FIRST_END.put(p.getUUID(), target);
            Fx.say(p, "Tied one end. Pick a second creature.");
            return 0;
        }
        if (TETHERS.containsKey(first) || TETHERS.containsKey(target)) return 0;
        TETHERS.put(first, target);
        TETHERS.put(target, first);
        ServerLevel level = p.serverLevel();
        Tasks.run(300, age -> {
            if (!first.isAlive() || !target.isAlive()) return false;
            Vec3 gap = target.position().subtract(first.position());
            if (gap.length() > 3) {
                Vec3 pull = gap.normalize().scale(0.08);
                first.setDeltaMovement(first.getDeltaMovement().add(pull));
                target.setDeltaMovement(target.getDeltaMovement().subtract(pull));
            }
            if (age % 3 == 0) Fx.line(level, Fx.AMBER, Fx.middle(first), Fx.middle(target));
            return true;
        }, () -> {
            TETHERS.remove(first);
            TETHERS.remove(target);
        });
        Fx.sound(p, SoundEvents.LEASH_KNOT_PLACE, 1.0F);
        return 200;
    }

    private static int marionette(ServerPlayer p) {
        Mob target = Fx.aim(p, 16);
        if (target == null || !Tasks.hold(target)) return 0;
        ServerLevel level = p.serverLevel();
        Vec3[] last = {p.position()};
        Fx.say(p, "It copies your steps");
        Tasks.run(200, age -> {
            if (!here(p, level) || !target.isAlive()) return false;
            Vec3 step = p.position().subtract(last[0]);
            last[0] = p.position();
            if (step.lengthSqr() > 4) step = Vec3.ZERO;
            double fall = step.y > 0.01 ? step.y : -0.4;
            target.move(MoverType.SELF, new Vec3(step.x, fall, step.z));
            target.setYRot(p.getYRot());
            target.setYHeadRot(p.getYRot());
            if (age % 4 == 0) Fx.line(level, Fx.TEAL, Fx.middle(p), Fx.middle(target));
            return true;
        }, () -> Tasks.release(target));
        return 400;
    }

    private static int stake(ServerPlayer p) {
        Mob target = Fx.aim(p, 24);
        if (target == null) return 0;
        ServerLevel level = p.serverLevel();
        Vec3 spot = target.position();
        float health = target.getHealth();
        Tasks.run(160, age -> {
            if (age % 5 == 0) Fx.ring(level, Fx.AMBER, spot, 0.7);
            return target.isAlive();
        }, () -> {
            if (!target.isAlive() || target.level() != level) return;
            Fx.line(level, Fx.TEAL, Fx.middle(target), spot.add(0, 1, 0));
            target.teleportTo(spot.x, spot.y, spot.z);
            float lost = health - target.getHealth();
            if (lost > 0) hurt(p, target, lost * 0.5F);
        });
        Fx.say(p, "In 8 seconds it returns here and relives half its pain");
        return 240;
    }

    private static int afterimage(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Vec3> path = new ArrayList<>();
        Fx.say(p, "Recording: walk the route your echo should strike");
        Tasks.run(100, age -> {
            path.add(p.position().add(0, 1, 0));
            if (age % 4 == 0) Fx.puff(level, Fx.TEAL, p.position(), 2, 0.1);
            return here(p, level);
        }, () -> {
            if (!here(p, level) || path.isEmpty()) return;
            Tasks.run(path.size(), age -> {
                Vec3 at = path.get(Math.min(age - 1, path.size() - 1));
                Fx.puff(level, Fx.AMBER, at, 20, 0.3);
                for (Mob mob : Fx.nearby(level, at, 1.2)) hurt(p, mob, 6);
                return here(p, level);
            }, () -> {});
        });
        return 300;
    }

    private static int baton(ServerPlayer p) {
        UUID id = p.getUUID();
        ServerLevel level = p.serverLevel();
        List<Projectile> held = ORCHESTRA.remove(id);
        if (held != null) {
            Vec3 look = p.getLookAngle();
            for (Projectile shot : held) {
                if (!shot.isAlive()) continue;
                shot.setOwner(p);
                shot.setNoGravity(false);
                shot.setDeltaMovement(look.scale(2.2));
                shot.hurtMarked = true;
            }
            Fx.sound(p, SoundEvents.TRIDENT_THROW, 1.4F);
            return 100;
        }
        List<Projectile> caught = level.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(12),
            shot -> shot.getDeltaMovement().lengthSqr() > 0.05);
        if (caught.isEmpty()) {
            Fx.say(p, "Nothing flying nearby");
            return 0;
        }
        ORCHESTRA.put(id, caught);
        caught.forEach(shot -> shot.setNoGravity(true));
        Fx.say(p, "Held. Aim and use again to send them.");
        Tasks.run(160, age -> {
            if (ORCHESTRA.get(id) != caught || !here(p, level)) return false;
            for (Projectile shot : caught) {
                if (!shot.isAlive()) continue;
                shot.setDeltaMovement(Vec3.ZERO);
                shot.hurtMarked = true;
                if (age % 4 == 0) Fx.puff(level, Fx.TEAL, shot.position(), 2, 0.1);
            }
            return true;
        }, () -> {
            if (ORCHESTRA.remove(id, caught)) caught.forEach(shot -> shot.setNoGravity(false));
        });
        return 10;
    }

    private static int camera(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        List<Mob> framed = new ArrayList<>();
        for (Mob mob : Fx.nearby(level, p.position(), 16)) {
            boolean inView = Fx.middle(mob).subtract(p.getEyePosition()).normalize().dot(look) > 0.75;
            if (inView && p.hasLineOfSight(mob) && Tasks.hold(mob)) {
                framed.add(mob);
                PHOTOS.put(mob, 0F);
            }
        }
        Fx.puff(level, ParticleTypes.FLASH, p.getEyePosition().add(look), 1, 0);
        Fx.sound(p, SoundEvents.SPYGLASS_USE, 1.8F);
        if (framed.isEmpty()) return 40;
        Tasks.run(80, age -> {
            if (age % 10 == 0) framed.forEach(mob -> Fx.ring(level, ParticleTypes.END_ROD, mob.position(), 0.8));
            return true;
        }, () -> framed.forEach(mob -> {
            Float saved = PHOTOS.remove(mob);
            Tasks.release(mob);
            if (saved != null && saved > 0 && mob.isAlive()) hurt(p, mob, saved);
        }));
        return 300;
    }

    private static int stapler(ServerPlayer p) {
        Mob target = Fx.aim(p, 24);
        if (target == null) return 0;
        ServerLevel level = p.serverLevel();
        Vec3 pin = target.position();
        Tasks.run(300, age -> {
            Vec3 off = new Vec3(target.getX() - pin.x, 0, target.getZ() - pin.z);
            if (off.length() > 2) {
                Vec3 edge = off.normalize().scale(2);
                target.teleportTo(pin.x + edge.x, target.getY(), pin.z + edge.z);
            }
            if (age % 5 == 0) Fx.ring(level, Fx.TEAL, pin, 2);
            return target.isAlive();
        }, () -> {});
        Fx.sound(p, SoundEvents.ANVIL_PLACE, 1.8F);
        return 160;
    }

    private static int rumor(ServerPlayer p) {
        Mob victim = Fx.aim(p, 32);
        if (victim == null) return 0;
        ServerLevel level = p.serverLevel();
        Tasks.run(200, age -> {
            if (age % 10 == 1) {
                for (Mob mob : Fx.nearby(level, victim.position(), 16)) {
                    if (mob != victim && mob instanceof Enemy) mob.setTarget(victim);
                }
                Fx.puff(level, ParticleTypes.ANGRY_VILLAGER, victim.position().add(0, victim.getBbHeight(), 0), 3, 0.3);
            }
            return victim.isAlive();
        }, () -> {});
        Fx.say(p, "A nasty rumor spreads");
        return 300;
    }

    private static int echo(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        HitResult hit = p.pick(32, 0, false);
        if (hit.getType() == HitResult.Type.MISS) return 0;
        Vec3 spot = hit.getLocation();
        Tasks.run(140, age -> {
            if (age % 10 == 1) {
                for (Mob mob : Fx.nearby(level, spot, 20)) {
                    mob.setTarget(null);
                    mob.getNavigation().moveTo(spot.x, spot.y, spot.z, 1.2);
                }
                Fx.puff(level, ParticleTypes.NOTE, spot.add(0, 1, 0), 4, 0.4);
                level.playSound(null, BlockPos.containing(spot), SoundEvents.NOTE_BLOCK_BELL.value(),
                    net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.6F);
            }
            return true;
        }, () -> {});
        return 240;
    }

    private static void give(ServerPlayer p, MobEffect effect) {
        p.addEffect(new MobEffectInstance(effect, 1200, 1));
    }

    private static int mask(ServerPlayer p) {
        Mob mob = Fx.aim(p, 12);
        if (mob == null) return 0;
        if (mob instanceof Chicken) give(p, MobEffects.SLOW_FALLING);
        else if (mob instanceof Rabbit || mob instanceof Slime || mob instanceof Spider) give(p, MobEffects.JUMP);
        else if (mob instanceof AbstractHorse || mob instanceof Wolf) give(p, MobEffects.MOVEMENT_SPEED);
        else if (mob instanceof IronGolem) {
            give(p, MobEffects.DAMAGE_BOOST);
            give(p, MobEffects.DAMAGE_RESISTANCE);
        } else if (mob.getMobType() == MobType.WATER) {
            give(p, MobEffects.WATER_BREATHING);
            give(p, MobEffects.DOLPHINS_GRACE);
        } else if (mob.fireImmune()) give(p, MobEffects.FIRE_RESISTANCE);
        else if (mob.getMobType() == MobType.UNDEAD) give(p, MobEffects.NIGHT_VISION);
        else give(p, MobEffects.REGENERATION);
        Fx.line(p.serverLevel(), Fx.TEAL, Fx.middle(mob), p.getEyePosition());
        Fx.sound(p, SoundEvents.ILLUSIONER_MIRROR_MOVE, 1.0F);
        return 600;
    }

    private static int spoon(ServerPlayer p) {
        if (p.getActiveEffects().isEmpty()) {
            Fx.say(p, "You have no effects to serve");
            return 0;
        }
        Mob target = Fx.aim(p, 16);
        if (target == null) return 0;
        for (MobEffectInstance effect : new ArrayList<>(p.getActiveEffects())) {
            target.addEffect(new MobEffectInstance(effect));
            p.removeEffect(effect.getEffect());
        }
        Fx.line(p.serverLevel(), ParticleTypes.WITCH, p.getEyePosition(), Fx.middle(target));
        Fx.sound(p, SoundEvents.GENERIC_DRINK, 0.7F);
        return 100;
    }

    private static int pickpocket(ServerPlayer p) {
        Mob target = Fx.aim(p, 20);
        if (target == null) return 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack loot = target.getItemBySlot(slot);
            if (loot.isEmpty()) continue;
            target.setItemSlot(slot, ItemStack.EMPTY);
            p.spawnAtLocation(loot);
            Fx.line(p.serverLevel(), Fx.AMBER, Fx.middle(target), p.getEyePosition());
            Fx.sound(p, SoundEvents.FISHING_BOBBER_RETRIEVE, 1.2F);
            return 100;
        }
        Fx.say(p, "Its pockets are empty");
        return 20;
    }

    private static int fallJar(ServerPlayer p, ItemStack stack) {
        float stored = stack.getOrCreateTag().getFloat("fall");
        if (stored <= 0) {
            Fx.say(p, "Empty. Carry it and take a fall to fill it.");
            return 0;
        }
        stack.getOrCreateTag().putFloat("fall", 0);
        launch(p, p.getLookAngle().scale(Math.min(4.0, 0.6 + stored * 0.1)));
        Fx.puff(p.serverLevel(), ParticleTypes.CLOUD, p.position(), 30, 0.4);
        Fx.sound(p, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.8F);
        return 20;
    }

    private static int levelLine(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        int floor = p.blockPosition().getY() - 1;
        Fx.say(p, "Your height is locked for 8 seconds. Sneak to let go.");
        Tasks.run(160, age -> {
            if (!here(p, level) || p.isShiftKeyDown()) return false;
            BlockPos feet = new BlockPos(p.getBlockX(), floor, p.getBlockZ());
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    TempBlocks.place(p, feet.offset(x, 0, z), Blocks.BARRIER.defaultBlockState(), 20);
                }
            }
            if (age % 3 == 0) Fx.ring(level, Fx.TEAL, new Vec3(p.getX(), floor + 1, p.getZ()), 1.2);
            return true;
        }, () -> {});
        return 400;
    }

    private static int loom(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 start = p.position().add(0, -0.5, 0);
        Vec3 way = p.getLookAngle();
        Tasks.run(48, age -> {
            BlockPos pos = BlockPos.containing(start.add(way.scale(age * 0.6)));
            if (TempBlocks.place(p, pos, Blocks.ORANGE_STAINED_GLASS.defaultBlockState(), 300)) {
                Fx.puff(level, Fx.AMBER, Vec3.atCenterOf(pos), 4, 0.3);
            }
            return here(p, level);
        }, () -> {});
        Fx.sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F);
        return 200;
    }

    private static int ladder(ServerPlayer p) {
        if (!(p.pick(6, 0, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS
                || hit.getDirection().getAxis() == Direction.Axis.Y) {
            Fx.say(p, "Aim at the side of a wall");
            return 0;
        }
        BlockState rung = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, hit.getDirection());
        BlockPos base = hit.getBlockPos().relative(hit.getDirection());
        int placed = 0;
        while (placed < 24 && TempBlocks.place(p, base.above(placed), rung, 400)) placed++;
        if (placed == 0) return 0;
        Fx.sound(p, SoundEvents.LADDER_PLACE, 0.8F);
        return 100;
    }

    private static int cinder(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!(p.pick(6, 0, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return 0;
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!p.mayBuild() || !level.mayInteract(p, pos) || state.hasBlockEntity()) return 0;
        SimpleContainer input = new SimpleContainer(new ItemStack(state.getBlock()));
        SmeltingRecipe recipe = level.getRecipeManager()
            .getRecipeFor(RecipeType.SMELTING, input, level).orElse(null);
        if (recipe == null) {
            Fx.say(p, "That block cannot be smelted");
            return 0;
        }
        ItemStack result = recipe.getResultItem(level.registryAccess()).copy();
        if (result.getItem() instanceof BlockItem block) {
            level.setBlock(pos, block.getBlock().defaultBlockState(), 3);
        } else {
            level.removeBlock(pos, false);
            net.minecraft.world.level.block.Block.popResource(level, pos, result);
        }
        Fx.puff(level, ParticleTypes.FLAME, Vec3.atCenterOf(pos), 20, 0.5);
        Fx.sound(p, SoundEvents.FIRECHARGE_USE, 1.3F);
        return 8;
    }

    private static int knocker(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        if (!(p.pick(6, 0, false) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return 0;
        Direction inward = hit.getDirection().getOpposite();
        Fx.sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.7F);
        for (int depth = 1; depth <= 24; depth++) {
            BlockPos pos = hit.getBlockPos().relative(inward, depth);
            BlockState state = level.getBlockState(pos);
            String found = state.getFluidState().is(net.minecraft.tags.FluidTags.LAVA) ? "Lava"
                : state.getFluidState().is(net.minecraft.tags.FluidTags.WATER) ? "Water"
                : state.isAir() ? "A hollow space" : null;
            if (found != null) {
                Fx.say(p, found + " " + depth + " blocks deep");
                return 20;
            }
        }
        Fx.say(p, "Solid for at least 24 blocks");
        return 20;
    }

    private static int weather(ServerPlayer p, ItemStack stack) {
        ServerLevel level = p.serverLevel();
        if (!level.dimensionType().hasSkyLight()) return 0;
        CompoundTag tag = stack.getOrCreateTag();
        int stored = tag.getInt("sky");
        if (stored > 0) {
            level.setWeatherParameters(0, 6000, true, stored == 2);
            tag.putInt("sky", 0);
            Fx.say(p, stored == 2 ? "You uncork a thunderstorm" : "You uncork the rain");
        } else if (level.isRaining()) {
            tag.putInt("sky", level.isThundering() ? 2 : 1);
            level.setWeatherParameters(6000, 0, false, false);
            Fx.say(p, "Weather bottled");
        } else {
            Fx.say(p, "Use it during rain or a storm");
            return 0;
        }
        Fx.sound(p, SoundEvents.BOTTLE_FILL_DRAGONBREATH, 1.0F);
        return 200;
    }

    private static int knot(ServerPlayer p, ItemStack stack) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putDouble("x", p.getX());
        tag.putDouble("y", p.getY());
        tag.putDouble("z", p.getZ());
        tag.putString("dim", p.level().dimension().location().toString());
        Fx.say(p, "Knot tied here. A killing blow will pull you back.");
        Fx.ring(p.serverLevel(), Fx.AMBER, p.position(), 1);
        return 20;
    }

    private static int die(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        List<Entity> pieces = new ArrayList<>(Fx.nearby(level, p.position(), 10));
        if (pieces.isEmpty()) return 0;
        pieces.add(p);
        Collections.shuffle(pieces);
        List<Vec3> spots = pieces.stream().map(Entity::position).toList();
        for (int i = 0; i < pieces.size(); i++) {
            Entity piece = pieces.get(i);
            Vec3 to = spots.get((i + 1) % spots.size());
            Fx.puff(level, ParticleTypes.PORTAL, Fx.middle(piece), 20, 0.3);
            piece.teleportTo(to.x, to.y, to.z);
            if (piece instanceof Mob mob) mob.setTarget(null);
        }
        Fx.sound(p, SoundEvents.ENDERMAN_TELEPORT, 1.2F);
        return 160;
    }

    private static int metronome(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        long[] beat = BEATS.computeIfAbsent(p.getUUID(), id -> new long[] {-100, 0});
        long gap = now - beat[0];
        beat[1] = gap >= 16 && gap <= 24 ? Math.min(8, beat[1] + 1) : 0;
        beat[0] = now;
        int combo = (int) beat[1];
        Fx.sound(p, SoundEvents.NOTE_BLOCK_HAT.value(), 0.8F + combo * 0.15F);
        if (combo == 0) {
            Fx.say(p, "Click once per second");
            return 0;
        }
        double radius = 2 + combo * 0.6;
        Fx.say(p, "Combo x" + combo);
        Fx.ring(level, combo == 8 ? Fx.AMBER : Fx.TEAL, p.position(), radius);
        for (Mob mob : Fx.nearby(level, p.position(), radius)) {
            if (mob instanceof Enemy) hurt(p, mob, combo);
        }
        return 0;
    }
}
