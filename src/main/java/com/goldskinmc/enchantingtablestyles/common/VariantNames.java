package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Variants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Stacks of the crafted looks (core.Variants). They keep the vanilla name; the tooltip's "Base" line tells them apart. */
public final class VariantNames {
    private VariantNames() {
    }

    /** Every crafted enchanting table, in the masonry list's order (for the creative tab). */
    public static List<ItemStack> enchantingTables() {
        List<ItemStack> stacks = new ArrayList<>();
        for (String stone : Variants.enchantingTableStones()) {
            ItemStack stack = new ItemStack(Items.ENCHANTING_TABLE);
            ItemPaint.set(stack, ItemPaint.of(Variants.enchantingTable(stone)));
            stacks.add(stack);
        }
        return stacks;
    }
}
