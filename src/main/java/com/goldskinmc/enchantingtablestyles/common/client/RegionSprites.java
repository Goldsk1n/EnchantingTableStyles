package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.core.AreaByColour;
import com.goldskinmc.enchantingtablestyles.core.Lift;
import com.goldskinmc.enchantingtablestyles.core.Leather;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.core.Shade;
import com.goldskinmc.enchantingtablestyles.core.Spread;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
//? if <26
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jetbrains.annotations.Nullable;

/**
 * Paint areas ({@code docs/regions-format.md}): an atlas source (type {@code enchantingtablestyles:regions}, in the block atlas) that
 * reads every mask under {@code assets/enchantingtablestyles/regions/}, keeps it in {@link #library} for the Brush and the models, and
 * adds each area's sprites: its own pixels ({@code stain}), lifted ({@code light}), and for an area with a material, every
 * material's look, its colours taken from the material's own block texture. The texture is read from the active resource packs; a mask of another size is scaled to it.
 */
public final class RegionSprites implements SpriteSource {
    private static final RegionSprites INSTANCE = new RegionSprites();
    public static final MapCodec<RegionSprites> CODEC = MapCodec.unit(INSTANCE);
    private static final FileToIdConverter MASKS = new FileToIdConverter("regions", ".json");
    //? if <26
    private static SpriteSourceType type;
    private static volatile Map<ResourceLocation, Mask> library = Map.of();

    /** One texture's areas: which area each pixel belongs to (-1 none), at the texture's own size. */
    public record Mask(ResourceLocation texture, int width, int height, int[] area, List<String> names, int[] keys, Map<String, String> materials,
            Map<String, Integer> mains, Map<String, String> dyes, Map<String, String> fills) {
        /** The area at a pixel of the texture, or null. */
        @Nullable
        public String at(int x, int y) {
            if (x < 0 || y < 0 || x >= width || y >= height) {
                return null;
            }
            int i = area[y * width + x];
            return i < 0 ? null : names.get(i);
        }
    }

    private RegionSprites() {
    }

    /** The source's id; each loader registers {@link #CODEC} under it and hands back the type. */
    public static final ResourceLocation ID = Ids.id("regions");

    //? if <26 {
    public static void setType(SpriteSourceType registered) {
        type = registered;
    }
    //?}

    @Nullable
    public static Mask mask(ResourceLocation texture) {
        return library.get(texture);
    }

    public static ResourceLocation spriteId(ResourceLocation texture, String area, String variant) {
        return Ids.id("region/" + texture.getNamespace() + "/" + texture.getPath() + "/" + area + "/" + variant);
    }

