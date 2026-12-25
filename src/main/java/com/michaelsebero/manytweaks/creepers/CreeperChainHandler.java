package com.michaelsebero.manytweaks.creepers;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityCreeper;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.world.ExplosionEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class CreeperChainHandler {

    private static final Field FUSE_TIME = ObfuscationReflectionHelper.findField(EntityCreeper.class, "field_82225_f");

    private CreeperChainHandler() { }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        EntityLivingBase source = event.getExplosion().getExplosivePlacedBy();
        if (event.getWorld().isRemote || !ManyTweaksConfig.creepers.enabled || !(source instanceof EntityCreeper)) {
            return;
        }
        double radius = ManyTweaksConfig.creepers.radius;
        AxisAlignedBB area = new AxisAlignedBB(source.getPosition()).grow(radius);
        Set<EntityCreeper> chained = new HashSet<>(event.getWorld().getEntitiesWithinAABB(EntityCreeper.class, area,
                creeper -> creeper.getDistanceSq(source) <= radius * radius));

        // The blast would kill nearby creepers before they could explode.
        Iterator<Entity> affected = event.getAffectedEntities().iterator();
        while (affected.hasNext()) {
            Entity entity = affected.next();
            if (entity instanceof EntityCreeper) {
                chained.add((EntityCreeper) entity);
                affected.remove();
            }
        }
        for (EntityCreeper creeper : chained) {
            if (creeper != source && creeper.isEntityAlive() && !creeper.hasIgnited()) {
                light(creeper);
            }
        }
    }

    private static void light(EntityCreeper creeper) {
        try {
            FUSE_TIME.setInt(creeper, ManyTweaksConfig.creepers.fuseTicks);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
        creeper.ignite();
    }
}
