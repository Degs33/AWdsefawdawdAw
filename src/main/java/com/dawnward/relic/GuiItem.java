package com.dawnward.relic;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** The Planet Staff and the Fortune Wheel: the two items with screens. */
public class GuiItem extends Item {
    private final boolean staff;

    public GuiItem(boolean staff) {
        super(new Item.Properties().stacksTo(1));
        this.staff = staff;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer p) {
            if (!staff) {
                NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, who) -> new FortuneMenu(id, inv),
                    Component.literal("Fortune Wheel")));
            } else if (p.isShiftKeyDown()) {
                NetworkHooks.openScreen(p, new SimpleMenuProvider((id, inv, who) -> new PlanetMenu(id, inv),
                    Component.literal("Planet Staff")));
            } else {
                Planet planet = Planet.values()[Math.floorMod(stack.getOrCreateTag().getInt("planet"), Planet.values().length)];
                PlanetShot shot = new PlanetShot(p, level);
                shot.setItem(new ItemStack(ArsenalRegistry.planetItem(planet)));
                shot.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, planet.speed, 0);
                level.addFreshEntity(shot);
                Fx.sound(p, net.minecraft.sounds.SoundEvents.ENDER_PEARL_THROW, 0.6F);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".tip").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
