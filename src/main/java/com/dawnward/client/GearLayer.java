package com.dawnward.client;

import com.dawnward.Content;
import com.dawnward.GearServer;
import com.dawnward.Mat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Shoulder crystals, orbiting bodies and worn gizmos, all drawn from 3D models. */
public class GearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public GearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p,
                       float limbSwing, float limbSwingAmount, float partial, float age,
                       float headYaw, float headPitch) {
        if (p.isInvisible()) return;

        // Crystals on the shoulders of a gem chestplate.
        if (p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof ArmorItem armor
                && armor.getMaterial() instanceof Mat mat) {
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                getParentModel().body.translateAndRotate(pose);
                draw(pose, buffers, light, p, Content.GEMSTONES.get(mat.ordinal()).get(),
                        side * 0.38F, -0.08F, 0, 0.35F, side * 25);
                pose.popPose();
            }
        }

        Mat set = GearServer.fullSet(p);
        if (set != null) {
            int count = set == Mat.VOIDGLASS ? 5 : 3;
            for (int i = 0; i < count; i++) {
                float a = age * (0.06F + i * 0.008F) + i * Mth.TWO_PI / count;
                float radius = 1.0F + (i % 3) * 0.22F;
                float height = 0.5F + Mth.sin(a * 0.7F + i) * 0.45F;
                float size = set == Mat.VOIDGLASS ? 0.22F + (i % 3) * 0.08F : 0.25F;
                draw(pose, buffers, light, p, Content.ORBS.get(set.ordinal()).get(),
                        Mth.cos(a) * radius, height, Mth.sin(a) * radius, size, age * 3);
            }
        }

        if (p.getItemBySlot(EquipmentSlot.FEET).is(Content.HOVERBOARD.get())) {
            draw(pose, buffers, light, p, Content.HOVERBOARD.get(), 0, 1.6F, 0, 1.0F, 0);
        }
        if (holds(p, Content.KITE.get()) && !p.onGround()) {
            draw(pose, buffers, light, p, Content.KITE.get(), 0, -1.1F, 0, 1.3F, 0);
        }
        if (holds(p, Content.DRONE.get())) {
            draw(pose, buffers, light, p, Content.DRONE.get(), 0.8F,
                    -0.5F + Mth.sin(age * 0.1F) * 0.1F, 0.3F, 0.5F, 0);
        }
    }

    private static boolean holds(AbstractClientPlayer p, Item item) {
        return p.getMainHandItem().is(item) || p.getOffhandItem().is(item);
    }

    /** Layer space has y pointing down, so the model is flipped upright. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer p,
                             Item item, float x, float y, float z, float scale, float spin) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(new ItemStack(item), ItemDisplayContext.FIXED,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, p.level(), p.getId());
        pose.popPose();
    }
}
