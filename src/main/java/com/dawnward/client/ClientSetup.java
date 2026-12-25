package com.dawnward.client;

import com.dawnward.Dawnward;
import com.dawnward.Net;
import com.dawnward.WardActions.Action;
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
            if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
            KEYS.forEach((action, mapping) -> {
                while (mapping.consumeClick()) Net.CHANNEL.sendToServer(new Net.KeyMessage(action));
            });
        }
    }
}
