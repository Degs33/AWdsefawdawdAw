package com.dawnward.relic;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.GameMasterBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** One diamond in, one random item out. The server picks; the screen only animates. */
public class FortuneMenu extends AbstractContainerMenu {
    public static final int SPIN_TICKS = 70;

    public final DataSlot result = DataSlot.standalone();
    public final DataSlot spins = DataSlot.standalone();
    private final SimpleContainer bet = new SimpleContainer(1);
    private Runnable pending;
    /** Prizes still spinning, so logging out cannot lose one. */
    private static final java.util.Map<java.util.UUID, Runnable> OWED = new java.util.HashMap<>();

    public FortuneMenu(int id, Inventory inventory) {
        super(ArsenalRegistry.FORTUNE_MENU, id);
        addSlot(new Slot(bet, 0, 22, 62) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.DIAMOND);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlot(result);
        addDataSlot(spins);
    }

    static void payOwed(java.util.UUID player) {
        Runnable pay = OWED.remove(player);
        if (pay != null) pay.run();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer p) || button != 0) return false;
        // No cooldown: spinning again hands over the last prize right away.
        if (pending != null) pending.run();
        ItemStack diamonds = bet.getItem(0);
        if (!diamonds.is(Items.DIAMOND)) {
            Fx.say(p, "Put a diamond in the slot");
            return false;
        }
        List<Item> pool = ForgeRegistries.ITEMS.getValues().stream()
            .filter(item -> item != Items.AIR && !(item instanceof GameMasterBlockItem) && item != Items.BARRIER
                && item != Items.DEBUG_STICK && item != Items.KNOWLEDGE_BOOK && item != Items.LIGHT
                && item != Items.STRUCTURE_VOID && item.isEnabled(p.level().enabledFeatures()))
            .toList();
        Item prize = pool.get(p.getRandom().nextInt(pool.size()));
        diamonds.shrink(1);
        bet.setChanged();
        result.set(Item.getId(prize));
        spins.set((spins.get() + 1) % 1000);
        boolean[] paid = {false};
        Runnable pay = () -> {
            if (paid[0]) return;
            paid[0] = true;
            ItemStack won = new ItemStack(prize);
            if (p.isAlive()) p.getInventory().placeItemBackInInventory(won);
            else p.spawnAtLocation(won);
        };
        pending = pay;
        OWED.put(p.getUUID(), pay);
        Tasks.run(SPIN_TICKS, age -> !paid[0], pay);
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, 37, true) : moveItemStackTo(stack, 0, 1, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, (Container) bet);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive();
    }
}
