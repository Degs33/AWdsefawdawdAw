package com.dawnward.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Three waving ribbons of light on each side, fading from violet to mint. */
public class SailLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SailLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partial, float age,
                       float headYaw, float headPitch) {
        if (!SailClient.wearing(player) || player.isInvisible()) return;
        SailClient.Anim a = SailClient.anim(player);
        float open = Mth.lerp(partial, a.lastOpen, a.open);
        float speed = Mth.lerp(partial, a.lastSpeed, a.speed);

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.translate(0, 0.25F, 0.16F);
        Matrix4f m = pose.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        float beat = Mth.sin(age * (a.flying ? 0.35F - speed * 0.2F : 0.08F));

        for (int side = -1; side <= 1; side += 2) {
            for (int ribbon = 0; ribbon < 3; ribbon++) {
                float length = (2.4F - ribbon * 0.45F) * (0.35F + 0.65F * open);
                float angle = (0.75F - ribbon * 0.6F) * open - 0.9F * (1 - open) - 0.5F * speed
                        + beat * 0.18F * (1 - speed);
                float[] lastTop = null, lastBottom = null;
                int lastG = 0, lastR = 0, lastAlpha = 0;
                for (int i = 0; i <= 20; i++) {
                    float t = i / 20.0F;
                    float wave = Mth.sin(age * 0.2F - t * 6 + ribbon) * 0.12F * t;
                    float x = side * Mth.cos(angle) * length * t;
                    float y = -Mth.sin(angle) * length * t + 0.5F * t * t + wave;
                    float z = 0.1F + t * (0.25F + speed * 1.3F) + wave;
                    float half = 0.14F * Mth.sin(Mth.PI * (0.08F + 0.92F * t)) + 0.01F;
                    float[] top = {x, y - half, z};
                    float[] bottom = {x, y + half, z};
                    int red = (int) Mth.lerp(t, 150, 80);
                    int green = (int) Mth.lerp(t, 90, 255);
                    int alpha = (int) (190 * Math.min(1, open * 2) * (1 - t * 0.6F));
                    if (lastTop != null) {
                        float[][] q = {lastTop, top, bottom, lastBottom};
                        for (int k = 0; k < 4; k++) {
                            boolean old = k == 0 || k == 3;
                            put(out, m, q[k], old ? lastR : red, old ? lastG : green, old ? lastAlpha : alpha);
                        }
                        for (int k = 3; k >= 0; k--) {
                            boolean old = k == 0 || k == 3;
                            put(out, m, q[k], old ? lastR : red, old ? lastG : green, old ? lastAlpha : alpha);
                        }
                    }
                    lastTop = top;
                    lastBottom = bottom;
                    lastR = red;
                    lastG = green;
                    lastAlpha = alpha;
                }
            }
        }
        pose.popPose();
    }

    private static void put(VertexConsumer out, Matrix4f m, float[] p, int r, int g, int alpha) {
        out.vertex(m, p[0], p[1], p[2]).color(r, g, 235, alpha).endVertex();
    }
}
