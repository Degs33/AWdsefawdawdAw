package com.dawnward.relic;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Registers the relics by itself, so no existing file needs editing. */
@Mod.EventBusSubscriber(modid = "dawnward", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Relics {
    public static final Map<Relic, Item> ITEMS = new LinkedHashMap<>();

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            for (Relic relic : Relic.values()) {
                Item item = new RelicItem(relic);
                ITEMS.put(relic, item);
                helper.register(new ResourceLocation("dawnward", relic.id()), item);
            }
        });
        event.register(Registries.CREATIVE_MODE_TAB, helper ->
            helper.register(new ResourceLocation("dawnward", "relics"), CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dawnward_relics"))
                .icon(() -> new ItemStack(ITEMS.get(Relic.BALANCE_SCALES)))
                .displayItems((params, out) -> ITEMS.values().forEach(out::accept))
                .build()));
    }
}
