package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.MaterialParts;
import com.goldskinmc.enchantingtablestyles.core.Variants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The part recipe's crafts for recipe viewers (JEI, EMI), which cannot list a special recipe by themselves: every dye on
 * the cloth and the cover, every material on the corners, every stone on the base, and one way back for each part. Each
 * result comes from {@link DyeParts#craft} on those very inputs, so what a viewer shows is what crafting gives, and a part
 * the pack switched off shows nothing.
 */
public final class PartDisplays {
    /** One craft: the grid's items (shapeless) and what comes out. */
    public record Display(String id, List<ItemStack> inputs, ItemStack output) {
    }

    private PartDisplays() {
    }

    public static List<Display> all() {
        List<Display> out = new ArrayList<>();
        ItemStack table = new ItemStack(Items.ENCHANTING_TABLE);
        ItemStack book = new ItemStack(Items.BOOK);
        for (DyeColor colour : DyeColor.values()) {
            add(out, "cloth/" + colour.getName(), table, dye(colour));
        }
        for (DyeColor colour : DyeColor.values()) {
            add(out, "cover/" + colour.getName(), table, book, dye(colour));
        }
        for (String item : MaterialParts.ITEMS) {
            add(out, "corners/" + item, table, vanilla(item));
        }
        for (String stone : Variants.enchantingTableStones()) {
            add(out, "base/" + stone, table, vanilla(stone));
        }
        // The ways back to the vanilla look, each from a styled table
        ItemStack blueCloth = DyeParts.craft(List.of(table, dye(DyeColor.BLUE)));
        ItemStack blueCover = DyeParts.craft(List.of(table, book, dye(DyeColor.BLUE)));
        ItemStack goldCorners = DyeParts.craft(List.of(table, vanilla("gold_ingot")));
        ItemStack deepslate = DyeParts.craft(List.of(table, vanilla("deepslate")));
        if (blueCloth != null) {
            add(out, "cloth/back", blueCloth, dye(DyeColor.RED));
        }
        if (blueCover != null) {
            add(out, "cover/back", blueCover, book, dye(DyeColor.BROWN));
        }
        if (goldCorners != null) {
            add(out, "corners/back", goldCorners, vanilla("diamond"));
        }
        if (deepslate != null) {
            add(out, "base/back", deepslate, vanilla("obsidian"));
        }
        return out;
    }

    private static void add(List<Display> out, String id, ItemStack... inputs) {
        ItemStack result = DyeParts.craft(List.of(inputs));
        if (result != null) {
            out.add(new Display(id, List.of(inputs), result));
        }
    }

    private static ItemStack dye(DyeColor colour) {
        return new ItemStack(DyeItem.byColor(colour));
    }

    private static ItemStack vanilla(String item) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Ids.vanilla(item)));
    }
}
