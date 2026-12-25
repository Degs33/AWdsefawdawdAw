package com.dawnward.client;

import com.dawnward.Content;
import com.dawnward.Dawnward;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Dawnward.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MobClient {
    private static final ModelLayerLocation HOPPER = layer("glimmer_hopper");
    private static final ModelLayerLocation GOLEM = layer("shard_golem");
    private static final ModelLayerLocation WISP = layer("void_wisp");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(new ResourceLocation(Dawnward.ID, name), "main");
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HOPPER, MobModel::hopper);
        event.registerLayerDefinition(GOLEM, MobModel::golem);
        event.registerLayerDefinition(WISP, MobModel::wisp);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Content.HOPPER.get(), c -> renderer(c, HOPPER, "glimmer_hopper", false, 0.35F));
        event.registerEntityRenderer(Content.GOLEM.get(), c -> renderer(c, GOLEM, "shard_golem", false, 0.8F));
        event.registerEntityRenderer(Content.WISP.get(), c -> renderer(c, WISP, "void_wisp", true, 0.3F));
    }

    private static <T extends Mob> MobRenderer<T, MobModel<T>> renderer(EntityRendererProvider.Context context,
            ModelLayerLocation layer, String name, boolean orbit, float shadow) {
        ResourceLocation texture = new ResourceLocation(Dawnward.ID, "textures/entity/" + name + ".png");
        return new MobRenderer<>(context, new MobModel<>(context.bakeLayer(layer), orbit), shadow) {
            @Override
            public ResourceLocation getTextureLocation(T entity) { return texture; }
        };
    }
}
