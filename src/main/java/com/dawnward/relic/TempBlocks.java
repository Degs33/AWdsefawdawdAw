package com.dawnward.relic;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Blocks that only exist for a while. They cannot be mined, so they never drop items. */
@Mod.EventBusSubscriber(modid = "dawnward")
public final class TempBlocks {
    private static final Map<GlobalPos, Long> PLACED = new HashMap<>();

    /** Returns true if a new block appeared. Placing over one of ours just keeps it longer. */
    static boolean place(ServerPlayer player, BlockPos pos, BlockState state, int ticks) {
        ServerLevel level = player.serverLevel();
        BlockPos fixed = pos.immutable();
        GlobalPos key = GlobalPos.of(level.dimension(), fixed);
        long until = level.getGameTime() + ticks;
        if (PLACED.containsKey(key)) {
            if (level.getBlockState(fixed).is(state.getBlock())) PLACED.put(key, until);
            return false;
        }
        if (!player.mayBuild() || !level.mayInteract(player, fixed) || !level.isEmptyBlock(fixed)
                || !state.canSurvive(level, fixed)) return false;
        level.setBlock(fixed, state, 3);
        PLACED.put(key, until);
        Tasks.run(Integer.MAX_VALUE, age -> level.getGameTime() < PLACED.getOrDefault(key, 0L), () -> {
            PLACED.remove(key);
            if (level.getBlockState(fixed).is(state.getBlock())) level.removeBlock(fixed, false);
        });
        return true;
    }

    static boolean isTemporary(Level level, BlockPos pos) {
        return PLACED.containsKey(GlobalPos.of(level.dimension(), pos.immutable()));
    }

    @SubscribeEvent
    public static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level
                && PLACED.containsKey(GlobalPos.of(level.dimension(), event.getPos()))) {
            event.setCanceled(true);
        }
    }
}
