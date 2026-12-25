package com.dawnward;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Dawnward.ID)
public class Dawnward {
    public static final String ID = "dawnward";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ID);
    public static final RegistryObject<SimpleParticleType> MOTE = PARTICLES.register("mote", () -> new SimpleParticleType(false));
    public static final RegistryObject<Item> SAILS = ITEMS.register("aurora_sails",
            () -> new SailsItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> WARD_ITEM = ITEMS.register("dawn_ward",
            () -> new WardItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<EntityType<WardEntity>> WARD = ENTITIES.register("ward",
            () -> EntityType.Builder.<WardEntity>of(WardEntity::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build("ward"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.dawnward"))
                    .icon(() -> new ItemStack(WARD_ITEM.get()))
                    .displayItems((params, out) -> {
                        out.accept(WARD_ITEM.get());
                        out.accept(SAILS.get());
                    })
                    .build());

    public Dawnward() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        PARTICLES.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, WardConfig.SPEC);
        MinecraftForge.EVENT_BUS.register(WardEvents.class);
        MinecraftForge.EVENT_BUS.register(SailServer.class);
        Net.register();
    }
}
