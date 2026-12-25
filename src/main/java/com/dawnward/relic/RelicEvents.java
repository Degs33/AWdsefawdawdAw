package com.dawnward.relic;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The parts of relics that react to damage, falls and deaths. */
@Mod.EventBusSubscriber(modid = "dawnward")
public final class RelicEvents {
    private static boolean sharing;

    private static ItemStack carried(ServerPlayer player, Relic relic) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Relics.ITEMS.get(relic))) return stack;
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) return;
        Float saved = Powers.PHOTOS.get(mob);
        if (saved != null) {
            Powers.PHOTOS.put(mob, saved + event.getAmount());
            event.setCanceled(true);
            return;
        }
        Mob partner = Powers.TETHERS.get(mob);
        if (partner != null && partner.isAlive() && !sharing) {
            sharing = true;
            partner.hurt(mob.damageSources().magic(), event.getAmount());
            sharing = false;
        }
    }

    @SubscribeEvent
    public static void damage(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Float owed = Powers.DEBT.get(player.getUUID());
        if (owed != null) {
            Powers.DEBT.put(player.getUUID(), owed + event.getAmount());
            event.setCanceled(true);
            return;
        }
        ItemStack bottle = carried(player, Relic.GRUDGE_BOTTLE);
        if (!bottle.isEmpty()) {
            float total = bottle.getOrCreateTag().getFloat("grudge") + event.getAmount();
            bottle.getOrCreateTag().putFloat("grudge", Math.min(40, total));
        }
    }

    /** Nobody can hang items on a decoy, where they would be lost when it pops. */
    @SubscribeEvent
    public static void decoy(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific event) {
        if (event.getTarget().getTags().contains("dawnward_decoy")) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void logout(net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
        FortuneMenu.payOwed(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getDistance() <= 3) return;
        ItemStack jar = carried(player, Relic.FALL_JAR);
        if (jar.isEmpty()) return;
        float total = jar.getOrCreateTag().getFloat("fall") + event.getDistance();
        jar.getOrCreateTag().putFloat("fall", Math.min(40, total));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer killer && killer != event.getEntity()
                && Powers.DEBT.remove(killer.getUUID()) != null) {
            Fx.say(killer, "Debt forgiven");
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack knot = carried(player, Relic.HOMECOMING_KNOT);
        CompoundTag tag = knot.getTag();
        if (tag == null || !tag.getString("dim").equals(player.level().dimension().location().toString())) return;
        event.setCanceled(true);
        player.setHealth(6);
        player.clearFire();
        player.fallDistance = 0;
        player.teleportTo(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
        Fx.sound(player, SoundEvents.TOTEM_USE, 1.3F);
        Fx.say(player, "The knot pulled you home");
    }
}
