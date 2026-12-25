package com.dawnward;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

public class GadgetItem extends Item {
    private final Gadget gadget;

    public GadgetItem(Gadget gadget, Properties properties) {
        super(properties);
        this.gadget = gadget;
    }

    private boolean held() {
        return gadget == Gadget.FOAM_HOSE || gadget == Gadget.RAIL_LANCE;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (held()) {
            player.startUsingItem(hand);
        } else if (player instanceof ServerPlayer p && GadgetServer.fire(p, gadget)) {
            p.getCooldowns().addCooldown(this, gadget.cooldown);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return held() ? 72000 : 0;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer p)) return;
        if (gadget == Gadget.FOAM_HOSE) GadgetServer.spray(p);
        else if (gadget == Gadget.RAIL_LANCE) GadgetServer.charge(p, 72000 - remaining);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (gadget == Gadget.RAIL_LANCE && user instanceof ServerPlayer p && 72000 - remaining >= 20) {
            GadgetServer.rail(p);
            p.getCooldowns().addCooldown(this, gadget.cooldown);
        }
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
        });
    }
}
