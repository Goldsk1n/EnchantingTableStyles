package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Variants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Names and stacks of the crafted looks (core.Variants). */
public final class VariantNames {
    private VariantNames() {
    }

    /** "Deepslate Enchanting Table" for a block item whose only paint is one area of masonry; null otherwise. */
    @Nullable
    public static Component of(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem block)) {
            return null;
        }
        ItemPaint paint = ItemPaint.get(stack);
        String stone = paint == null ? null : Variants.namedStone(paint.array());
        if (stone == null) {
            return null;
        }
        Component stoneName = BuiltInRegistries.BLOCK.get(Ids.vanilla(stone)).getName();
        return Component.translatable("enchantingtablestyles.variant", stoneName, block.getBlock().getName());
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
