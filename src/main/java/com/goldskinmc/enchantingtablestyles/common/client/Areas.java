package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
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
            TextureAtlasSprite sprite = quad.getSprite();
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
                out.add(PaintedQuads.overlay(quad, target, -1));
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
            TextureAtlasSprite found = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(key);
            return found.contents().name().equals(MissingTextureAtlasSprite.getLocation()) ? Optional.empty() : Optional.of(found);
        }).orElse(null);
    }
}
