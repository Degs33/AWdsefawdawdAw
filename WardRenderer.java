package com.dawnward.client;

import com.dawnward.WardConfig;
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
        int count = WardConfig.MOTES.get();
        boolean bubble = mode == WardEntity.Mode.BUBBLE;
        if (!bubble) {
            float facing = owner != null && mode == WardEntity.Mode.HELD ? owner.getViewYRot(partial) : ward.getYRot();
            float tilt = owner != null && mode == WardEntity.Mode.HELD ? owner.getViewXRot(partial) : ward.getXRot();
            pose.mulPose(Axis.YP.rotationDegrees(-facing));
            pose.mulPose(Axis.XP.rotationDegrees(tilt));
            if (mode == WardEntity.Mode.THROWN) pose.mulPose(Axis.ZP.rotationDegrees(age * 35));
        }
        Matrix4f m = pose.last().pose();
        int alpha = mode == WardEntity.Mode.HELD ? 110 : 180;
        float size = Math.max(0.018F, r * 0.022F);

        for (int i = 0; i < count; i++) {
            float u = (i + 0.5F) / count;
            float seed = fract(i * 0.6180339F);
            // Each mote flies in from a scattered point with its own delay.
            float t = Mth.clamp((age - seed * 8) / 10.0F, 0, 1);
            t = t * t * (3 - 2 * t);
            float x, y, z = 0;
            int[] color = AMBER;
            if (bubble) {
                float h = 1 - 2 * u;
                float ringRadius = Mth.sqrt(1 - h * h);
                float a = i * 2.39996F + age * 0.03F;
                x = Mth.cos(a) * ringRadius * r;
                y = h * r;
                z = Mth.sin(a) * ringRadius * r;
                if (i % 3 == 0) color = TEAL;
            } else {
                int part = i % 10;
                float along = fract(u * 7.31F + age * (part % 2 == 0 ? 0.004F : -0.004F));
                if (part < 4) {            // hexagon rim
                    float[] q = polygon(along, 6, age * 0.01F);
                    x = q[0] * r; y = q[1] * r;
                } else if (part < 7) {     // two counter-turning triangles
                    float[] q = polygon(along, 3, (part == 4 ? -1 : 1) * age * 0.04F);
                    x = q[0] * r * 0.62F; y = q[1] * r * 0.62F;
                    color = TEAL;
                } else {                   // energy spiralling out of the core
                    float d = fract(seed + age * 0.012F);
                    float a = i * 2.39996F + d * 3 + age * 0.02F;
                    x = Mth.cos(a) * d * r * 0.85F; y = Mth.sin(a) * d * r * 0.85F;
                    color = PALE;
                }
            }
            float scatter = (1 - t) * r * 1.8F;
            x += Mth.sin(i * 12.9F) * scatter;
            y += Mth.sin(i * 78.2F) * scatter;
            z += Mth.sin(i * 37.7F) * scatter;
            float twinkle = 0.75F + 0.25F * Mth.sin(age * 0.3F + i);
            mote(out, m, x, y, z, size * twinkle, color, (int) (alpha * t));
        }
        if (!bubble && since < 12) {
            float t = since / 12;
            ring(out, m, r * t, r * 0.08F * (1 - t), 36, 0, PALE, (int) (220 * (1 - t)));
        }
        pose.popPose();
    }

    private static float fract(float f) {
        return f - Mth.floor(f);
    }

    private static float[] polygon(float along, int sides, float turn) {
        float s = along * sides;
        int side = (int) s;
        float f = s - side;
        float a = turn + side * Mth.TWO_PI / sides;
        float b = turn + (side + 1) * Mth.TWO_PI / sides;
        return new float[] {Mth.lerp(f, Mth.cos(a), Mth.cos(b)), Mth.lerp(f, Mth.sin(a), Mth.sin(b))};
    }

    /** A small diamond of light, drawn on two planes so it shows from any side. */
    private static void mote(VertexConsumer out, Matrix4f m, float x, float y, float z,
                             float s, int[] c, int alpha) {
        float[][] flat = {{x - s, y, z}, {x, y - s, z}, {x + s, y, z}, {x, y + s, z}};
        float[][] side = {{x, y, z - s}, {x, y - s, z}, {x, y, z + s}, {x, y + s, z}};
        for (float[][] q : new float[][][] {flat, side}) {
            for (int k = 0; k < 4; k++) point(out, m, q[k], c, alpha);
            for (int k = 3; k >= 0; k--) point(out, m, q[k], c, alpha);
        }
    }

    private static void point(VertexConsumer out, Matrix4f m, float[] p, int[] c, int alpha) {
        out.vertex(m, p[0], p[1], p[2]).color(c[0], c[1], c[2], alpha).endVertex();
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
