package com.dawnward;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The server decides who is flying, how much stamina is left and who is safe from falling. */
public final class SailServer {
    private static final class State {
        boolean flying, boosting, safe;
        int ticks;
        float stamina = 1;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static State state(ServerPlayer p) {
        return STATES.computeIfAbsent(p.getUUID(), id -> new State());
    }

    private static boolean wearing(ServerPlayer p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(Dawnward.SAILS.get());
    }

    public static void request(ServerPlayer player, boolean fly, boolean boost) {
        State s = state(player);
        s.boosting = boost;
        if (fly == s.flying) return;
        if (fly) {
            if (!wearing(player) || player.isSpectator() || player.isPassenger() || s.stamina < 0.1F) {
                sync(player, s);
                return;
            }
            s.flying = true;
            s.safe = true;
            s.ticks = 0;
            // Stops the vanilla "flying is not enabled" kick. The client is not told.
            player.getAbilities().mayfly = true;
            chime(player, 1.4F);
            sync(player, s);
        } else {
            stop(player, s);
        }
    }

    private static void stop(ServerPlayer player, State s) {
        s.flying = false;
        s.boosting = false;
        player.gameMode.getGameModeForPlayer().updatePlayerAbilities(player.getAbilities());
        chime(player, 0.7F);
        sync(player, s);
    }

    private static void chime(ServerPlayer p, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE,
                SoundSource.PLAYERS, 1.5F, pitch);
    }

    private static Net.SailState message(ServerPlayer p, State s) {
        return new Net.SailState(p.getId(), s.flying, s.boosting, s.stamina);
    }

    private static void sync(ServerPlayer p, State s) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), message(p, s));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        State s = state(p);
        boolean limited = WardConfig.STAMINA.get() && !p.isCreative();
        float unit = 1.0F / WardConfig.STAMINA_TICKS.get();
        if (s.flying) {
            s.ticks++;
            p.resetFallDistance();
            if (limited) s.stamina = Math.max(0, s.stamina - unit * (s.boosting ? 3 : 1));
            if (!wearing(p) || s.stamina <= 0 || p.isPassenger() || (s.ticks > 10 && p.onGround())) {
                stop(p, s);
            } else if (s.ticks % 5 == 0) {
                sync(p, s);
            }
        } else {
            if (s.safe && (p.onGround() || p.isInWater())) s.safe = false;
            if (p.onGround() && s.stamina < 1) {
                s.stamina = Math.min(1, s.stamina + unit * 4);
                if (p.tickCount % 5 == 0 || s.stamina == 1) sync(p, s);
            }
        }
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && state(p).safe) {
            state(p).safe = false;
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), message(target, state(target)));
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            if (state(p).flying) stop(p, state(p));
            STATES.remove(p.getUUID());
        }
    }

    private SailServer() {}
}
