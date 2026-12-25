package com.michaelsebero.manytweaks.wolves;

import com.google.common.base.Predicate;
import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.EnumDifficulty;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class WolfHandler {

    private WolfHandler() { }

    @SubscribeEvent
    public static void onEntityJoinWorld(EntityJoinWorldEvent event) {
        if (!event.getWorld().isRemote && event.getEntity() instanceof EntityWolf) {
            EntityWolf wolf = (EntityWolf) event.getEntity();
            Predicate<EntityPlayer> isPrey = player -> wolf.world.getDifficulty() != EnumDifficulty.PEACEFUL && !isHoldingFood(player);
            wolf.targetTasks.addTask(3, new AIHunt<>(wolf, EntityPlayer.class, () -> ManyTweaksConfig.wolves.attackPlayers, isPrey));
            wolf.targetTasks.addTask(3, new AISmellBlood(wolf, isPrey));
            wolf.targetTasks.addTask(4, new AIHunt<>(wolf, EntityAnimal.class,
                    () -> ManyTweaksConfig.wolves.attackAnimals && !WolfPack.isFull(wolf), animal -> !(animal instanceof EntityWolf)));
            wolf.targetTasks.addTask(3, new AIJoinHunt(wolf));
            wolf.tasks.addTask(7, new AIRoam(wolf));
            wolf.tasks.addTask(7, new AIFollowAlpha(wolf));
        }
    }

    /** Food also calms wolves the player provoked. */
    @SubscribeEvent
    public static void onSetAttackTarget(LivingSetAttackTargetEvent event) {
        EntityLivingBase target = event.getTarget();
        if (target == null || !(event.getEntity() instanceof EntityWolf) || event.getEntity().world.isRemote) {
            return;
        }
        EntityWolf wolf = (EntityWolf) event.getEntity();
        // Untamed wolves hunt sheep and rabbits in vanilla as well, which a full pack should not.
        boolean calm = target instanceof EntityPlayer ? isCalmedBy((EntityPlayer) target)
                : target instanceof EntityAnimal && target != wolf.getRevengeTarget() && WolfPack.isFull(wolf);
        if (!wolf.isTamed() && calm) {
            wolf.setAttackTarget(null);
        }
    }

    static boolean isCalmedBy(EntityPlayer player) {
        return ManyTweaksConfig.wolves.enabled && isHoldingFood(player);
    }

    private static boolean isHoldingFood(EntityPlayer player) {
        return isWolfFood(player.getHeldItemMainhand()) || isWolfFood(player.getHeldItemOffhand());
    }

    private static boolean isWolfFood(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.BONE || item == Items.FISH || item == Items.COOKED_FISH
                || item instanceof ItemFood && ((ItemFood) item).isWolfsFavoriteMeat();
    }
}
