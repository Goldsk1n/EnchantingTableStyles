package com.goldskinmc.enchantingtablestyles.core;

/**
 * A material swap's contrast ("S2", Nov 26, 2026): where the colours a material gave an area span less brightness than the
 * area has as drawn, their brightness is spread to the area's own span by adding grey, so hue and colour strength stay
 * as the material's block has them. The darkest keeps at least {@link #DARK_FLOOR} of its brightness (else lapis and
 * netherite got black rims), the lightest at most white. See paintworks-spike/docs/regions-format.md.
 */
public final class Spread {
    /** The darkest colour keeps at least this share of its brightness. */
    public static final double DARK_FLOOR = 0.6;

    private Spread() {
    }

    /** Brightness as the format measures it (Rec. 601 luma, 0-255) of 0xRRGGBB. */
    public static double luma(int rgb) {
        return 0.299 * ((rgb >> 16) & 0xFF) + 0.587 * ((rgb >> 8) & 0xFF) + 0.114 * (rgb & 0xFF);
    }

    /**
     * The colours (0xRRGGBB, distinct, sorted darkest first) spread to {@code span}; returned in the same order. Unchanged
     * when there are fewer than two or they already span as much.
     */
    public static int[] spread(int[] colours, double span) {
        int m = colours.length;
        int[] out = colours.clone();
        if (m < 2) {
            return out;
        }
        double[] l = new double[m];
        double mean = 0;
        for (int i = 0; i < m; i++) {
            l[i] = luma(colours[i]);
            mean += l[i];
        }
        mean /= m;
        double own = l[m - 1] - l[0];
        if (own <= 1e-6 || own >= span) {
            return out;
        }
        double f = span / own;
        double[] t = new double[m];
        for (int i = 0; i < m; i++) {
            t[i] = mean + (l[i] - mean) * f;
        }
        if (t[0] < l[0] * DARK_FLOOR) {
            // Anchor the darkest at its floor and spread upward
            for (int i = 0; i < m; i++) {
                t[i] = l[0] * DARK_FLOOR + (l[i] - l[0]) * f;
            }
        }
        if (t[m - 1] > 255) {
            // Keep the lightest at white and spread downward
            for (int i = 0; i < m; i++) {
                t[i] = 255 - (l[m - 1] - l[i]) * f;
            }
        }
        for (int i = 0; i < m; i++) {
            double add = t[i] - l[i];
            int r = channel(((colours[i] >> 16) & 0xFF) + add);
            int g = channel(((colours[i] >> 8) & 0xFF) + add);
            int b = channel((colours[i] & 0xFF) + add);
            out[i] = (r << 16) | (g << 8) | b;
        }
        return out;
    }

    private static int channel(double v) {
        return (int) Maths.clamp(Math.round(v), 0, 255);
    }
}