    @Override
    public void run(ResourceManager resources, Output output) {
        Map<String, int[]> palettes = new HashMap<>();
        for (String material : Paint.MATERIALS) {
            int[] palette = readPalette(resources, material);
            if (palette != null) {
                palettes.put(material, palette);
            }
        }
        Map<String, Shade.Wool> wools = new HashMap<>();
        for (String dye : Paint.DYES) {
            int[] wool = texturePixels(resources, "textures/block/" + dye + "_wool.png");
            if (wool != null && wool.length > 0) {
                wools.put(dye, Shade.wool(wool));
            }
        }
        int[] leatherFront = leatherFront(resources);
        Map<ResourceLocation, Mask> masks = new HashMap<>();
        int sprites = 0;
        for (Map.Entry<ResourceLocation, Resource> entry : MASKS.listMatchingResources(resources).entrySet()) {
            // enchantingtablestyles:regions/minecraft/block/enchanting_table_top.json -> minecraft:block/enchanting_table_top
            ResourceLocation id = MASKS.fileToId(entry.getKey());
            String path = id.getPath();
            int slash = path.indexOf('/');
            if (slash < 0) {
                continue;
            }
            ResourceLocation texture = Ids.of(path.substring(0, slash), path.substring(slash + 1));
            try {
                Built built = build(resources, entry.getValue(), id, texture);
                if (built == null) {
                    continue;
                }
                masks.put(texture, built.mask);
                for (int a = 0; a < built.mask.names().size(); a++) {
                    String area = built.mask.names().get(a);
                    int index = a;
                    Integer expected = built.mask.mains().get(area);
                    if (expected != null && !hasColour(built, index, expected)) {
                        // A resource pack redrew this texture: leave its art as drawn rather than paint the wrong pixels
                        Log.LOGGER.warn("Enchanting Table Styles: {} area {} skipped: its main tone #{} is not in the texture (a resource pack's art?)",
                                texture, area, String.format("%06X", expected));
                        continue;
                    }
                    // Areas take the 16 dyes, materials or masonry only: no free colours (owner, Nov 26)
                    if (!built.mask.materials().containsKey(area) && !built.mask.fills().containsKey(area)) {
                        // A colourable area: the 16 dyes, each shaded as its own wool is, at the area's own depth;
                        // the dye the area already is (the mask's "dyes") gives it as drawn
                        String ownDye = built.mask.dyes().get(area);
                        for (String dye : Paint.DYES) {
                            Shade.Wool wool = wools.get(dye);
                            if (wool != null) {
                                java.util.function.BinaryOperator<int[]> dyeing;
                                if (dye.equals(ownDye)) {
                                    dyeing = (px, groups) -> px;
                                } else if (built.leather.contains(area) && leatherFront != null) {
                                    // Leather (the book's cover): as worn leather changes from the area's own dye to this one
                                    int dyed = Leather.main(leatherFront, dye);
                                    int reference = Leather.main(leatherFront, ownDye != null ? ownDye : "brown");
                                    dyeing = (px, groups) -> leatherGroups(px, groups, built, area, dyed, reference);
                                } else {
                                    dyeing = (px, groups) -> shadeGroups(px, groups, built, wool);
                                }
                                sprites += addGrouped(output, texture, area, "dye_" + dye, built, dyeing, index);
                            }
                        }
                    }
                    if ("texture".equals(built.mask.fills().get(area))) {
                        // A plain surface: each masonry block's own texture fills it; its own masonry gives it as drawn
                        String own = built.mask.materials().get(area);
                        int face = texture.getPath().endsWith("_bottom") ? 2 : texture.getPath().endsWith("_top") ? 1 : 0;
                        for (String masonry : Paint.MASONRY) {
                            if (masonry.equals(own)) {
                                sprites += add(output, texture, area, masonry, built, px -> px, index);
                                continue;
                            }
                            int[] fill = fillPixels(resources, MASONRY_TEXTURES.getOrDefault(masonry, new String[] {masonry, masonry, masonry})[face],
                                    built.mask, index);
                            if (fill != null) {
                                sprites += add(output, texture, area, masonry, built, px -> {
                                    int[] out = new int[px.length];
                                    for (int i = 0; i < px.length; i++) {
                                        out[i] = (px[i] & 0xFF000000) | (fill[i] & 0x00FFFFFF);
                                    }
                                    return out;
                                }, index);
                            }
                        }
                    } else if (built.mask.materials().containsKey(area)) {
                        String own = built.mask.materials().get(area);
                        for (Map.Entry<String, int[]> palette : palettes.entrySet()) {
                            // The area's own material is its own pixels, exactly as drawn
                            sprites += add(output, texture, area, palette.getKey(), built,
                                    palette.getKey().equals(own) ? px -> px : px -> swap(px, palette.getValue()), index);
                        }
                    }
                }
            } catch (Exception e) {
                Log.LOGGER.warn("Enchanting Table Styles: area mask {} skipped: {}", entry.getKey(), e.toString());
            }
        }
        library = Map.copyOf(masks);
        Log.LOGGER.info("Enchanting Table Styles: {} textures with paint areas, {} area sprites, {} material palettes from block textures", masks.size(), sprites, palettes.size());
    }

    /** True if any of the area's pixels is the colour (0xRRGGBB). */
    private static boolean hasColour(Built built, int index, int rgb) {
        int[] area = built.mask.area();
        for (int i = 0; i < area.length; i++) {
            if (area[i] == index && abgrToRgb(built.pixels[i]) == rgb) {
                return true;
            }
        }
        return false;
    }

