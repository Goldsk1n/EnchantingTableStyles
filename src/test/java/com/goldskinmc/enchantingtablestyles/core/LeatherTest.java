package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Against the offline preview of the approved look ("B", Nov 26): the book cover's tones in red, black, white and pink. */
class LeatherTest {
    private static final int COVER = 0x774E22;
    private static final int LINING = 0xC58439;
    /** The cover's tones (main, mid, edge) and the lining's (dark edge, edge, main). */
    private static final int[] OUTSIDE = {0x774E22, 0x875622, 0xA76E2D};
    private static final int[] INSIDE = {0x774E22, 0xA76E2D, 0xC58439};
    private static final int BROWN = 0x694328;

    private static void near(int expected, int actual) {
        for (int shift = 0; shift <= 16; shift += 8) {
            int e = (expected >> shift) & 0xFF;
            int a = (actual >> shift) & 0xFF;
            assertTrue(Math.abs(e - a) <= 2, String.format("expected #%06X, got #%06X", expected, actual));
        }
    }

    private static void check(int leather, int outMain, int outEdge, int liningDark, int liningEdge, int liningMain) {
        int[] out = Leather.dye(OUTSIDE, COVER, COVER, leather, BROWN, 1.0, 1.0);
        near(outMain, out[0]);
        near(outEdge, out[2]);
        int[] in = Leather.dye(INSIDE, COVER, LINING, leather, BROWN, 0.78, 0.8);
        near(liningDark, in[0]);
        near(liningEdge, in[1]);
        near(liningMain, in[2]);
    }

    @Test
    void matchesThePreview() {
        check(0x8E251E, 0x95271F, 0xC5332A, 0x89312B, 0xB64139, 0xC85851);
        check(0x17171A, 0x1B1B1E, 0x242429, 0x1B1B1E, 0x252528, 0x2B2B30);
        check(0xC9CECD, 0xCDD2D1, 0xECEEEE, 0x909997, 0xAFB5B4, 0xC5C9C8);
        check(0xC47089, 0xC6768E, 0xD89FB0, 0xB87186, 0xCC98A8, 0xDAB4BF);
    }

    @Test
    void theReferenceDyeGivesTheToneItsOwnDepth() {
        int[] out = Leather.dye(OUTSIDE, COVER, COVER, BROWN, BROWN, 1.0, 1.0);
        assertEquals(Shade.hls(COVER)[1], Shade.hls(out[0])[1], 0.01);
    }

    @Test
    void leatherMainIsTheTintedMostCommonGrey() {
        assertEquals(0x694328, Leather.main(new int[] {0xCECECE, 0xCECECE, 0x808080}, "brown"));
    }

    @Test
    void nearestDyeOfABookColour() {
        assertEquals("blue", Leather.nearestDye(0x3C44AA));
        assertEquals("red", Leather.nearestDye(0xB02E26));
        assertEquals("red", Leather.nearestDye(0xA83030));
        assertEquals("white", Leather.nearestDye(0xFFFFFF));
        assertEquals("black", Leather.nearestDye(0x101010));
        assertEquals("light_blue", Leather.nearestDye(0x40B0E0));
    }
}
