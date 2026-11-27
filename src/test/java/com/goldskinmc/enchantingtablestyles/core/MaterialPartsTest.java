package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MaterialPartsTest {
    private static final MaterialParts.Part CORNERS = MaterialParts.of("enchanting_table");

    @Test
    void everyMaterialHasOneItem() {
        assertEquals(Paint.MATERIALS.size(), MaterialParts.ITEMS.size());
        assertEquals("gold", MaterialParts.materialOf("gold_ingot"));
        assertEquals("lapis", MaterialParts.materialOf("lapis_lazuli"));
        assertNull(MaterialParts.materialOf("gold_block"));
    }

    @Test
    void swapsThePartAndKeepsTheRest() {
        int[] gold = MaterialParts.swapped(Variants.enchantingTable("deepslate"), CORNERS, "gold");
        assertEquals(Paint.material("gold"), Paint.area(gold, Paint.areaKey("corners")));
        assertEquals(Paint.material("deepslate"), Paint.area(gold, Paint.areaKey(Variants.BASE_AREA)));
    }

    @Test
    void ownMaterialTakesThePaintOff() {
        int[] back = MaterialParts.swapped(MaterialParts.swapped(null, CORNERS, "emerald"), CORNERS, "diamond");
        assertTrue(Paint.bare(back));
        int[] gold = MaterialParts.swapped(null, CORNERS, "gold");
        assertSame(gold, MaterialParts.swapped(gold, CORNERS, "gold"));
        assertNull(MaterialParts.swapped(null, CORNERS, "diamond"));
    }

    @Test
    void stonesSwapTheBase() {
        MaterialParts.Part base = MaterialParts.stonePartOf("enchanting_table");
        assertEquals("deepslate", MaterialParts.stoneOf("deepslate"));
        assertEquals("obsidian", MaterialParts.stoneOf("obsidian"));
        assertNull(MaterialParts.stoneOf("dirt"));
        int[] dressed = MaterialParts.swapped(Dyeable.dyed(null, Dyeable.of("enchanting_table"), "blue"), CORNERS, "gold");
        int[] black = MaterialParts.swapped(dressed, base, "blackstone");
        assertEquals(Variants.enchantingTable("blackstone")[Paint.FACES + 1], Paint.area(black, Paint.areaKey(Variants.BASE_AREA)));
        assertEquals(Paint.dye("blue"), Paint.area(black, Paint.areaKey("cloth")));
        assertEquals(Paint.material("gold"), Paint.area(black, Paint.areaKey("corners")));
        assertEquals(Paint.NONE, Paint.area(MaterialParts.swapped(black, base, "obsidian"), Paint.areaKey(Variants.BASE_AREA)));
    }
}
