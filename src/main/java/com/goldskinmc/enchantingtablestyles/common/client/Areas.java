package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.core.Paint;
//? if <26
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
//? if >=26 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
//?}
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** Painted areas on a model's quads: for each quad whose texture has areas, an overlay quad per painted area. */
public final class Areas {
    /** Area sprites by id, found once per resource load (meshing threads read it). */
    private static final Map<ResourceLocation, Optional<TextureAtlasSprite>> SPRITES = new ConcurrentHashMap<>();

    private Areas() {
    }

    public static void forget() {
        SPRITES.clear();
    }

    /** {@code quads} (already painted by face) followed by the overlays for {@code paint}'s areas, taken from {@code base}. */
    public static List<BakedQuad> with(List<BakedQuad> quads, List<BakedQuad> base, int[] paint) {
        if (!Paint.anyArea(paint) || base.isEmpty()) {
            return quads;
        }
        List<BakedQuad> out = null;
        for (BakedQuad quad : base) {
            //? if >=26 {
            /*TextureAtlasSprite sprite = quad.materialInfo().sprite();
            *///?} else {
            TextureAtlasSprite sprite = quad.getSprite();
            //?}
            RegionSprites.Mask mask = sprite == null ? null : RegionSprites.mask(sprite.contents().name());
            if (mask == null) {
                continue;
            }
            for (int a = 0; a < mask.names().size(); a++) {
                int areaPaint = Paint.area(paint, mask.keys()[a]);
                if (!Paint.present(areaPaint)) {
                    continue;
                }
                String variant = variant(areaPaint);
                TextureAtlasSprite target = variant == null ? null : sprite(RegionSprites.spriteId(mask.texture(), mask.names().get(a), variant));
                if (target == null) {
                    continue;
                }
                if (out == null) {
                    out = new ArrayList<>(quads);
                }
                //? if >=26 {
                /*out.add(overlay(quad, target));
                *///?} else {
                out.add(PaintedQuads.overlay(quad, target, -1));
                //?}
            }
        }
        return out == null ? quads : out;
    }

    /** The area sprite's variant for an area's paint: a dye, a material or masonry; null for a free colour, which areas never take. */
    @org.jetbrains.annotations.Nullable
    public static String variant(int areaPaint) {
        if (Paint.finish(areaPaint) != Paint.Finish.MATERIAL) {
            return null;
        }
        return Paint.isDye(areaPaint) ? "dye_" + Paint.dyeName(areaPaint) : Paint.materialName(areaPaint);
    }

    /** An area sprite of the block atlas, or null if the atlas has none by that id. */
    @org.jetbrains.annotations.Nullable
    public static TextureAtlasSprite sprite(ResourceLocation id) {
        return SPRITES.computeIfAbsent(id, key -> {
            //? if >=26 {
            /*TextureAtlasSprite found = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getSprite(key);
            *///?} else {
            TextureAtlasSprite found = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(key);
            //?}
            return found.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? Optional.empty() : Optional.of(found);
        }).orElse(null);
    }

    //? if >=26 {
    /*// 26.x: a copy of the quad laid exactly over it on the target (an area's sprite: the area's pixels, the rest
    // transparent), each corner where it sat on the quad's own sprite, drawn cut-out and untinted. 26.x quads carry no
    // vertex colour, and areas take none: their sprites are already the dye's, the material's or the stone's.
    public static BakedQuad overlay(BakedQuad quad, TextureAtlasSprite target) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        TextureAtlasSprite sprite = info.sprite();
        long[] uv = new long[4];
        for (int i = 0; i < 4; i++) {
            long packed = quad.packedUV(i);
            float u = (net.minecraft.client.model.geom.builders.UVPair.unpackU(packed) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
            float v = (net.minecraft.client.model.geom.builders.UVPair.unpackV(packed) - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
            uv[i] = net.minecraft.client.model.geom.builders.UVPair.pack(target.getU0() + u * (target.getU1() - target.getU0()),
                    target.getV0() + v * (target.getV1() - target.getV0()));
        }
    *///?}
    //? if >=26.3 {
        /*BakedQuad.MaterialInfo overlay = new BakedQuad.MaterialInfo(target, net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT,
                net.minecraft.client.renderer.Sheets.cutoutBlockItemSheet(), net.minecraft.client.renderer.Sheets.cutoutBlockItemGlintSheet(),
                net.minecraft.client.renderer.Sheets.cutoutBlockItemGlintSpecialSheet(), -1, info.shadeDirectionOverride(), info.lightEmission());
        *///?} else if >=26 {
        /*BakedQuad.MaterialInfo overlay = new BakedQuad.MaterialInfo(target, net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT,
                net.minecraft.client.renderer.Sheets.cutoutBlockItemSheet(), -1, info.shade(), info.lightEmission());
        *///?}
    //? if >=26 {
        /*        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), uv[0], uv[1], uv[2], uv[3],
                quad.direction(), overlay);
    }
    *///?}
}
