package com.dawnward;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class Net {
    public record KeyMessage(WardActions.Action action) {}
    public record SailRequest(boolean fly, boolean boost) {}
    public record SailState(int entity, boolean flying, boolean boosting, float stamina) {}

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Dawnward.ID, "main"), () -> "2", "2"::equals, "2"::equals);

    public static void register() {
        CHANNEL.registerMessage(0, KeyMessage.class,
                (msg, buf) -> buf.writeEnum(msg.action()),
                buf -> new KeyMessage(buf.readEnum(WardActions.Action.class)),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer sender = context.get().getSender();
                        if (sender != null) WardActions.handle(sender, msg.action());
                    });
                    context.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(1, SailRequest.class,
                (msg, buf) -> { buf.writeBoolean(msg.fly()); buf.writeBoolean(msg.boost()); },
                buf -> new SailRequest(buf.readBoolean(), buf.readBoolean()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> {
                        ServerPlayer sender = context.get().getSender();
                        if (sender != null) SailServer.request(sender, msg.fly(), msg.boost());
                    });
                    context.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(2, SailState.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.entity());
                    buf.writeBoolean(msg.flying());
                    buf.writeBoolean(msg.boosting());
                    buf.writeFloat(msg.stamina());
                },
                buf -> new SailState(buf.readVarInt(), buf.readBoolean(), buf.readBoolean(), buf.readFloat()),
                (msg, context) -> {
                    context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                            () -> () -> com.dawnward.client.SailClient.receive(msg)));
                    context.get().setPacketHandled(true);
                },
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private Net() {}
}
