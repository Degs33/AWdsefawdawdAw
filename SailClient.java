package com.dawnward.client;

import com.dawnward.Dawnward;
import com.dawnward.Net;
import com.dawnward.WardConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Flight physics for the local player, plus animation state for everyone. */
public final class SailClient {
    public static final class Anim {
        public boolean flying, boosting;
        public float open, lastOpen, speed, lastSpeed, bank, lastBank;
    }

    private static final Map<Integer, Anim> ANIMS = new HashMap<>();
    private static Vec3 velocity = Vec3.ZERO;
    private static int flightTicks;
    private static boolean boostSent;
    public static float stamina = 1;

    public static Anim anim(Player p) {
        return ANIMS.computeIfAbsent(p.getId(), id -> new Anim());
    }

    public static boolean wearing(Player p) {
        return p.getItemBySlot(EquipmentSlot.CHEST).is(Dawnward.SAILS.get());
    }

    public static void clear() {
        ANIMS.clear();
        stamina = 1;
    }

    public static void receive(Net.SailState msg) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Anim a = ANIMS.computeIfAbsent(msg.entity(), id -> new Anim());
        if (mc.player != null && msg.entity() == mc.player.getId()) {
            stamina = msg.stamina();
            if (a.flying && !msg.flying()) flightTicks = 0;
            // The local player controls its own boost flag.
            a.flying = msg.flying();
        } else {
            a.flying = msg.flying();
            a.boosting = msg.boosting();
        }
    }

    public static void toggle(LocalPlayer p) {
        Anim a = anim(p);
        if (a.flying) {
            a.flying = false;
            Net.CHANNEL.sendToServer(new Net.SailRequest(false, false));
        } else if (wearing(p) && !p.isPassenger() && !p.isSpectator() && stamina >= 0.1F) {
            a.flying = true;
            flightTicks = 0;
            boostSent = false;
            velocity = p.getDeltaMovement().add(0, 0.9, 0);
            Net.CHANNEL.sendToServer(new Net.SailRequest(true, false));
        }
    }

    /** Runs before the player moves each tick. */
    public static void physics(LocalPlayer p, boolean descend) {
        Anim a = anim(p);
        if (!a.flying) return;
        flightTicks++;
        if (flightTicks > 10 && p.onGround()) {
            toggle(p);
            return;
        }
        if (p.horizontalCollision) velocity = velocity.multiply(0.2, 1, 0.2);
        if (p.verticalCollision && !p.onGround()) velocity = velocity.multiply(1, 0, 1);

        Minecraft mc = Minecraft.getInstance();
        Vec3 look = p.getLookAngle();
        Vec3 right = Vec3.directionFromRotation(0, p.getYRot() + 90);
        float forward = p.input.forwardImpulse;
        float strafe = -p.input.leftImpulse;
        boolean boost = mc.options.keyShift.isDown() && flightTicks > 5;
        double speed = velocity.length();

        // Steer by turning momentum toward the camera, so dives carry into climbs.
        if (forward > 0 && speed > 0.15) {
            velocity = velocity.scale(0.9).add(look.scale(speed * 0.1));
        }
        velocity = velocity.add(look.scale(Math.max(0, forward) * 0.045))
                .add(right.scale(strafe * 0.035));
        if (forward < 0) velocity = velocity.scale(0.92);
        if (forward > 0 && look.y < -0.3) velocity = velocity.add(look.scale(-look.y * 0.04));
        if (boost) velocity = velocity.add(look.scale(0.11));

        if (mc.options.keyJump.isDown()) {
            velocity = velocity.add(0, 0.08, 0);
        } else if (descend) {
            velocity = velocity.add(0, -0.08, 0);
        } else if (forward == 0 && strafe == 0) {
            velocity = new Vec3(velocity.x * 0.94, Mth.lerp(0.15, velocity.y, -0.02), velocity.z * 0.94);
        } else {
            velocity = velocity.add(0, -0.008, 0);
        }
        velocity = velocity.scale(0.965);
        double max = WardConfig.FLIGHT_SPEED.get();
        if (velocity.length() > max) velocity = velocity.normalize().scale(max);
        p.setDeltaMovement(velocity);

        a.boosting = boost;
        if (boost != boostSent) {
            boostSent = boost;
            Net.CHANNEL.sendToServer(new Net.SailRequest(true, boost));
        }
    }

    public static void animate() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        for (Player p : mc.level.players()) {
            Anim a = anim(p);
            a.lastOpen = a.open;
            a.lastSpeed = a.speed;
            a.lastBank = a.bank;
            float target = !wearing(p) ? 0 : a.flying ? 1 : 0.35F;
            a.open = Mth.lerp(0.15F, a.open, target);
            double dx = p.getX() - p.xo, dy = p.getY() - p.yo, dz = p.getZ() - p.zo;
            float moved = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            a.speed = Mth.lerp(0.2F, a.speed, a.flying ? Math.min(1, moved / 1.2F) : 0);
            float turn = Mth.wrapDegrees(p.getYRot() - p.yRotO);
            a.bank = Mth.lerp(0.15F, a.bank, a.flying ? Mth.clamp(turn * 3, -35, 35) : 0);

            if (a.flying) {
                int count = a.boosting ? 4 : a.speed > 0.4F ? 2 : p.tickCount % 3 == 0 ? 1 : 0;
                Vec3 back = Vec3.directionFromRotation(0, p.yBodyRot).scale(-0.4);
                for (int i = 0; i < count; i++) {
                    mc.level.addParticle(Dawnward.MOTE.get(),
                            p.getRandomX(2.0) + back.x, p.getY() + 0.6 + p.getRandom().nextDouble(),
                            p.getRandomZ(2.0) + back.z, -dx * 0.1, -0.01, -dz * 0.1);
                }
            }
        }
    }

    private SailClient() {}
}
