package com.michaelsebero.manytweaks.villagers;

import net.minecraft.item.ItemStack;
import net.minecraft.village.MerchantRecipe;

/** A cheaper view of a trade. Uses are counted on the original, which is the one the villager keeps. */
final class DiscountedRecipe extends MerchantRecipe {

    private final MerchantRecipe original;

    DiscountedRecipe(MerchantRecipe original, int percent) {
        super(discount(original.getItemToBuy(), percent), discount(original.getSecondItemToBuy(), percent),
                original.getItemToSell(), original.getToolUses(), original.getMaxTradeUses());
        this.original = original;
    }

    private static ItemStack discount(ItemStack price, int percent) {
        if (price.getCount() <= 1) {
            return price;
        }
        ItemStack discounted = price.copy();
        discounted.shrink(Math.max(1, Math.round(price.getCount() * percent / 100.0F)));
        if (discounted.isEmpty()) {
            discounted.setCount(1);
        }
        return discounted;
    }

    @Override
    public int getToolUses() {
        return original.getToolUses();
    }

    @Override
    public int getMaxTradeUses() {
        return original.getMaxTradeUses();
    }

    @Override
    public void incrementToolUses() {
        original.incrementToolUses();
    }

    @Override
    public void increaseMaxTradeUses(int increment) {
        original.increaseMaxTradeUses(increment);
    }

    @Override
    public boolean isRecipeDisabled() {
        return original.isRecipeDisabled();
    }

    @Override
    public boolean getRewardsExp() {
        return original.getRewardsExp();
    }
}
