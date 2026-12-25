package com.dawnward.relic;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

@Mod.EventBusSubscriber(modid = "dawnward", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArsenalRegistry {
    /** Everything in the Arsenal tab, the staff and wheel first. */
    public static final List<Item> ITEMS = new ArrayList<>();
    private static final Map<Planet, Item> PLANETS = new EnumMap<>(Planet.class);
    public static Item STAFF;
    public static EntityType<PlanetShot> SHOT;
    public static MenuType<PlanetMenu> PLANET_MENU;
    public static MenuType<FortuneMenu> FORTUNE_MENU;

    public static Item planetItem(Planet planet) {
        return PLANETS.get(planet);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation("dawnward", path);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            STAFF = new GuiItem(true);
            Item wheel = new GuiItem(false);
            helper.register(id("planet_staff"), STAFF);
            helper.register(id("fortune_wheel"), wheel);
            ITEMS.add(STAFF);
            ITEMS.add(wheel);
            for (Arsenal kind : Arsenal.values()) {
                Item item = new ArsenalItem(kind);
                helper.register(id(kind.id()), item);
                ITEMS.add(item);
            }
            for (Planet planet : Planet.values()) {
                Item item = new Item(new Item.Properties());
                helper.register(id(planet.id()), item);
                PLANETS.put(planet, item);
            }
        });
        event.register(ForgeRegistries.Keys.ENTITY_TYPES, helper -> {
            SHOT = EntityType.Builder.<PlanetShot>of(PlanetShot::new, MobCategory.MISC)
                .sized(0.6F, 0.6F).clientTrackingRange(8).updateInterval(2).build("planet_shot");
            helper.register(id("planet_shot"), SHOT);
        });
        event.register(ForgeRegistries.Keys.MENU_TYPES, helper -> {
            PLANET_MENU = IForgeMenuType.create((window, inventory, data) -> new PlanetMenu(window, inventory));
            FORTUNE_MENU = IForgeMenuType.create((window, inventory, data) -> new FortuneMenu(window, inventory));
            helper.register(id("planet"), PLANET_MENU);
            helper.register(id("fortune"), FORTUNE_MENU);
        });
        event.register(Registries.CREATIVE_MODE_TAB, helper ->
            helper.register(id("arsenal"), CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.dawnward_arsenal"))
                .icon(() -> new ItemStack(STAFF))
                .displayItems((params, out) -> ITEMS.forEach(out::accept))
                .build()));
    }
}
