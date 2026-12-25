package com.dawnward.relic;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Runs effects over time, and undoes them when the server stops. */
@Mod.EventBusSubscriber(modid = "dawnward")
public final class Tasks {
    private static final String HELD_TAG = "dawnward_held";
    private static final List<Task> ACTIVE = new ArrayList<>();
    private static final Set<Mob> HELD = new HashSet<>();

    private static final class Task {
        private final int length;
        private final IntPredicate tick;
        private final Runnable end;
        private int age;

        private Task(int length, IntPredicate tick, Runnable end) {
            this.length = length;
            this.tick = tick;
            this.end = end;
        }
    }

    /** tick gets the age in ticks and returns false to finish early. end always runs once. */
    static void run(int length, IntPredicate tick, Runnable end) {
        ACTIVE.add(new Task(length, tick, end));
    }

    /** Switches a mob's AI off. Returns false if something else already has it. */
    static boolean hold(Mob mob) {
        if (mob.isNoAi()) return false;
        mob.setNoAi(true);
        mob.getPersistentData().putBoolean(HELD_TAG, true);
        HELD.add(mob);
        return true;
    }

    static void release(Mob mob) {
        if (!HELD.remove(mob)) return;
        mob.setNoAi(false);
        mob.getPersistentData().remove(HELD_TAG);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (Task task : new ArrayList<>(ACTIVE)) {
            task.age++;
            if (!task.tick.test(task.age) || task.age >= task.length) {
                ACTIVE.remove(task);
                task.end.run();
            }
        }
    }

    /** A mob saved while held (chunk unload or crash) gets its AI back when it loads. */
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof Mob mob && !event.getLevel().isClientSide
                && mob.getPersistentData().getBoolean(HELD_TAG) && !HELD.contains(mob)) {
            mob.setNoAi(false);
            mob.getPersistentData().remove(HELD_TAG);
        }
    }

    @SubscribeEvent
    public static void stopping(ServerStoppingEvent event) {
        for (Task task : new ArrayList<>(ACTIVE)) task.end.run();
        ACTIVE.clear();
        new ArrayList<>(HELD).forEach(Tasks::release);
        Powers.clear();
    }
}
