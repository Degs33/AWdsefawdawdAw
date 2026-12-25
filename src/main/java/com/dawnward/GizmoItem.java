package com.dawnward;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GizmoItem extends Item {
    public GizmoItem() {
        super(new Item.Properties().stacksTo(1));
    }

    /** Boots-slot gizmos. */
    public static class Boots extends GizmoItem implements Equipable {
        @Override
        public EquipmentSlot getEquipmentSlot() {
            return EquipmentSlot.FEET;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            return swapWithEquipmentSlot(this, level, player, hand);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            if (this == Content.DRONE.get()) GearServer.openDrone(p);
            else if (this == Content.GATE_KEY.get()) GearServer.useGate(p);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
