package com.michaelsebero.manytweaks.endermen;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class EndermanHandler {

    private EndermanHandler() { }

    @SubscribeEvent
    public static void onJoinWorld(EntityJoinWorldEvent event) {
        if (event.getEntity() instanceof EntityEnderman && !event.getWorld().isRemote) {
            EntityEnderman enderman = (EntityEnderman) event.getEntity();
            // Before attacking, which has priority 2.
            enderman.tasks.addTask(1, new AIFleeCat(enderman));
            enderman.targetTasks.addTask(0, new AICalmedByCat(enderman));
        }
    }

    private static final class AIFleeCat extends EntityAIAvoidEntity<EntityOcelot> {

        AIFleeCat(EntityEnderman enderman) {
            super(enderman, EntityOcelot.class, 8.0F, 1.0, 1.3);
        }

        @Override
        public boolean shouldExecute() {
            return ManyTweaksConfig.scaredEndermen.enabled && super.shouldExecute();
        }
    }
}
