package com.dawnward.client;

import com.dawnward.relic.ArsenalRegistry;
import com.dawnward.relic.Relics;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Screens, the planet renderer and the item animations. */
@Mod.EventBusSubscriber(modid = "dawnward", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArsenalClient {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ArsenalRegistry.PLANET_MENU, PlanetScreen::new);
            MenuScreens.register(ArsenalRegistry.FORTUNE_MENU, FortuneScreen::new);
            ArsenalRegistry.ITEMS.forEach(ArsenalClient::animate);
            Relics.ITEMS.values().forEach(ArsenalClient::animate);
        });
    }

    /** Cycles the item through its 8 model frames. */
    private static void animate(Item item) {
        ItemProperties.register(item, new ResourceLocation("dawnward", "anim"),
            (stack, level, entity, seed) -> (System.currentTimeMillis() / 110 % 8) / 8F);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ArsenalRegistry.SHOT, PlanetRenderer::new);
    }

    private static final class PlanetRenderer extends EntityRenderer<com.dawnward.relic.PlanetShot> {
        private PlanetRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(com.dawnward.relic.PlanetShot shot, float yaw, float partial, PoseStack pose,
                MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0, 0.3, 0);
            pose.mulPose(Axis.YP.rotationDegrees((shot.tickCount + partial) * 14));
            pose.mulPose(Axis.ZP.rotationDegrees(20));
            pose.scale(1.6F, 1.6F, 1.6F);
            net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(shot.getItem(),
                ItemDisplayContext.FIXED, 15728880, OverlayTexture.NO_OVERLAY, pose, buffers, shot.level(), shot.getId());
            pose.popPose();
        }

        @Override
        @SuppressWarnings("deprecation")
        public ResourceLocation getTextureLocation(com.dawnward.relic.PlanetShot shot) {
            return InventoryMenu.BLOCK_ATLAS;
        }
    }
}
