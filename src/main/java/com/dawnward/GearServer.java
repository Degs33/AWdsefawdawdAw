package com.dawnward;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

/** Armor set powers, sword and tool abilities, and the server side of the gizmos. */
public final class GearServer {
    private static final class Gates {
        ServerLevel level;
        Vec3 a, b;
    }

    private static final Map<UUID, Gates> GATES = new HashMap<>();
    private static final Map<UUID, Integer> GATE_WAIT = new HashMap<>();
    private static final Set<UUID> HOVERING = new HashSet<>();

    public static Mat fullSet(LivingEntity e) {
        Mat found = null;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (!(e.getItemBySlot(slot).getItem() instanceof ArmorItem armor)
                    || !(armor.getMaterial() instanceof Mat mat) || (found != null && found != mat)) return null;
            found = mat;
        }
        return found;
    }

    private static List<LivingEntity> enemies(ServerPlayer p, double range) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range),
                e -> e instanceof Enemy && e.isAlive());
    }

    private static void burst(ServerLevel level, Vec3 at, int count) {
        level.sendParticles(Dawnward.MOTE.get(), at.x, at.y, at.z, count, 0.5, 0.5, 0.5, 0.1);
    }

    private static void knock(LivingEntity e, Vec3 from, double strength) {
        e.knockback(strength, from.x - e.getX(), from.z - e.getZ());
        e.hurtMarked = true;
    }

    private static void fireOrb(ServerPlayer p, Mat mat, Vec3 direction) {
        MatOrb orb = new MatOrb(p, p.level());
        orb.setItem(new ItemStack(Content.ORBS.get(mat.ordinal()).get()));
        orb.shoot(direction.x, direction.y, direction.z, 1.2F, 0);
        p.level().addFreshEntity(orb);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_PEARL_THROW,
                SoundSource.PLAYERS, 1, 0.6F);
    }

    public static void swordPower(ServerPlayer p, Mat mat) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle();
        switch (mat) {
            case VERDITE -> enemies(p, 6).forEach(e -> {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 6));
                burst(level, e.position(), 25);
            });
            case SUNSTONE, VOIDGLASS -> fireOrb(p, mat, look);
            case MOONSILVER -> {
                Vec3 end = p.position().add(look.x * 6, 0.2, look.z * 6);
                for (LivingEntity e : enemies(p, 7)) {
                    if (e.getBoundingBox().inflate(1).clip(p.position().add(0, 0.8, 0), end.add(0, 0.8, 0)).isPresent()) {
                        e.hurt(p.damageSources().playerAttack(p), 10);
                    }
                }
                p.setDeltaMovement(look.x * 2, 0.2, look.z * 2);
                p.hurtMarked = true;
                burst(level, p.position().add(0, 1, 0), 40);
            }
            case EMBERITE -> {
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24;
                    burst(level, p.position().add(Math.cos(a) * 4, 0.2, Math.sin(a) * 4), 3);
                }
                enemies(p, 5).forEach(e -> {
                    e.hurt(p.damageSources().playerAttack(p), 8);
                    e.setSecondsOnFire(5);
                    knock(e, p.position(), 1.4);
                });
            }
        }
    }

    public static void openDrone(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inventory, player) ->
                ChestMenu.threeRows(id, inventory, player.getEnderChestInventory()),
                Component.translatable("item.dawnward.courier_drone")));
    }

    /** First use sets gate A, second sets gate B, sneaking clears both. */
    public static void useGate(ServerPlayer p) {
        Gates g = GATES.get(p.getUUID());
        if (p.isShiftKeyDown()) {
            GATES.remove(p.getUUID());
            return;
        }
        Vec3 spot = p.pick(24, 1.0F, false).getLocation().subtract(p.getLookAngle().scale(0.6));
        if (g == null || g.b != null || g.level != p.serverLevel()) {
            g = new Gates();
            g.level = p.serverLevel();
            g.a = spot;
            GATES.put(p.getUUID(), g);
        } else {
            g.b = spot;
        }
        burst(p.serverLevel(), spot, 40);
        GATE_WAIT.put(p.getUUID(), p.tickCount + 40);
    }

    private static void ring(ServerLevel level, Vec3 at, int tick) {
        for (int i = 0; i < 4; i++) {
            double a = tick * 0.2 + i * Math.PI / 2;
            level.sendParticles(Dawnward.MOTE.get(), at.x + Math.cos(a) * 0.8, at.y + 1 + Math.sin(a) * 1.1,
                    at.z, 1, 0, 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.isSpectator()) return;
        ServerLevel level = p.serverLevel();

        Gates g = GATES.get(p.getUUID());
        if (g != null && g.level == level) {
            if (p.tickCount % 2 == 0) {
                ring(level, g.a, p.tickCount);
                if (g.b != null) ring(level, g.b, -p.tickCount);
            }
            if (g.b != null && p.tickCount >= GATE_WAIT.getOrDefault(p.getUUID(), 0)) {
                Vec3 to = p.position().distanceTo(g.a) < 1.2 ? g.b : p.position().distanceTo(g.b) < 1.2 ? g.a : null;
                if (to != null) {
                    p.teleportTo(to.x, to.y, to.z);
                    burst(level, to.add(0, 1, 0), 40);
                    GATE_WAIT.put(p.getUUID(), p.tickCount + 40);
                }
            }
        }

        if (p.getMainHandItem().is(Content.DRONE.get()) || p.getOffhandItem().is(Content.DRONE.get())) {
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(9),
                    i -> !i.hasPickUpDelay())) {
                item.setDeltaMovement(p.position().add(0, 0.8, 0).subtract(item.position()).normalize().scale(0.4));
                item.hurtMarked = true;
            }
        }

        // Stops the vanilla floating kick while riding the hover board.
        boolean board = p.getItemBySlot(EquipmentSlot.FEET).is(Content.HOVERBOARD.get())
                || p.getItemBySlot(EquipmentSlot.FEET).is(Content.MAGNET_BOOTS.get());
        if (board) {
            p.getAbilities().mayfly = true;
            HOVERING.add(p.getUUID());
        } else if (HOVERING.remove(p.getUUID())) {
            p.gameMode.getGameModeForPlayer().updatePlayerAbilities(p.getAbilities());
        }

        Mat set = fullSet(p);
        if (set == null) return;
        switch (set) {
            case VOIDGLASS -> {
                if (p.tickCount % 8 == 0) enemies(p, 3).forEach(e -> {
                    knock(e, p.position(), 1.2);
                    burst(level, e.getEyePosition(), 12);
                });
                if (p.tickCount % 50 == 0) {
                    enemies(p, 12).stream().filter(p::hasLineOfSight)
                            .min(Comparator.comparingDouble(e -> e.distanceToSqr(p)))
                            .ifPresent(e -> fireOrb(p, set,
                                    e.getBoundingBox().getCenter().subtract(p.getEyePosition())));
                }
            }
            case SUNSTONE -> {
                p.clearFire();
                if (p.tickCount % 30 == 0) enemies(p, 4).forEach(e -> e.setSecondsOnFire(3));
            }
            case MOONSILVER -> {
                for (Projectile shot : level.getEntitiesOfClass(Projectile.class, p.getBoundingBox().inflate(3),
                        s -> s.getOwner() != p && s.getDeltaMovement().lengthSqr() > 0.05)) {
                    shot.setDeltaMovement(shot.getDeltaMovement().scale(-0.8));
                    shot.setOwner(p);
                    shot.hurtMarked = true;
                    burst(level, shot.position(), 10);
                }
            }
            case VERDITE -> {
                if (p.tickCount % 60 == 0) p.heal(1);
            }
            case EMBERITE -> { }
        }
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)
                || !(event.getSource().getEntity() instanceof LivingEntity foe) || foe == p) return;
        Mat set = fullSet(p);
        if (set == Mat.EMBERITE) {
            foe.setSecondsOnFire(5);
            knock(foe, p.position(), 1.0);
        } else if (set == Mat.VERDITE) {
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 6));
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p
                && (p.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof GizmoItem
                || p.getMainHandItem().is(Content.KITE.get()) || p.getOffhandItem().is(Content.KITE.get()))) {
            event.setCanceled(true);
        }
    }

    /** Pickaxes mine veins, axes fell trees, shovels dig 3x3, hoes reap 5x5. Sneak to turn off. */
    @SubscribeEvent
    public static void broke(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isShiftKeyDown()) return;
        ItemStack stack = p.getMainHandItem();
        if (!(stack.getItem() instanceof TieredItem tool) || !(tool.getTier() instanceof Mat mat)) return;
        ServerLevel level = p.serverLevel();
        BlockState state = event.getState();
        BlockPos origin = event.getPos();
        List<BlockPos> extra = new ArrayList<>();

        if ((tool instanceof PickaxeItem && state.is(Tags.Blocks.ORES) && stack.isCorrectToolForDrops(state))
                || (tool instanceof AxeItem && state.is(BlockTags.LOGS))) {
            Deque<BlockPos> queue = new ArrayDeque<>(List.of(origin));
            Set<BlockPos> seen = new HashSet<>(List.of(origin));
            while (!queue.isEmpty() && extra.size() < mat.getLevel() * 16) {
                BlockPos at = queue.poll();
                for (Direction d : Direction.values()) {
                    BlockPos next = at.relative(d);
                    if (seen.add(next) && level.getBlockState(next).is(state.getBlock())) {
                        queue.add(next);
                        extra.add(next);
                    }
                }
            }
        } else if (tool instanceof ShovelItem && state.is(BlockTags.MINEABLE_WITH_SHOVEL)) {
            for (BlockPos at : BlockPos.betweenClosed(origin.offset(-1, 0, -1), origin.offset(1, 0, 1))) {
                if (!at.equals(origin) && level.getBlockState(at).is(BlockTags.MINEABLE_WITH_SHOVEL)) {
                    extra.add(at.immutable());
                }
            }
        } else if (tool instanceof HoeItem && state.getBlock() instanceof CropBlock) {
            for (BlockPos at : BlockPos.betweenClosed(origin.offset(-2, 0, -2), origin.offset(2, 0, 2))) {
                BlockState crop = level.getBlockState(at);
                if (!at.equals(origin) && crop.getBlock() instanceof CropBlock c && c.isMaxAge(crop)) {
                    extra.add(at.immutable());
                }
            }
        }
        if (extra.isEmpty()) return;
        extra.forEach(at -> level.destroyBlock(at, true, p));
        burst(level, Vec3.atCenterOf(origin), 30);
        stack.hurtAndBreak(extra.size(), p, x -> x.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID id = event.getEntity().getUUID();
        GATES.remove(id);
        GATE_WAIT.remove(id);
        HOVERING.remove(id);
    }

    private GearServer() {}
}
