package com.dawnward;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Server-side rules for every ward ability. */
public final class WardActions {
    public enum Action { THROW, PLACE, GROW, SHRINK, BUBBLE, MOVE, DISMISS }

    private static final String SIZE = "dawnward_size";
    private static final String NEXT_THROW = "dawnward_next_throw";
    private static final String NEXT_BUBBLE = "dawnward_next_bubble";

    public static float size(Player p) {
        float s = p.getPersistentData().contains(SIZE) ? p.getPersistentData().getFloat(SIZE) : 1.0F;
        return Mth.clamp(s, 0.6F, WardConfig.MAX_SIZE.get().floatValue());
    }

    public static List<WardEntity> find(Player player, WardEntity.Mode mode) {
        if (!(player instanceof ServerPlayer sp)) return List.of();
        return new ArrayList<>(sp.serverLevel().getEntities(Dawnward.WARD.get(),
                w -> w.isAlive() && w.mode() == mode && w.ownedBy(player)));
    }

    public static WardEntity spawn(Player player, WardEntity.Mode mode) {
        WardEntity ward = new WardEntity(Dawnward.WARD.get(), player.level());
        float radius = mode == WardEntity.Mode.BUBBLE ? 2.0F + size(player) : size(player);
        ward.setup(player, mode, radius);
        ward.setYRot(player.getYRot());
        ward.setXRot(mode == WardEntity.Mode.PLACED ? 0 : player.getXRot());
        ward.setPos(ward.anchor(player, 1.0F));
        player.level().addFreshEntity(ward);
        return ward;
    }

    /** The placed ward closest to the player's line of sight, or null. */
    private static WardEntity aimed(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        return find(player, WardEntity.Mode.PLACED).stream()
                .filter(w -> {
                    Vec3 to = w.position().subtract(eye);
                    double along = to.dot(look);
                    return along > 0 && along < 32 && to.subtract(look.scale(along)).length() < w.radius() + 0.5;
                })
                .min(Comparator.comparingDouble(w -> w.distanceToSqr(player)))
                .orElse(null);
    }

    public static void handle(ServerPlayer player, Action action) {
        boolean holding = player.getMainHandItem().is(Dawnward.WARD_ITEM.get())
                || player.getOffhandItem().is(Dawnward.WARD_ITEM.get());
        if (!holding || player.isSpectator()) return;
        long now = player.level().getGameTime();

        switch (action) {
            case THROW -> {
                List<WardEntity> flying = find(player, WardEntity.Mode.THROWN);
                if (!flying.isEmpty()) {
                    flying.forEach(WardEntity::recall);
                } else if (now >= player.getPersistentData().getLong(NEXT_THROW)) {
                    player.getPersistentData().putLong(NEXT_THROW, now + WardConfig.THROW_COOLDOWN.get());
                    player.stopUsingItem();
                    find(player, WardEntity.Mode.HELD).forEach(WardEntity::discard);
                    spawn(player, WardEntity.Mode.THROWN).setDeltaMovement(
                            player.getLookAngle().scale(WardConfig.THROW_SPEED.get()));
                    player.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
                }
            }
            case PLACE -> {
                if (find(player, WardEntity.Mode.PLACED).size() >= WardConfig.MAX_PLACED.get()) {
                    say(player, "message.dawnward.limit");
                } else {
                    spawn(player, WardEntity.Mode.PLACED);
                }
            }
            case GROW, SHRINK -> {
                float next = Mth.clamp(size(player) + (action == WardActions.Action.GROW ? 0.2F : -0.2F),
                        0.6F, WardConfig.MAX_SIZE.get().floatValue());
                WardEntity target = aimed(player);
                if (target != null) {
                    next = Mth.clamp(target.radius() + (action == Action.GROW ? 0.2F : -0.2F),
                            0.6F, WardConfig.MAX_SIZE.get().floatValue());
                    target.setRadius(next);
                } else {
                    player.getPersistentData().putFloat(SIZE, next);
                    for (WardEntity w : find(player, WardEntity.Mode.HELD)) w.setRadius(next);
                }
                player.displayClientMessage(Component.translatable("message.dawnward.size",
                        String.format("%.1f", next)), true);
            }
            case BUBBLE -> {
                List<WardEntity> bubbles = find(player, WardEntity.Mode.BUBBLE);
                if (!bubbles.isEmpty()) {
                    bubbles.forEach(WardEntity::discard);
                } else if (now >= player.getPersistentData().getLong(NEXT_BUBBLE)) {
                    player.getPersistentData().putLong(NEXT_BUBBLE, now + WardConfig.BUBBLE_COOLDOWN.get());
                    spawn(player, WardEntity.Mode.BUBBLE);
                } else {
                    say(player, "message.dawnward.cooldown");
                }
            }
            case MOVE -> {
                WardEntity target = aimed(player);
                if (target == null) {
                    // Nothing aimed at: bring the nearest placed ward to you.
                    target = find(player, WardEntity.Mode.PLACED).stream()
                            .min(Comparator.comparingDouble(w -> w.distanceToSqr(player))).orElse(null);
                }
                if (target != null) {
                    target.setPos(target.anchor(player, 1.0F));
                    target.setYRot(player.getYRot());
                }
            }
            case DISMISS -> {
                WardEntity target = aimed(player);
                if (target != null) target.discard();
                else find(player, WardEntity.Mode.PLACED).forEach(WardEntity::discard);
            }
        }
    }

    private static void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    private WardActions() {}
}
