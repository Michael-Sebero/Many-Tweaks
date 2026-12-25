package com.michaelsebero.manytweaks.slimes;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import com.michaelsebero.manytweaks.Network;
import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.DyeUtils;

@Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
public final class SlimeColors {

    private static final String COLOR = "manytweaks:color";

    private SlimeColors() { }

    /** @return the color a slime was dyed, or null */
    public static EnumDyeColor get(Entity entity) {
        return ManyTweaksConfig.slimeDyeing.enabled && isDyeable(entity) && entity.getEntityData().hasKey(COLOR)
                ? EnumDyeColor.byMetadata(entity.getEntityData().getByte(COLOR)) : null;
    }

    public static void set(EntitySlime slime, EnumDyeColor color) {
        slime.getEntityData().setByte(COLOR, (byte) color.getMetadata());
    }

    private static boolean isDyeable(Entity entity) {
        return entity instanceof EntitySlime && !(entity instanceof EntityMagmaCube);
    }

    /** Called from EntitySlime for each small slime that a big one splits into. */
    @SuppressWarnings("unused")
    public static EntitySlime inherit(EntitySlime child, EntitySlime parent) {
        EnumDyeColor color = get(parent);
        if (color != null && child != null) {
            set(child, color);
        }
        return child;
    }

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!ManyTweaksConfig.slimeDyeing.enabled || stack.isEmpty() || !isDyeable(event.getTarget()) || !event.getTarget().isEntityAlive()) {
            return;
        }
        EntitySlime slime = (EntitySlime) event.getTarget();
        EnumDyeColor color = DyeUtils.colorFromStack(stack).orElse(null);
        if (color == null || color == get(slime)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!event.getWorld().isRemote) {
            set(slime, color);
            if (ManyTweaksConfig.slimeDyeing.keepDyed) {
                slime.enablePersistence();
            }
            if (!event.getEntityPlayer().capabilities.isCreativeMode) {
                stack.shrink(1);
            }
            Network.CHANNEL.sendToAllTracking(new ColorMessage(slime.getEntityId(), color), slime);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        EnumDyeColor color = get(event.getTarget());
        if (color != null && event.getEntityPlayer() instanceof EntityPlayerMP) {
            Network.CHANNEL.sendTo(new ColorMessage(event.getTarget().getEntityId(), color), (EntityPlayerMP) event.getEntityPlayer());
        }
    }
}
