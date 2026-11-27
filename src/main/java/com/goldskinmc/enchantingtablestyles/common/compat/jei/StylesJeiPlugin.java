package com.goldskinmc.enchantingtablestyles.common.compat.jei;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PartDisplays;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
//? if >=1.21 {
import net.minecraft.world.item.crafting.RecipeHolder;
//?}

/**
 * Shows JEI the part recipe, which as a special recipe it cannot list by itself: each craft as plain shapeless crafting
 * (common.PartDisplays), and an information page on the enchanting table for the clicks. JEI finds this class by its
 * annotation (Forge, NeoForge) or the jei_mod_plugin entrypoint (Fabric), and only when it is installed; nothing else
 * refers to it.
 */
@JeiPlugin
public final class StylesJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID = Ids.id("jei");
    /** For the developer's checks only (opening the table's recipes). */
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        //? if >=1.21 {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        //?} else {
        /*List<CraftingRecipe> recipes = new ArrayList<>();
        *///?}
        for (PartDisplays.Display display : PartDisplays.all()) {
            NonNullList<Ingredient> ingredients = NonNullList.create();
            for (ItemStack input : display.inputs()) {
                ingredients.add(exactly(input));
            }
            //? if >=26 {
            /*recipes.add(new RecipeHolder<>(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,
                    Ids.id("jei/" + display.id())), new ShapelessRecipe(new net.minecraft.world.item.crafting.Recipe.CommonInfo(false),
                    new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, "enchantingtablestyles"),
                    net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(display.output()), ingredients)));
            *///?} else if >=1.21 {
            recipes.add(new RecipeHolder<>(Ids.id("jei/" + display.id()),
                    new ShapelessRecipe("enchantingtablestyles", CraftingBookCategory.MISC, display.output(), ingredients)));
            //?} else {
            /*recipes.add(new ShapelessRecipe(Ids.id("jei/" + display.id()), "enchantingtablestyles", CraftingBookCategory.MISC, display.output(),
                    ingredients));
            *///?}
        }
        registration.addRecipes(RecipeTypes.CRAFTING, recipes);
        registration.addIngredientInfo(new ItemStack(Items.ENCHANTING_TABLE), VanillaTypes.ITEM_STACK,
                Component.translatable("enchantingtablestyles.info.clicks"), Component.translatable("enchantingtablestyles.info.crafts"),
                Component.translatable("enchantingtablestyles.info.back"));
        Log.LOGGER.info("Enchanting Table Styles: {} crafts shown in JEI", recipes.size());
    }

    /** The stack as an ingredient with its paint, so a styled table shows as styled (each loader has its own kind). */
    private static Ingredient exactly(ItemStack input) {
        //? if neoforge && >=26 {
        /*return input.getComponentsPatch().isEmpty() ? Ingredient.of(input.getItem())
                : net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false, input);
        *///?} else if neoforge {
        return input.getComponentsPatch().isEmpty() ? Ingredient.of(input) : net.neoforged.neoforge.common.crafting.DataComponentIngredient.of(false, input);
        //?} else if fabric && >=26 {
        /*return input.getComponentsPatch().isEmpty() ? Ingredient.of(input.getItem())
                : net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients.components(input);
        *///?} else if fabric {
        /*return input.getComponentsPatch().isEmpty() ? Ingredient.of(input)
                : net.fabricmc.fabric.api.recipe.v1.ingredient.DefaultCustomIngredients.components(input);
        *///?} else {
        /*return input.hasTag() ? net.minecraftforge.common.crafting.StrictNBTIngredient.of(input) : Ingredient.of(input);
        *///?}
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    /** For checks: opens JEI on the enchanting table's recipes (client thread); false when JEI has no runtime yet. */
    public static boolean showTable() {
        if (runtime == null) {
            return false;
        }
        runtime.getRecipesGui().show(runtime.getJeiHelpers().getFocusFactory()
                .createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, new ItemStack(Items.ENCHANTING_TABLE)));
        return true;
    }
}
