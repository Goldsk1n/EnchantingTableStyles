package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The crafted looks' names: only stone tables crafted in survival are named after their stone. */
class VariantsTest {
    @Test
    void namesOnlyCraftedLooks() {
        assertEquals("deepslate", Variants.namedStone(Variants.enchantingTable("deepslate")));
        assertNull(Variants.namedStone(null));
        assertNull(Variants.namedStone(Paint.withArea(null, Paint.areaKey("cloth"), Paint.dye("red"))));
        // Dyed cloth and material corners keep the stone's name; a free colour or a second stone does not
        int[] dyedCloth = Paint.withArea(Variants.enchantingTable("blackstone"), Paint.areaKey("cloth"), Paint.dye("blue"));
        assertEquals("blackstone", Variants.namedStone(dyedCloth));
        int[] goldCorners = Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.material("gold"));
        assertEquals("blackstone", Variants.namedStone(goldCorners));
        assertNull(Variants.namedStone(Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.of(0xFF0000, Paint.Finish.STAIN))));
        assertNull(Variants.namedStone(Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.material("deepslate"))));
        assertTrue(!Variants.enchantingTableStones().contains("obsidian"));
    }
}
