package com.goldskinmc.enchantingtablestyles.common.compat.emi;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PartDisplays;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Shows EMI the part recipe (common.PartDisplays) as shapeless crafting, and an information page on the enchanting table
 * for the clicks. EMI finds this class by its annotation (Forge, NeoForge) or the emi entrypoint (Fabric), and only when it
 * is installed; nothing else refers to it.
 */
@EmiEntrypoint
public final class StylesEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        int count = 0;
        for (PartDisplays.Display display : PartDisplays.all()) {
            List<EmiIngredient> inputs = new ArrayList<>();
            for (ItemStack input : display.inputs()) {
                inputs.add(EmiStack.of(input));
            }
            registry.addRecipe(new EmiCraftingRecipe(inputs, EmiStack.of(display.output()), Ids.id("/" + display.id()), true));
            count++;
        }
        registry.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(new ItemStack(Items.ENCHANTING_TABLE))),
                List.of(Component.translatable("enchantingtablestyles.info.clicks"), Component.translatable("enchantingtablestyles.info.crafts"),
                        Component.translatable("enchantingtablestyles.info.back")), Ids.id("/info/enchanting_table")));
        Log.LOGGER.info("Enchanting Table Styles: {} crafts shown in EMI", count);
    }
}
