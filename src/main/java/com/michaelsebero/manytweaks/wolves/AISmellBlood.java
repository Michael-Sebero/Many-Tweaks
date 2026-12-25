package com.michaelsebero.manytweaks.wolves;

import com.google.common.base.Predicate;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;

/** Finds hurt players from farther away than {@link AIHunt}. Sneaking and invisibility do not hide the scent. */
final class AISmellBlood extends AIHunt<EntityPlayer> {

    private final EntityWolf wolf;
    private final Predicate<EntityPlayer> filter;

    AISmellBlood(EntityWolf wolf, Predicate<EntityPlayer> filter) {
        super(wolf, EntityPlayer.class, () -> ManyTweaksConfig.wolves.attackPlayers && ManyTweaksConfig.wolves.smellBlood, filter);
        this.wolf = wolf;
        this.filter = filter;
    }

    @Override
    public boolean shouldExecute() {
        if (!isHunting() || wolf.getRNG().nextInt(10) != 0) {
            return false;
        }
        targetEntity = null;
        double nearest = Double.MAX_VALUE;
        for (EntityPlayer player : wolf.world.playerEntities) {
            double distance = wolf.getDistance(player);
            if (distance < nearest && player.getHealth() < player.getMaxHealth() && distance <= scentRange(player)
                    && player.isEntityAlive() && !player.isSpectator() && !player.capabilities.disableDamage && filter.apply(player)) {
                nearest = distance;
                targetEntity = player;
            }
        }
        return targetEntity != null;
    }

    @Override
    double getMaxDistance() {
        return Math.max(super.getMaxDistance(), ManyTweaksConfig.wolves.bloodRange);
    }

    @Override
    protected double getTargetDistance() {
        return targetEntity == null ? super.getTargetDistance() : scentRange(targetEntity);
    }

    /** Grows from the normal range at full health to the full scent range near death. */
    private static double scentRange(EntityPlayer player) {
        double normal = ManyTweaksConfig.wolves.range;
        double hurt = 1.0 - Math.min(1.0, player.getHealth() / player.getMaxHealth());
        return normal + Math.max(0.0, ManyTweaksConfig.wolves.bloodRange - normal) * hurt;
    }
}
