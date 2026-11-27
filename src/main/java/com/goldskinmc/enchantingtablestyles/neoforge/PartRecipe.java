package com.goldskinmc.enchantingtablestyles.neoforge;

import com.goldskinmc.enchantingtablestyles.common.DyeParts;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** NeoForge's crafting recipe around {@link DyeParts#craft}: one recipe for every dye, material and block with parts. */
public final class PartRecipe extends CustomRecipe {
    public PartRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return DyeParts.craft(input.items()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack out = DyeParts.craft(input.items());
        return out == null ? ItemStack.EMPTY : out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return EnchantingTableStyles.PART.get();
    }
}
