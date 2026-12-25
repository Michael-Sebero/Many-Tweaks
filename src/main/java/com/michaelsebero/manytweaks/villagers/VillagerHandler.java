package com.michaelsebero.manytweaks.villagers;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntityShulker;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class VillagerHandler {

    private VillagerHandler() { }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof EntityVillager) {
            EntityVillager villager = (EntityVillager) entity;
            // One task per type, since the task checks line of sight to every entity of the class it is given.
            villager.tasks.addTask(1, new AIFleeHostile<>(villager, EntityMob.class));
            villager.tasks.addTask(1, new AIFleeHostile<>(villager, EntitySlime.class));
            villager.tasks.addTask(1, new AIFleeHostile<>(villager, EntityGhast.class));
            villager.tasks.addTask(1, new AIFleeHostile<>(villager, EntityShulker.class));
        } else if (entity instanceof IMob) {
            if (entity instanceof EntityCreature) {
                EntityCreature mob = (EntityCreature) entity;
                mob.targetTasks.addTask(2, new AITargetVillager(mob));
            } else if (entity instanceof EntityLiving) {
                EntityLiving mob = (EntityLiving) entity;
                mob.targetTasks.addTask(2, new AIFindVillager(mob));
            }
        }
    }

    static boolean attacksVillagers(Entity mob) {
        return ManyTweaksConfig.villagers.enabled && ManyTweaksConfig.villagers.mobsAttack && !isPeaceful(mob);
    }

    static boolean isPeaceful(Entity mob) {
        ResourceLocation key = EntityList.getKey(mob);
        if (key != null) {
            for (String id : ManyTweaksConfig.villagers.peacefulMobs) {
                if (key.toString().equals(id.trim())) {
                    return true;
                }
            }
        }
        return false;
    }
}
