package com.dawnward.relic;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.item.ItemStack;

public class PlanetMenu extends AbstractContainerMenu {
    public final DataSlot selected = DataSlot.standalone();

    public PlanetMenu(int id, Inventory inventory) {
        super(ArsenalRegistry.PLANET_MENU, id);
        ItemStack staff = staff(inventory.player);
        if (!staff.isEmpty()) selected.set(staff.getOrCreateTag().getInt("planet"));
        addDataSlot(selected);
    }

    private static ItemStack staff(Player player) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.is(ArsenalRegistry.STAFF)) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        ItemStack staff = staff(player);
        if (staff.isEmpty() || button < 0 || button >= Planet.values().length) return false;
        staff.getOrCreateTag().putInt("planet", button);
        selected.set(button);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !staff(player).isEmpty();
    }
}
