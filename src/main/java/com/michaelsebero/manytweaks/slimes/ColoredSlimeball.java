package com.michaelsebero.manytweaks.slimes;

import com.michaelsebero.manytweaks.ManyTweaks;
import com.michaelsebero.manytweaks.ManyTweaksConfig;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;

/** Dropped by dyed slimes. The metadata is that of the color. */
public final class ColoredSlimeball extends Item {

    public static final ColoredSlimeball ITEM = new ColoredSlimeball();

    private ColoredSlimeball() {
        setRegistryName(ManyTweaks.MOD_ID, "colored_slimeball");
        setTranslationKey(ManyTweaks.MOD_ID + ".colored_slimeball");
        setCreativeTab(CreativeTabs.MISC);
        setHasSubtypes(true);
    }

    @Override
    public String getTranslationKey(ItemStack stack) {
        return getTranslationKey() + "." + EnumDyeColor.byMetadata(stack.getMetadata()).getName();
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (isEnabled() && isInCreativeTab(tab)) {
            for (EnumDyeColor color : EnumDyeColor.values()) {
                items.add(new ItemStack(this, 1, color.getMetadata()));
            }
        }
    }

    private static boolean isEnabled() {
        return ManyTweaksConfig.slimeDyeing.enabled && ManyTweaksConfig.slimeDyeing.coloredSlimeballs;
    }

    public static void addRecipes() {
        OreDictionary.registerOre("slimeball", new ItemStack(ITEM, 1, OreDictionary.WILDCARD_VALUE));
        for (EnumDyeColor color : EnumDyeColor.values()) {
            GameRegistry.addSmelting(new ItemStack(ITEM, 1, color.getMetadata()), new ItemStack(Items.DYE, 1, color.getDyeDamage()), 0.1F);
        }
    }

    @Mod.EventBusSubscriber(modid = ManyTweaks.MOD_ID)
    public static final class Events {

        private Events() { }

        @SubscribeEvent
        public static void onRegisterItems(RegistryEvent.Register<Item> event) {
            event.getRegistry().register(ITEM);
        }

        @SubscribeEvent
        public static void onDrops(LivingDropsEvent event) {
            EnumDyeColor color = isEnabled() ? SlimeColors.get(event.getEntity()) : null;
            if (color == null) {
                return;
            }
            for (EntityItem drop : event.getDrops()) {
                if (drop.getItem().getItem() == Items.SLIME_BALL) {
                    drop.setItem(new ItemStack(ITEM, drop.getItem().getCount(), color.getMetadata()));
                }
            }
        }
    }
}
