package com.michaelsebero.manytweaks.wolves;

import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.util.math.BlockPos;

/** Mobs find no path to a target beyond their follow range, which is 16 blocks for wolves. */
final class LongPaths {

    private static final UUID ID = UUID.fromString("5b1f0c52-7a34-4e0b-9d6e-3c1f6f0a8e27");

    private LongPaths() { }

    static void allow(EntityWolf wolf, double distance) {
        reset(wolf);
        IAttributeInstance followRange = wolf.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
        double missing = distance - followRange.getAttributeValue();
        // The search reads 8 blocks further, and would load or even generate chunks that are missing there.
        if (missing > 0.0 && wolf.world.isAreaLoaded(new BlockPos(wolf), (int) distance + 9)) {
            followRange.applyModifier(new AttributeModifier(ID, "Many Tweaks hunting", missing, 0).setSaved(false));
        }
    }

    static void reset(EntityWolf wolf) {
        wolf.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).removeModifier(ID);
    }
}
