package com.goldskinmc.enchantingtablestyles.core;

/**
 * Areas found by colour where a resource pack redrew a texture (Better Enchanting Table's longer drape and its rug): the
 * masks are drawn on vanilla's pixels, so on another drawing they would paint the wrong ones. Each pixel of the pack's
 * texture takes the shade group of the nearest colour among vanilla's grouped pixels (OKLab), if it is near enough; a
 * pixel left as vanilla drew it, in the same place, keeps its own group. Colours far from every group (a pack's own
 * trim, or a cloth it drew blue) are left alone.
 */
public final class AreaByColour {
    /** How far (OKLab) a pack's pixel may be from vanilla's nearest grouped colour; vanilla's red cloth to its darkest is 0.2. */
    public static final double MAX_DISTANCE = 0.09;

    private AreaByColour() {
    }

    /**
     * Groups for {@code pixels} (0xRRGGBB, alpha in the top byte; under half alpha is no group), from {@code reference}
     * (vanilla's pixels) and {@code referenceGroups} (-1 none). With {@code sameLayout}, both are one texture at one size,
     * and a pixel equal to the reference's in its place keeps the reference's group.
     */
    public static int[] groups(int[] pixels, int[] reference, int[] referenceGroups, boolean sameLayout) {
        java.util.Map<Integer, Integer> tones = new java.util.LinkedHashMap<>();
        for (int i = 0; i < reference.length; i++) {
            if (referenceGroups[i] >= 0 && opaque(reference[i])) {
                tones.putIfAbsent(reference[i] & 0xFFFFFF, referenceGroups[i]);
            }
        }
        int[] colours = tones.keySet().stream().mapToInt(Integer::intValue).toArray();
        int[] colourGroups = tones.values().stream().mapToInt(Integer::intValue).toArray();
        double[][] labs = new double[colours.length][];
        for (int i = 0; i < colours.length; i++) {
            labs[i] = OkLab.lab(colours[i]);
        }
        int[] out = new int[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            if (!opaque(pixels[i])) {
                out[i] = -1;
            } else if (sameLayout && i < reference.length && (pixels[i] & 0xFFFFFF) == (reference[i] & 0xFFFFFF) && opaque(reference[i])) {
                out[i] = referenceGroups[i];
            } else {
                double[] lab = OkLab.lab(pixels[i] & 0xFFFFFF);
                double best = MAX_DISTANCE;
                int group = -1;
                for (int c = 0; c < labs.length; c++) {
                    double dl = lab[0] - labs[c][0];
                    double da = lab[1] - labs[c][1];
                    double db = lab[2] - labs[c][2];
                    double d = Math.sqrt(dl * dl + da * da + db * db);
                    if (d < best) {
                        best = d;
                        group = colourGroups[c];
                    }
                }
                out[i] = group;
            }
        }
        return out;
    }

    private static boolean opaque(int argb) {
        return (argb >>> 24) >= 128;
    }
}
