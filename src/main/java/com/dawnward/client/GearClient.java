package com.dawnward.client;

import com.dawnward.Content;
import com.dawnward.Dawnward;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

public final class GearClient {
    @Mod.EventBusSubscriber(modid = Dawnward.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(Content.ORB.get(), c -> new ThrownItemRenderer<>(c, 1.5F, true));
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) renderer.addLayer(new GearLayer(renderer));
            }
        }
    }

    @Mod.EventBusSubscriber(modid = Dawnward.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        /** Hover board, magnet boots and kite movement. */
        @SubscribeEvent
        public static void move(TickEvent.PlayerTickEvent event) {
            LocalPlayer p = Minecraft.getInstance().player;
            if (event.phase != TickEvent.Phase.START || event.player != p || p.isSpectator()
                    || SailClient.anim(p).flying) return;
            Vec3 v = p.getDeltaMovement();
            if (p.getItemBySlot(EquipmentSlot.FEET).is(Content.HOVERBOARD.get())) {
                BlockHitResult ground = p.level().clip(new ClipContext(p.position(), p.position().add(0, -1.6, 0),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
                if (ground.getType() == HitResult.Type.BLOCK) {
                    double height = p.getY() - ground.getLocation().y;
                    double y = p.input.jumping ? 0.42 : (0.8 - height) * 0.3 + 0.04;
                    Vec3 forward = Vec3.directionFromRotation(0, p.getYRot()).scale(p.input.forwardImpulse * 0.09);
                    p.setDeltaMovement(v.x * 1.02 + forward.x, y, v.z * 1.02 + forward.z);
                }
            } else if (p.getItemBySlot(EquipmentSlot.FEET).is(Content.MAGNET_BOOTS.get()) && p.horizontalCollision) {
                double y = p.input.shiftKeyDown ? 0.08 : p.input.forwardImpulse > 0 ? 0.25 : -0.05;
                p.setDeltaMovement(v.x, y, v.z);
            } else if ((p.getMainHandItem().is(Content.KITE.get()) || p.getOffhandItem().is(Content.KITE.get()))
                    && !p.onGround() && !p.isInWater() && v.y < 0) {
                Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
                p.setDeltaMovement(v.x * 0.92 + look.x * 0.06, Math.max(v.y, -0.08), v.z * 0.92 + look.z * 0.06);
            }
        }
    }

    private GearClient() {}
}
