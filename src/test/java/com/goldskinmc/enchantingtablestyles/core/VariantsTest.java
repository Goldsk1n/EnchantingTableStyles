package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The crafted looks: every stone but obsidian, each filling only the base. */
class VariantsTest {
    @Test
    void stoneTablesFillTheBase() {
        assertTrue(!Variants.enchantingTableStones().contains("obsidian"));
        int[] deepslate = Variants.enchantingTable("deepslate");
        assertEquals(Paint.FACES + 2, deepslate.length);
        assertEquals(Paint.areaKey(Variants.BASE_AREA), deepslate[Paint.FACES]);
        assertEquals(Paint.material("deepslate"), deepslate[Paint.FACES + 1]);
    }
}
