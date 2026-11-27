package com.goldskinmc.enchantingtablestyles.core;

/**
 * The light stain's base: a block texture greyed and lifted, so a tint over it shows its own colour on any block, dark
 * ones included, while the texture's grain stays. Pixels are in NativeImage's ABGR layout; fully transparent ones are left
 * alone and alpha is kept, so cut-outs stay cut out. Pure Java, tested without the game.
 */
public final class Lift {
    /** Where a lifted texture's average brightness sits (0-255): light enough that any tint reads true. */
    public static final double TARGET_MEAN = 208;
    /** The spread of brightness a lifted texture gets: about that of oak planks, so grain shows on flat and busy blocks alike. */
    public static final double TARGET_SPREAD = 20;
    private static final double MIN_SCALE = 0.5;
    private static final double MAX_SCALE = 2.5;

    private Lift() {
    }

    /** Lifts every pixel of a texture in place; the texture's own mean and spread set the mapping. */
    public static void lift(int[] abgr) {
        double sum = 0;
        double sumSq = 0;
        int n = 0;
        for (int p : abgr) {
            if (alpha(p) == 0) {
                continue;
            }
            double l = luminance(p);
            sum += l;
            sumSq += l * l;
            n++;
        }
        if (n == 0) {
            return;
        }
        double mean = sum / n;
        double spread = Math.sqrt(Math.max(0, sumSq / n - mean * mean));
        double scale = spread < 1e-6 ? 1 : Maths.clamp(TARGET_SPREAD / spread, MIN_SCALE, MAX_SCALE);
        for (int i = 0; i < abgr.length; i++) {
            int p = abgr[i];
            if (alpha(p) == 0) {
                continue;
            }
            int v = (int) Math.round(Maths.clamp(TARGET_MEAN + scale * (luminance(p) - mean), 40, 255));
            abgr[i] = (p & 0xFF000000) | (v << 16) | (v << 8) | v;
        }
    }

    static int alpha(int abgr) {
        return (abgr >>> 24) & 0xFF;
    }

    /** Rec. 601 luma of an ABGR pixel. */
    static double luminance(int abgr) {
        int r = abgr & 0xFF;
        int g = (abgr >> 8) & 0xFF;
        int b = (abgr >> 16) & 0xFF;
        return 0.299 * r + 0.587 * g + 0.114 * b;
    }
}
