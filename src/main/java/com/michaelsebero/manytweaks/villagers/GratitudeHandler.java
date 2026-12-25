package com.michaelsebero.manytweaks.villagers;

import java.util.ArrayList;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.village.MerchantTradeOffersEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class GratitudeHandler {

    private static final String VICTIM = "manytweaks:victim";
    private static final String GRATEFUL_UNTIL = "manytweaks:gratefulUntil";
    private static final long DAY = 24000L;
    private static final byte HAPPY_PARTICLES = 14;

    private GratitudeHandler() { }

    /** A mob turns on the player who hits it, so whom it was after has to be noted at the first hit. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent event) {
        if (isEnabled(event.getEntity()) && event.getEntity() instanceof EntityLiving && isPlayer(event.getSource().getTrueSource())) {
            Entity target = ((EntityLiving) event.getEntity()).getAttackTarget();
            if (target instanceof EntityVillager) {
                event.getEntity().getEntityData().setUniqueId(VICTIM, target.getUniqueID());
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        Entity killer = event.getSource().getTrueSource();
        if (!isEnabled(event.getEntity()) || !isPlayer(killer) || !event.getEntity().getEntityData().hasUniqueId(VICTIM)) {
            return;
        }
        Entity villager = ((WorldServer) killer.world).getEntityFromUuid(event.getEntity().getEntityData().getUniqueId(VICTIM));
        if (villager instanceof EntityVillager && villager.isEntityAlive()) {
            thank((EntityVillager) villager, (EntityPlayer) killer);
        }
    }

    private static void thank(EntityVillager villager, EntityPlayer player) {
        NBTTagCompound data = villager.getEntityData();
        NBTTagCompound players = data.getCompoundTag(GRATEFUL_UNTIL);
        long now = villager.world.getTotalWorldTime();
        for (String id : new ArrayList<>(players.getKeySet())) {
            if (players.getLong(id) <= now) {
                players.removeTag(id);
            }
        }
        players.setLong(player.getUniqueID().toString(), now + ManyTweaksConfig.gratefulVillagers.days * DAY);
        data.setTag(GRATEFUL_UNTIL, players);
        villager.world.setEntityState(villager, HAPPY_PARTICLES);
        villager.playSound(SoundEvents.ENTITY_VILLAGER_YES, 1.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onTradeOffers(MerchantTradeOffersEvent event) {
        if (!(event.getMerchant() instanceof EntityVillager) || event.getList() == null || event.getPlayer() == null) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getMerchant();
        if (isEnabled(villager) && isGratefulTo(villager, event.getPlayer())) {
            MerchantRecipeList offers = event.getList();
            offers.replaceAll(offer -> new DiscountedRecipe(offer, ManyTweaksConfig.gratefulVillagers.discountPercent));
        }
    }

    private static boolean isGratefulTo(EntityVillager villager, EntityPlayer player) {
        return villager.getEntityData().getCompoundTag(GRATEFUL_UNTIL).getLong(player.getUniqueID().toString())
                > villager.world.getTotalWorldTime();
    }

    private static boolean isEnabled(Entity entity) {
        return ManyTweaksConfig.gratefulVillagers.enabled && !entity.world.isRemote;
    }

    private static boolean isPlayer(Entity entity) {
        return entity instanceof EntityPlayer && !(entity instanceof FakePlayer);
    }
}
