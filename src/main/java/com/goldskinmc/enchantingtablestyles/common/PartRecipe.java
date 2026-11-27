package com.goldskinmc.enchantingtablestyles.common;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
//? if >=1.21 {
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.crafting.CraftingInput;
//?} else {
/*import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
*///?}

/**
 * The crafting recipe around {@link DyeParts#craft}: one recipe for every dye, material and stone on the enchanting table
 * (data/enchantingtablestyles/recipe/part.json, type enchantingtablestyles:part). Each loader registers {@link #SERIALIZER}.
 */
public final class PartRecipe extends CustomRecipe {
    /** Set by the loader when it registers the serializer. */
    public static RecipeSerializer<PartRecipe> SERIALIZER;

    //? if >=26 {
    /*private static final PartRecipe INSTANCE = new PartRecipe();

    // 26.x: a recipe without fields, its serializer a unit codec
    public static RecipeSerializer<PartRecipe> serializer() {
        return new RecipeSerializer<>(com.mojang.serialization.MapCodec.unit(INSTANCE),
                net.minecraft.network.codec.StreamCodec.unit(INSTANCE));
    }

    public PartRecipe() {
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return DyeParts.craft(input.items()) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack out = DyeParts.craft(input.items());
        return out == null ? ItemStack.EMPTY : out;
    }

    @Override
    public RecipeSerializer<PartRecipe> getSerializer() {
        return SERIALIZER;
    }
    *///?} else if >=1.21 {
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
    //?} else {
    /*public PartRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return DyeParts.craft(input.getItems()) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack out = DyeParts.craft(input.getItems());
        return out == null ? ItemStack.EMPTY : out;
    }
    *///?}

    //? if <26 {
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
    //?}
}
