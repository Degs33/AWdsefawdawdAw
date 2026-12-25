package com.dawnward;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class WardEvents {

    /** The bubble or held ward that covers this player from the given point, or null. */
    private static WardEntity guard(ServerPlayer player, Vec3 from) {
        for (WardEntity w : WardActions.find(player, WardEntity.Mode.BUBBLE)) {
            if (from.distanceTo(w.position()) > w.radius() * 0.5) return w;
        }
        for (WardEntity w : WardActions.find(player, WardEntity.Mode.HELD)) {
            Vec3 toSource = from.subtract(player.getEyePosition()).normalize();
            // Bigger wards cover a wider arc.
            if (player.getLookAngle().dot(toSource) > 0.6 - w.radius() * 0.2) return w;
        }
        return null;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_SHIELD)) return;
        Vec3 from = event.getSource().getSourcePosition();
        if (from == null) return;
        WardEntity ward = guard(player, from);
        if (ward != null) {
            ward.ripple();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        if (!(hit.getEntity() instanceof ServerPlayer player)) return;
        Projectile p = event.getProjectile();
        WardEntity ward = guard(player, p.position().subtract(p.getDeltaMovement()));
        if (ward != null) {
            Vec3 normal = p.getDeltaMovement().normalize().reverse();
            ward.bounce(p, player, normal, p.position().add(normal.scale(0.3)));
            event.setCanceled(true);
        }
    }

    private WardEvents() {}
}