    /**
     * The texture's pixels (first frame) and its mask, scaled to it; {@code groups}: each pixel's shade group (-1 none), an
     * index into {@code groupNames}: the sidecar's region names, where "cover/lining" is a group of area "cover" that a dye
     * shades from its own main tone (docs/regions-format.md, "Shade groups").
     */
    private record Built(Mask mask, int[] pixels, int[] groups, List<String> groupNames, java.util.Set<String> leather,
            Map<String, double[]> groupLimits) {
    }

    /** Leather armour's chest front (grey, before the dye), where worn leather's colours are read (core.Leather). */
    @Nullable
    private static int[] leatherFront(ResourceManager resources) {
        //? if >=26 {
        /*Optional<Resource> file = resources.getResource(Ids.vanilla("textures/entity/equipment/humanoid/leather.png"));
        *///?} else {
        Optional<Resource> file = resources.getResource(Ids.vanilla("textures/models/armor/leather_layer_1.png"));
        //?}
        if (file.isEmpty()) {
            return null;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            // x 20-27, y 20-31 of the 64x32 layout, scaled for a resource pack's size
            int k = image.getWidth() / 64;
            List<Integer> px = new ArrayList<>();
            for (int y = 20 * k; y < 32 * k; y++) {
                for (int x = 20 * k; x < 28 * k; x++) {
                    int p = abgr(image, x, y);
                    if (((p >>> 24) & 0xFF) > 0) {
                        px.add(abgrToRgb(p));
                    }
                }
            }
            return px.isEmpty() ? null : px.stream().mapToInt(Integer::intValue).toArray();
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static Built build(ResourceManager resources, Resource json, ResourceLocation id, ResourceLocation texture) throws Exception {
        JsonObject root;
        try (InputStreamReader in = new InputStreamReader(json.open(), StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(in).getAsJsonObject();
        }
        Optional<Resource> textureFile = resources.getResource(texture.withPath(p -> "textures/" + p + ".png"));
        // "like": a texture of a resource pack's own (Better Enchanting Table's rug) takes its areas by colour from a
        // vanilla texture's, through that texture's mask
        ResourceLocation reference = texture;
        String maskPath = id.getPath();
        if (root.has("like")) {
            String like = root.get("like").getAsString();
            int colon = like.indexOf(':');
            reference = colon < 0 ? Ids.vanilla(like) : Ids.of(like.substring(0, colon), like.substring(colon + 1));
            maskPath = reference.getNamespace() + "/" + reference.getPath();
        }
        Optional<Resource> maskFile = resources.getResource(Ids.of(id.getNamespace(), "regions/" + maskPath + ".png"));
        List<Resource> referenceStack = resources.getResourceStack(reference.withPath(p -> "textures/" + p + ".png"));
        if (textureFile.isEmpty() && !reference.equals(texture)) {
            // A pack's own texture, and that pack is not on
            return null;
        }
        if (textureFile.isEmpty() || maskFile.isEmpty() || referenceStack.isEmpty()) {
            Log.LOGGER.warn("Enchanting Table Styles: area mask for {} has no texture or no mask image", texture);
            return null;
        }
        List<String> names = new ArrayList<>();
        List<String> groupNames = new ArrayList<>();
        Map<Integer, Integer> byColour = new HashMap<>();
        for (Map.Entry<String, com.google.gson.JsonElement> region : root.getAsJsonObject("regions").entrySet()) {
            byColour.put(Paint.parseHex(region.getValue().getAsString()), groupNames.size());
            groupNames.add(region.getKey());
            String area = areaOf(region.getKey());
            if (!names.contains(area)) {
                names.add(area);
            }
        }
        Map<String, Integer> mains = new HashMap<>();
        if (root.has("main")) {
            root.getAsJsonObject("main").entrySet().forEach(e -> mains.put(e.getKey(), Paint.parseHex(e.getValue().getAsString())));
        }
        Map<String, String> fills = new HashMap<>();
        if (root.has("fill")) {
            root.getAsJsonObject("fill").entrySet().forEach(e -> fills.put(e.getKey(), e.getValue().getAsString()));
        }
        Map<String, String> dyes = new HashMap<>();
        if (root.has("dyes")) {
            root.getAsJsonObject("dyes").entrySet().forEach(e -> dyes.put(e.getKey(), e.getValue().getAsString()));
        }
        java.util.Set<String> leather = new java.util.HashSet<>();
        if (root.has("leather")) {
            root.getAsJsonArray("leather").forEach(e -> leather.add(e.getAsString()));
        }
        Map<String, double[]> groupLimits = new HashMap<>();
        if (root.has("groups")) {
            root.getAsJsonObject("groups").entrySet().forEach(e -> {
                JsonObject o = e.getValue().getAsJsonObject();
                groupLimits.put(e.getKey(), new double[] {o.has("knee") ? o.get("knee").getAsDouble() : 1.0,
                        o.has("ceiling") ? o.get("ceiling").getAsDouble() : 1.0});
            });
        }
        Map<String, String> materials = new HashMap<>();
        if (root.has("materials")) {
            root.getAsJsonObject("materials").entrySet().forEach(e -> materials.put(e.getKey(), e.getValue().getAsString()));
        }
        try (InputStream tin = textureFile.get().open(); NativeImage tex = NativeImage.read(tin);
             InputStream min = maskFile.get().open(); NativeImage mask = NativeImage.read(min);
             InputStream rin = referenceStack.get(0).open(); NativeImage vanilla = NativeImage.read(rin)) {
            int w = tex.getWidth();
            int h = Math.min(tex.getHeight(), w);
            int[] pixels = new int[w * h];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    pixels[y * w + x] = abgr(tex, x, y);
                }
            }
            int rw = vanilla.getWidth();
            int rh = Math.min(vanilla.getHeight(), rw);
            int[] referencePixels = new int[rw * rh];
            for (int y = 0; y < rh; y++) {
                for (int x = 0; x < rw; x++) {
                    referencePixels[y * rw + x] = abgr(vanilla, x, y);
                }
            }
            boolean like = !reference.equals(texture);
            int[] groups;
            if (!like && (rw != w || rh != h || java.util.Arrays.equals(pixels, referencePixels))) {
                // Vanilla's art, or a pack's at another size (kept to vanilla's layout, as HD packs mostly are): the mask scaled
                groups = maskGroups(mask, w, h, byColour);
            } else {
                // A pack redrew it at vanilla's size (Better Enchanting Table's longer drape), or it is a pack's own texture:
                // areas by colour, from vanilla's pixels in each area
                int[] referenceGroups = maskGroups(mask, rw, rh, byColour);
                groups = AreaByColour.groups(argb(pixels), argb(referencePixels), referenceGroups, !like);
                Log.LOGGER.info("Enchanting Table Styles: {} differs from vanilla's {} (a resource pack): its areas found by colour", texture, reference);
            }
            int[] area = new int[w * h];
            for (int i = 0; i < area.length; i++) {
                area[i] = groups[i] < 0 ? -1 : names.indexOf(areaOf(groupNames.get(groups[i])));
            }
            int[] keys = names.stream().mapToInt(Paint::areaKey).toArray();
            return new Built(new Mask(texture, w, h, area, List.copyOf(names), keys, Map.copyOf(materials), Map.copyOf(mains), Map.copyOf(dyes), Map.copyOf(fills)), pixels,
                    groups, List.copyOf(groupNames), java.util.Set.copyOf(leather), Map.copyOf(groupLimits));
        }
    }

    /** Each pixel's shade group at {@code w} x {@code h}, from the mask image scaled to that size. */
    private static int[] maskGroups(NativeImage mask, int w, int h, Map<Integer, Integer> byColour) {
        int mw = mask.getWidth();
        int mh = Math.min(mask.getHeight(), mw);
        int[] groups = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int m = abgr(mask, x * mw / w, y * mh / h);
                int rgb = ((m & 0xFF) << 16) | (m & 0xFF00) | ((m >> 16) & 0xFF);
                groups[y * w + x] = ((m >>> 24) & 0xFF) < 128 ? -1 : byColour.getOrDefault(rgb, -1);
            }
        }
        return groups;
    }

    /** NativeImage's ABGR pixels as ARGB. */
    private static int[] argb(int[] abgr) {
        int[] out = new int[abgr.length];
        for (int i = 0; i < abgr.length; i++) {
            out[i] = (abgr[i] & 0xFF000000) | abgrToRgb(abgr[i]);
        }
        return out;
    }

    /** The area a sidecar region names: "cover/lining" is a shade group of "cover". */
    static String areaOf(String region) {
        int slash = region.indexOf('/');
        return slash < 0 ? region : region.substring(0, slash);
    }

    /** Adds one area sprite: the area's pixels through {@code transform}, everything else transparent. */
    private static int add(Output output, ResourceLocation texture, String area, String variant, Built built,
            java.util.function.UnaryOperator<int[]> transform, int index) {
        return addGrouped(output, texture, area, variant, built, (px, groups) -> transform.apply(px), index);
    }

    /** As {@link #add}, the transform also given each pixel's shade group. */
    private static int addGrouped(Output output, ResourceLocation texture, String area, String variant, Built built,
            java.util.function.BinaryOperator<int[]> transform, int index) {
        Mask mask = built.mask;
        int n = 0;
        for (int i : mask.area()) {
            if (i == index) {
                n++;
            }
        }
        if (n == 0) {
            return 0;
        }
        int[] inArea = new int[n];
        int[] inGroups = new int[n];
        int k = 0;
        for (int i = 0; i < mask.area().length; i++) {
            if (mask.area()[i] == index) {
                inGroups[k] = built.groups[i];
                inArea[k++] = built.pixels[i];
            }
        }
        int[] out = transform.apply(inArea, inGroups);
        ResourceLocation id = spriteId(texture, area, variant);
        //? if >=1.21 {
        output.add(id, loader -> {
        //?} else {
        /*output.add(id, () -> {
        *///?}
            NativeImage image = new NativeImage(mask.width(), mask.height(), true);
            int j = 0;
            for (int i = 0; i < mask.area().length; i++) {
                setAbgr(image, i % mask.width(), i / mask.width(), mask.area()[i] == index ? out[j++] : 0);
            }
            //? if >=26 {
            /*return new SpriteContents(id, new FrameSize(mask.width(), mask.height()), image);
            *///?} else {
            return new SpriteContents(id, new FrameSize(mask.width(), mask.height()), image, metadata());
            //?}
        });
        return 1;
    }

    /**
     * The format's material swap, tone by tone: the area's distinct colours, darkest first, each become the target block's
     * colour at the same place in its own range (the darkest to the darkest, the lightest to the lightest), so the drawing
     * stays as it is and only the ramp changes, as a pixel artist recolours.
     */
    static int[] swap(int[] px, int[] palette) {
        java.util.List<Integer> tones = java.util.Arrays.stream(px).map(p -> p | 0xFF000000).distinct().boxed()
                .sorted(java.util.Comparator.comparingDouble(RegionSprites::luma)).toList();
        Integer[] target = java.util.Arrays.stream(palette).boxed().toArray(Integer[]::new);
        java.util.Arrays.sort(target, java.util.Comparator.comparingDouble(RegionSprites::luma));
        java.util.Map<Integer, Integer> map = new java.util.HashMap<>();
        for (int i = 0; i < tones.size(); i++) {
            int j = tones.size() == 1 ? target.length - 1 : (int) Math.round(i * (target.length - 1) / (double) (tones.size() - 1));
            map.put(tones.get(i), target[j]);
        }
        // S2: the colours given, spread to the area's own brightness span where narrower (core/Spread)
        int[] given = map.values().stream().distinct().map(RegionSprites::abgrToRgb)
                .sorted(java.util.Comparator.comparingDouble(Spread::luma)).mapToInt(Integer::intValue).toArray();
        double span = luma(tones.get(tones.size() - 1)) - luma(tones.get(0));
        int[] spread = Spread.spread(given, span);
        java.util.Map<Integer, Integer> to = new java.util.HashMap<>();
        for (int i = 0; i < given.length; i++) {
            to.put(given[i], spread[i]);
        }
        map.replaceAll((tone, colour) -> rgbToAbgr(to.get(abgrToRgb(colour)), 0xFF000000));
        int[] out = new int[px.length];
        for (int i = 0; i < px.length; i++) {
            out[i] = (px[i] & 0xFF000000) | (map.get(px[i] | 0xFF000000) & 0x00FFFFFF);
        }
        return out;
    }

    private static double luma(int abgr) {
        return 0.299 * (abgr & 0xFF) + 0.587 * ((abgr >> 8) & 0xFF) + 0.114 * ((abgr >> 16) & 0xFF);
    }

    /** The area's most common colour (0xRRGGBB): its main tone. */
    static int mainTone(int[] px) {
        Map<Integer, Integer> count = new HashMap<>();
        for (int p : px) {
            count.merge(abgrToRgb(p), 1, Integer::sum);
        }
        return count.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    static int abgrToRgb(int abgr) {
        return ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF);
    }

    static int rgbToAbgr(int rgb, int alphaFrom) {
        return (alphaFrom & 0xFF000000) | ((rgb & 0xFF) << 16) | (rgb & 0xFF00) | ((rgb >> 16) & 0xFF);
    }

    /**
     * W for each shade group of an area apart: a group's pixels shaded from its own main tone (the sidecar's main for the
     * group's region name, else the group's most common colour) with its own headroom, so a lighter lining takes the dye
     * as fully as the leather beside it.
     */
    static int[] shadeGroups(int[] px, int[] groups, Built built, Shade.Wool wool) {
        int[] out = new int[px.length];
        for (int g : java.util.Arrays.stream(groups).distinct().toArray()) {
            int count = 0;
            for (int group : groups) {
                if (group == g) {
                    count++;
                }
            }
            int[] part = new int[count];
            int k = 0;
            for (int i = 0; i < px.length; i++) {
                if (groups[i] == g) {
                    part[k++] = px[i];
                }
            }
            int[] shaded = shade(part, wool, built.mask.mains().get(built.groupNames.get(g)));
            k = 0;
            for (int i = 0; i < px.length; i++) {
                if (groups[i] == g) {
                    out[i] = shaded[k++];
                }
            }
        }
        return out;
    }

    /** Leather dyeing (core.Leather) for each shade group of an area apart, with the group's limits from the sidecar. */
    static int[] leatherGroups(int[] px, int[] groups, Built built, String area, int dyed, int reference) {
        Integer areaMain = built.mask.mains().get(area);
        int[] out = new int[px.length];
        for (int g : java.util.Arrays.stream(groups).distinct().toArray()) {
            String name = built.groupNames.get(g);
            int[] idx = java.util.stream.IntStream.range(0, px.length).filter(i -> groups[i] == g).toArray();
            int[] part = java.util.Arrays.stream(idx).map(i -> abgrToRgb(px[i])).toArray();
            Integer groupMain = built.mask.mains().get(name);
            int gm = groupMain != null ? groupMain : mainTone(java.util.Arrays.stream(idx).map(i -> px[i]).toArray());
            double[] limits = built.groupLimits.getOrDefault(name, new double[] {1.0, 1.0});
            int[] dyedPart = Leather.dyeEven(part, areaMain != null ? areaMain : gm, gm, dyed, reference, limits[0], limits[1]);
            for (int k = 0; k < idx.length; k++) {
                out[idx[k]] = rgbToAbgr(dyedPart[k], px[idx[k]]);
            }
        }
        return out;
    }

    /** The format's dye recolour: each dye in its own wool's colours, the area's contrast as the eye sees it (core/Shade.dyeEven). */
    static int[] shade(int[] px, Shade.Wool wool, @Nullable Integer blockMain) {
        int main = blockMain != null ? blockMain : mainTone(px);
        int[] rgb = java.util.Arrays.stream(px).map(RegionSprites::abgrToRgb).toArray();
        int[] dyed = Shade.dyeEven(rgb, main, wool);
        int[] out = new int[px.length];
        for (int i = 0; i < px.length; i++) {
            out[i] = rgbToAbgr(dyed[i], px[i]);
        }
        return out;
    }

    /** A texture's opaque pixels (first frame) as 0xRRGGBB, or null. */
    @Nullable
    private static int[] texturePixels(ResourceManager resources, String path) {
        Optional<Resource> file = resources.getResource(Ids.vanilla(path));
        if (file.isEmpty()) {
            return null;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth();
            int h = Math.min(image.getHeight(), w);
            int[] px = new int[w * h];
            int n = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = abgr(image, x, y);
                    if (((p >>> 24) & 0xFF) >= 128) {
                        px[n++] = abgrToRgb(p);
                    }
                }
            }
            return java.util.Arrays.copyOf(px, n);
        } catch (Exception e) {
            return null;
        }
    }

    /** Masonry blocks whose side, top and bottom textures are not all named after the block (the format file's table). */
    static final Map<String, String[]> MASONRY_TEXTURES = Map.of(
            "deepslate", new String[] {"deepslate", "deepslate_top", "deepslate_top"},
            "blackstone", new String[] {"blackstone", "blackstone_top", "blackstone_top"});

    /**
     * A masonry texture's pixels (ABGR, first frame) at an area's pixels, in the order {@link #add} lists them: pixel (x, y)
     * of the mask's w x h takes the texture's (x * mw / w, y * mh / h). Null if the texture is missing.
     */
    @Nullable
    private static int[] fillPixels(ResourceManager resources, String block, Mask mask, int index) {
        Optional<Resource> file = resources.getResource(Ids.vanilla("textures/block/" + block + ".png"));
        if (file.isEmpty()) {
            return null;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            int mw = image.getWidth();
            int mh = Math.min(image.getHeight(), mw);
            int[] area = mask.area();
            int n = 0;
            for (int i : area) {
                if (i == index) {
                    n++;
                }
            }
            int[] out = new int[n];
            int k = 0;
            for (int i = 0; i < area.length; i++) {
                if (area[i] == index) {
                    int x = i % mask.width();
                    int y = i / mask.width();
                    out[k++] = abgr(image, x * mw / mask.width(), y * mh / mask.height());
                }
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    /** Each material's block texture, its colours' source (the format file's table). */
    static final Map<String, String> MATERIAL_BLOCKS = Map.of("amethyst", "amethyst_block", "copper", "copper_block", "diamond", "diamond_block",
            "emerald", "emerald_block", "gold", "gold_block", "iron", "iron_block", "lapis", "lapis_block", "netherite", "netherite_block",
            "quartz", "quartz_block_side", "redstone", "redstone_block");

    /** A material's palette: the distinct opaque colours of its block texture (first frame), sorted later by luma. */
    @Nullable
    private static int[] readPalette(ResourceManager resources, String material) {
        Optional<Resource> file = resources.getResource(Ids.vanilla("textures/block/" + MATERIAL_BLOCKS.get(material) + ".png"));
        if (file.isEmpty()) {
            return null;
        }
        try (InputStream in = file.get().open(); NativeImage image = NativeImage.read(in)) {
            java.util.Set<Integer> colours = new java.util.LinkedHashSet<>();
            int w = image.getWidth();
            int h = Math.min(image.getHeight(), w);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int p = abgr(image, x, y);
                    if (((p >>> 24) & 0xFF) >= 128) {
                        colours.add(p | 0xFF000000);
                    }
                }
            }
            return colours.stream().mapToInt(Integer::intValue).toArray();
        } catch (Exception e) {
            return null;
        }
    }

    //? if >=26 {
    /*@Override
    public MapCodec<RegionSprites> codec() {
        return CODEC;
    }
    *///?} else {
    @Override
    public SpriteSourceType type() {
        return type;
    }
    //?}

    /** A pixel as NativeImage stored it before 26.x (ABGR), on every version. */
    static int abgr(NativeImage image, int x, int y) {
        //? if >=26 {
        /*int argb = image.getPixel(x, y);
        return (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF);
        *///?} else {
        return image.getPixelRGBA(x, y);
        //?}
    }

    static void setAbgr(NativeImage image, int x, int y, int abgr) {
        //? if >=26 {
        /*image.setPixelABGR(x, y, abgr);
        *///?} else {
        image.setPixelRGBA(x, y, abgr);
        //?}
    }

    //? if <26 {
    private static
    //? if >=1.21 {
    net.minecraft.server.packs.resources.ResourceMetadata metadata() {
        return net.minecraft.server.packs.resources.ResourceMetadata.EMPTY;
    //?} else {
    /*net.minecraft.client.resources.metadata.animation.AnimationMetadataSection metadata() {
        return net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.EMPTY;
    *///?}
    }
    //?}
}
