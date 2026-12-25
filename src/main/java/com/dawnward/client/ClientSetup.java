package com.dawnward.client;

import com.dawnward.Dawnward;
import com.dawnward.Net;
import com.dawnward.WardActions.Action;
import com.dawnward.WardConfig;
import com.dawnward.WardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import java.util.EnumMap;
import java.util.Map;

public final class ClientSetup {
    private static final Map<Action, KeyMapping> KEYS = new EnumMap<>(Action.class);

    private static final KeyMapping FLY = new KeyMapping("key.dawnward.fly",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.dawnward");
    private static final KeyMapping DESCEND = new KeyMapping("key.dawnward.descend",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, "key.categories.dawnward");

    private static void key(Action action, int code) {
        KEYS.put(action, new KeyMapping("key.dawnward." + action.name().toLowerCase(java.util.Locale.ROOT),
                InputConstants.Type.KEYSYM, code, "key.categories.dawnward"));
    }

    static {
        key(Action.THROW, GLFW.GLFW_KEY_R);
        key(Action.PLACE, GLFW.GLFW_KEY_G);
        key(Action.GROW, GLFW.GLFW_KEY_UP);
        key(Action.SHRINK, GLFW.GLFW_KEY_DOWN);
        key(Action.BUBBLE, GLFW.GLFW_KEY_B);
        key(Action.MOVE, GLFW.GLFW_KEY_H);
        key(Action.DISMISS, GLFW.GLFW_KEY_J);
    }

    @Mod.EventBusSubscriber(modid = Dawnward.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            KEYS.values().forEach(event::register);
            event.register(FLY);
            event.register(DESCEND);
        }

        @SubscribeEvent
        public static void particles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(Dawnward.MOTE.get(), MoteParticle.Provider::new);
            event.registerSpriteSet(Dawnward.FOAM.get(), sprites -> {
                MoteParticle.Provider base = new MoteParticle.Provider(sprites);
                return (type, level, x, y, z, dx, dy, dz) ->
                        base.createParticle(type, level, x, y, z, dx, dy, dz).scale(2.5F);
            });
        }

        @SubscribeEvent
        public static void layers(EntityRenderersEvent.AddLayers event) {
            for (String skin : event.getSkins()) {
                PlayerRenderer renderer = event.getSkin(skin);
                if (renderer != null) {
                    renderer.addLayer(new SailLayer(renderer));
                    renderer.addLayer(new HoseLayer(renderer));
                }
            }
        }

        @SubscribeEvent
        public static void overlay(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("stamina", (gui, graphics, partial, width, height) -> {
                Player p = Minecraft.getInstance().player;
                if (p == null || Minecraft.getInstance().options.hideGui || !SailClient.wearing(p)
                        || !WardConfig.STAMINA.get() || p.isCreative()) return;
                int x = width / 2 + 100, y = height - 14;
                graphics.fill(x - 1, y - 1, x + 61, y + 5, 0x90000000);
                graphics.fill(x, y, x + (int) (60 * SailClient.stamina), y + 4, 0xFF60E8C0);
            });
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(Dawnward.WARD.get(), WardRenderer::new);
        }
    }

    @Mod.EventBusSubscriber(modid = Dawnward.ID, value = Dist.CLIENT)
    public static final class ForgeBus {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            Minecraft mc = Minecraft.getInstance();
            if (event.phase != TickEvent.Phase.END || mc.player == null) return;
            KEYS.forEach((action, mapping) -> {
                while (mapping.consumeClick()) Net.CHANNEL.sendToServer(new Net.KeyMessage(action));
            });
            while (FLY.consumeClick()) SailClient.toggle(mc.player);
            SailClient.animate();
        }

        @SubscribeEvent
        public static void move(TickEvent.PlayerTickEvent event) {
            if (event.phase == TickEvent.Phase.START && event.side.isClient()
                    && event.player == Minecraft.getInstance().player) {
                SailClient.physics(Minecraft.getInstance().player, DESCEND.isDown());
            }
        }

        /** Scatters a ward into motes when it vanishes. */
        @SubscribeEvent
        public static void leave(EntityLeaveLevelEvent event) {
            if (!event.getLevel().isClientSide() || !(event.getEntity() instanceof WardEntity ward)) return;
            for (int i = 0; i < 90; i++) {
                double a = i * 2.4, d = ward.radius() * Math.sqrt(i / 90.0);
                double yaw = Math.toRadians(ward.getYRot());
                double side = Math.cos(a) * d;
                event.getLevel().addParticle(Dawnward.MOTE.get(),
                        ward.getX() + Math.cos(yaw) * side, ward.getY() + Math.sin(a) * d,
                        ward.getZ() + Math.sin(yaw) * side,
                        Math.cos(a) * 0.08, Math.sin(a) * 0.08, Math.sin(i) * 0.08);
            }
        }

        @SubscribeEvent
        public static void lean(RenderPlayerEvent.Pre event) {
            Player p = event.getEntity();
            SailClient.Anim a = SailClient.anim(p);
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            if (!a.flying) return;
            float partial = event.getPartialTick();
            float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
            pose.translate(0, 0.9, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-yaw));
            pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partial, a.lastSpeed, a.speed) * 65));
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, a.lastBank, a.bank)));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0, -0.9, 0);
        }

        @SubscribeEvent
        public static void unlean(RenderPlayerEvent.Post event) {
            event.getPoseStack().popPose();
        }

        @SubscribeEvent
        public static void roll(ViewportEvent.ComputeCameraAngles event) {
            Player p = Minecraft.getInstance().player;
            if (p == null || Minecraft.getInstance().options.getCameraType().isFirstPerson()) return;
            SailClient.Anim a = SailClient.anim(p);
            event.setRoll(event.getRoll() + Mth.lerp((float) event.getPartialTick(), a.lastBank, a.bank) * 0.25F);
        }

        @SubscribeEvent
        public static void fov(ComputeFovModifierEvent event) {
            SailClient.Anim a = SailClient.anim(event.getPlayer());
            if (a.flying && a.boosting) event.setNewFovModifier(event.getNewFovModifier() * 1.15F);
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            SailClient.clear();
        }
    }
}
