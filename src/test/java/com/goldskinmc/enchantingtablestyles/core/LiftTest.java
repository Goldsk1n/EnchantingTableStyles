package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LiftTest {
    private static int grey(int v, int alpha) {
        return (alpha << 24) | (v << 16) | (v << 8) | v;
    }

    private static int value(int abgr) {
        return abgr & 0xFF;
    }

    @Test
    void darkTextureIsLiftedAndKeepsItsGrain() {
        // A dark oak-like texture: values 40-60
        int[] px = new int[64];
        for (int i = 0; i < px.length; i++) {
            px[i] = grey(40 + (i % 5) * 5, 255);
        }
        Lift.lift(px);
        double mean = 0;
        int min = 255;
        int max = 0;
        for (int p : px) {
            mean += value(p);
            min = Math.min(min, value(p));
            max = Math.max(max, value(p));
        }
        mean /= px.length;
        assertEquals(Lift.TARGET_MEAN, mean, 1.5);
        assertTrue(max - min >= 40, "grain kept and widened: " + min + ".." + max);
    }

    @Test
    void transparentPixelsStayAndAlphaIsKept() {
        int[] px = {grey(10, 0), grey(100, 255), grey(120, 128), grey(140, 255)};
        Lift.lift(px);
        assertEquals(grey(10, 0), px[0]);
        assertEquals(128, (px[2] >>> 24) & 0xFF);
        int v = value(px[1]);
        assertEquals(v, (px[1] >> 8) & 0xFF, "grey");
        assertEquals(v, (px[1] >> 16) & 0xFF, "grey");
    }

    @Test
    void flatTextureGoesToTheTarget() {
        int[] px = {grey(30, 255), grey(30, 255)};
        Lift.lift(px);
        assertEquals((int) Lift.TARGET_MEAN, value(px[0]));
    }
}
