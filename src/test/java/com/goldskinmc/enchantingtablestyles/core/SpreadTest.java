package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SpreadTest {
    @Test
    void wideEnoughIsUnchanged() {
        int[] gold = {0xB88023, 0xF9B917, 0xFFD83C, 0xFFEC52, 0xFFFFE1};
        assertArrayEquals(gold, Spread.spread(gold, 50));
        assertArrayEquals(new int[] {0x808080}, Spread.spread(new int[] {0x808080}, 101));
    }

    @Test
    void narrowIsSpreadToTheSpanKeepingChroma() {
        int[] greys = {0xB0B0B0, 0xC0C0C0, 0xD0D0D0, 0xE0E0E0, 0xF0F0F0};
        int[] out = Spread.spread(greys, 101);
        assertEquals(101, Spread.luma(out[4]) - Spread.luma(out[0]), 1.5);
        for (int c : out) {
            assertEquals((c >> 16) & 0xFF, c & 0xFF, "grey stays grey");
        }
        int tinted = Spread.spread(new int[] {0xD9D4C8, 0xF0ECE6}, 101)[0];
        int chromaBefore = 0xD9 - 0xC8;
        int chromaAfter = ((tinted >> 16) & 0xFF) - (tinted & 0xFF);
        assertEquals(chromaBefore, chromaAfter, 1, "colour strength kept");
    }

    @Test
    void darkestKeepsItsFloorAndLightestStaysWhite() {
        int[] lapis = {0x1F3A8A, 0x24429A, 0x284C9E, 0x2C56A6, 0x3366AE};
        int[] out = Spread.spread(lapis, 101);
        assertTrue(Spread.luma(out[0]) >= Spread.luma(lapis[0]) * Spread.DARK_FLOOR - 1, "no black rim");
        int[] light = {0xE0E0E0, 0xFAFAFA};
        int[] lo = Spread.spread(light, 101);
        assertEquals(0xFFFFFF, lo[1]);
    }
}
