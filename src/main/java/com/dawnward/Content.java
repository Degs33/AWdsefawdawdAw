package com.dawnward;

import com.dawnward.mob.GlimmerHopper;
import com.dawnward.mob.ShardGolem;
import com.dawnward.mob.VoidWisp;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class Content {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Dawnward.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Dawnward.ID);
    private static final DeferredRegister<EntityType<?>> MOBS = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Dawnward.ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Dawnward.ID);

    public static final List<RegistryObject<Item>> GEMSTONES = new ArrayList<>();
    private static final List<RegistryObject<Item>> BLOCK_ITEMS = new ArrayList<>();
    private static final List<RegistryObject<Item>> ARMOR = new ArrayList<>();
    private static final List<RegistryObject<Item>> TOOLS = new ArrayList<>();
    private static final List<RegistryObject<Item>> EGGS = new ArrayList<>();

    public static final List<RegistryObject<Item>> ORBS = new ArrayList<>();
    public static final RegistryObject<Item> HOVERBOARD = item("hover_board", GizmoItem.Boots::new);
    public static final RegistryObject<Item> MAGNET_BOOTS = item("magnet_boots", GizmoItem.Boots::new);
    public static final RegistryObject<Item> KITE = item("glider_kite", GizmoItem::new);
    public static final RegistryObject<Item> DRONE = item("courier_drone", GizmoItem::new);
    public static final RegistryObject<Item> GATE_KEY = item("gate_key", GizmoItem::new);
    private static final List<RegistryObject<Item>> GIZMOS = List.of(HOVERBOARD, MAGNET_BOOTS, KITE, DRONE, GATE_KEY);
    public static final RegistryObject<EntityType<MatOrb>> ORB = MOBS.register("orb",
            () -> EntityType.Builder.<MatOrb>of(MatOrb::new, MobCategory.MISC).sized(0.4F, 0.4F)
                    .clientTrackingRange(6).updateInterval(2).build("orb"));

    public static final RegistryObject<EntityType<GlimmerHopper>> HOPPER = MOBS.register("glimmer_hopper",
            () -> EntityType.Builder.of(GlimmerHopper::new, MobCategory.CREATURE).sized(0.6F, 0.7F).build("glimmer_hopper"));
    public static final RegistryObject<EntityType<ShardGolem>> GOLEM = MOBS.register("shard_golem",
            () -> EntityType.Builder.of(ShardGolem::new, MobCategory.MONSTER).sized(1.0F, 2.1F).build("shard_golem"));
    public static final RegistryObject<EntityType<VoidWisp>> WISP = MOBS.register("void_wisp",
            () -> EntityType.Builder.of(VoidWisp::new, MobCategory.MONSTER).sized(0.6F, 0.8F).build("void_wisp"));

    static {
        for (Mat m : Mat.values()) {
            String id = m.id();
            GEMSTONES.add(item(id, () -> new Item(new Item.Properties())));
            block(id + "_ore", () -> ore(Blocks.IRON_ORE));
            block("deepslate_" + id + "_ore", () -> ore(Blocks.DEEPSLATE_IRON_ORE));
            block(id + "_block", () -> new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)));
            block(id + "_bricks", () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE_BRICKS)));
            block(id + "_lamp", () -> new Block(BlockBehaviour.Properties.copy(Blocks.GLOWSTONE).lightLevel(s -> 15)));
            ORBS.add(item(id + "_orb", () -> new Item(new Item.Properties())));
            for (ArmorItem.Type type : ArmorItem.Type.values()) {
                ARMOR.add(item(id + "_" + type.getName(), () -> new ArmorItem(m, type, new Item.Properties())));
            }
            TOOLS.add(item(id + "_sword", () -> new MatSword(m, new Item.Properties())));
            TOOLS.add(item(id + "_pickaxe", () -> new PickaxeItem(m, 1, -2.8F, new Item.Properties())));
            TOOLS.add(item(id + "_axe", () -> new AxeItem(m, 5.0F, -3.0F, new Item.Properties())));
            TOOLS.add(item(id + "_shovel", () -> new ShovelItem(m, 1.5F, -3.0F, new Item.Properties())));
            TOOLS.add(item(id + "_hoe", () -> new HoeItem(m, -2, 0.0F, new Item.Properties())));
        }
        EGGS.add(item("glimmer_hopper_spawn_egg", () -> new ForgeSpawnEggItem(HOPPER, 0x60E8C0, 0xFFE8A0, new Item.Properties())));
        EGGS.add(item("shard_golem_spawn_egg", () -> new ForgeSpawnEggItem(GOLEM, 0x60646C, 0xFFB030, new Item.Properties())));
        EGGS.add(item("void_wisp_spawn_egg", () -> new ForgeSpawnEggItem(WISP, 0x201030, 0xAA66FF, new Item.Properties())));

        tab("gizmos", GIZMOS);
        tab("resources", GEMSTONES);
        tab("blocks", BLOCK_ITEMS);
        tab("armor", ARMOR);
        tab("tools", TOOLS);
        tab("mobs", EGGS);
    }

    private static Block ore(Block base) {
        return new DropExperienceBlock(BlockBehaviour.Properties.copy(base), UniformInt.of(2, 5));
    }

    private static RegistryObject<Item> item(String name, Supplier<Item> supplier) {
        return ITEMS.register(name, supplier);
    }

    private static void block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        BLOCK_ITEMS.add(item(name, () -> new BlockItem(block.get(), new Item.Properties())));
    }

    private static void tab(String name, List<RegistryObject<Item>> items) {
        TABS.register(name, () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dawnward." + name))
                .icon(() -> new ItemStack(items.get(0).get()))
                .displayItems((params, out) -> items.forEach(i -> out.accept(i.get())))
                .build());
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        MOBS.register(bus);
        TABS.register(bus);
    }

    private Content() {}
}
