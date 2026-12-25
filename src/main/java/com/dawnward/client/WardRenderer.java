package com.dawnward.client;

import com.dawnward.WardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Procedural amber-and-teal hexagonal ward, drawn with additive light. */
public class WardRenderer extends EntityRenderer<WardEntity> {
    private static final int[] AMBER = {255, 176, 48};
    private static final int[] PALE = {255, 236, 170};
    private static final int[] TEAL = {40, 200, 180};

    public WardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(WardEntity ward, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(WardEntity ward, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        float age = ward.tickCount + partial;
        float grow = Mth.clamp(age / 8.0F, 0, 1);
        grow = 1 - (1 - grow) * (1 - grow) * (1 - grow);
        float since = age - ward.rippleStart;
        float pulse = since < 8 ? 1 + 0.08F * Mth.sin(since / 8 * Mth.PI) : 1;
        float r = Mth.lerp(partial, ward.previousRadius, ward.shownRadius) * grow * pulse;

        pose.pushPose();
        Player owner = ward.owner();
        WardEntity.Mode mode = ward.mode();
        if (owner != null && (mode == WardEntity.Mode.HELD || mode == WardEntity.Mode.BUBBLE)) {
            Vec3 offset = ward.anchor(owner, partial).subtract(ward.getPosition(partial));
            pose.translate(offset.x, offset.y, offset.z);
        }
        if (mode == WardEntity.Mode.PLACED) pose.translate(0, Mth.sin(age * 0.08F) * 0.08F, 0);

        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        if (mode == WardEntity.Mode.BUBBLE) {
            // Three tilted, counter-turning sets of rings read as a sphere.
            for (int i = 0; i < 6; i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(i * 30 + age * 0.8F));
                ring(out, pose.last().pose(), r, 0.03F, 48, 0, i % 2 == 0 ? AMBER : TEAL, 70);
                pose.popPose();
            }
        } else {
            float facing = owner != null && mode == WardEntity.Mode.HELD ? owner.getViewYRot(partial) : ward.getYRot();
            float tilt = owner != null && mode == WardEntity.Mode.HELD ? owner.getViewXRot(partial) : ward.getXRot();
            pose.mulPose(Axis.YP.rotationDegrees(-facing));
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
            if (mode == WardEntity.Mode.THROWN) pose.mulPose(Axis.ZP.rotationDegrees(age * 35));
            // Held wards stay faint so first-person view remains clear.
            int alpha = mode == WardEntity.Mode.HELD ? 80 : 130;
            Matrix4f m = pose.last().pose();

            ring(out, m, r, r * 0.06F, 6, age * 0.01F, AMBER, alpha + 60);
            ring(out, m, r * 0.88F, r * 0.015F, 6, -age * 0.02F, PALE, alpha);
            ring(out, m, r * 0.55F, r * 0.03F, 3, age * 0.04F, TEAL, alpha + 40);
            ring(out, m, r * 0.55F, r * 0.03F, 3, -age * 0.04F, TEAL, alpha + 40);
            ring(out, m, r * 0.2F, r * 0.2F, 6, 0, PALE, alpha / 2);
            ring(out, m, r * 0.99F, r * 0.99F, 6, age * 0.01F, AMBER, alpha / 6);
            // Motes of light orbiting the rim
            for (int i = 0; i < 24; i++) {
                float a = age * 0.06F + i * Mth.TWO_PI / 24;
                float d = r * (1.04F + 0.04F * Mth.sin(age * 0.2F + i));
                pose.pushPose();
                pose.translate(Mth.cos(a) * d, Mth.sin(a) * d, 0);
                ring(out, pose.last().pose(), r * 0.025F, r * 0.025F, 4, a, PALE, alpha + 50);
                pose.popPose();
            }
            if (since < 12) {
                float t = since / 12;
                ring(out, m, r * t, r * 0.08F * (1 - t), 36, 0, PALE, (int) (220 * (1 - t)));
            }
        }
        pose.popPose();
    }

    /** A flat polygonal band in the XY plane, visible from both sides. */
    private static void ring(VertexConsumer out, Matrix4f m, float radius, float width,
                             int sides, float turn, int[] c, int alpha) {
        float inner = Math.max(0, radius - width);
        for (int i = 0; i < sides; i++) {
            float a = turn + i * Mth.TWO_PI / sides;
            float b = turn + (i + 1) * Mth.TWO_PI / sides;
            float[][] q = {
                    {Mth.cos(a) * radius, Mth.sin(a) * radius},
                    {Mth.cos(b) * radius, Mth.sin(b) * radius},
                    {Mth.cos(b) * inner, Mth.sin(b) * inner},
                    {Mth.cos(a) * inner, Mth.sin(a) * inner}};
            for (int k = 0; k < 4; k++) vertex(out, m, q[k], c, alpha);
            for (int k = 3; k >= 0; k--) vertex(out, m, q[k], c, alpha);
        }
    }

    private static void vertex(VertexConsumer out, Matrix4f m, float[] p, int[] c, int alpha) {
        out.vertex(m, p[0], p[1], 0).color(c[0], c[1], c[2], Math.min(alpha, 255)).endVertex();
    }

    @SuppressWarnings("deprecation")
    @Override
    public ResourceLocation getTextureLocation(WardEntity ward) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
