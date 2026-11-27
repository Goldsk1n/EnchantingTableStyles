package com.goldskinmc.enchantingtablestyles.core;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jetbrains.annotations.Nullable;

/**
 * Approach A's core: turns a model's quads into painted ones. A painted quad keeps its shape, shading and lighting flags;
 * its vertex colours are multiplied by the paint's colour (both vanilla's chunk renderer and its item renderer read vertex
 * colours) and its tint index is dropped, so biome colours (grass, leaves) give way to ours. The paint finish also moves its
 * UVs onto the paint coat sprite, keeping where on the texture each corner sat. Minecraft classes only, none of a loader.
 */
public final class PaintedQuads {
    /** Ints per vertex in a baked quad (DefaultVertexFormat.BLOCK): position 3, colour 1, uv 2, light 1, normal 1. */
    private static final int STRIDE = 8;
    private static final int COLOUR = 3;
    private static final int U = 4;
    private static final int V = 5;

    private PaintedQuads() {
    }

    /** Quads for one block: each quad takes the paint of the face it points to; unpainted faces' quads stay as they are. */
    public static List<BakedQuad> paint(List<BakedQuad> quads, int[] faces, @Nullable TextureAtlasSprite coat) {
        if (quads.isEmpty() || Paint.bare(faces)) {
            return quads;
        }
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            out.add(paint(quad, faces[quad.getDirection().get3DDataValue()], coat));
        }
        return out;
    }

    /** Quads for an item painted all over in {@code face}'s colour and finish. */
    public static List<BakedQuad> paintAll(List<BakedQuad> quads, int face, @Nullable TextureAtlasSprite coat) {
        if (quads.isEmpty() || !Paint.present(face)) {
            return quads;
        }
        List<BakedQuad> out = new ArrayList<>(quads.size());
        for (BakedQuad quad : quads) {
            out.add(paint(quad, face, coat));
        }
        return out;
    }

    public static BakedQuad paint(BakedQuad quad, int face, @Nullable TextureAtlasSprite coat) {
        if (!Paint.present(face)) {
            return quad;
        }
        int rgb = Paint.rgb(face);
        int[] vertices = quad.getVertices().clone();
        TextureAtlasSprite sprite = quad.getSprite();
        // The paint finish moves the quad onto the coat; the light stain onto its own texture's lifted copy
        TextureAtlasSprite target = switch (Paint.finish(face)) {
            case PAINT -> coat;
            case LIGHT -> sprite == null ? null : RenderSettings.lifted(sprite);
            case STAIN, MATERIAL -> null;
        };
        boolean coated = target != null && sprite != null;
        float u0 = coated ? sprite.getU0() : 0;
        float du = coated ? sprite.getU1() - u0 : 1;
        float v0 = coated ? sprite.getV0() : 0;
        float dv = coated ? sprite.getV1() - v0 : 1;
        for (int i = 0; i + STRIDE <= vertices.length; i += STRIDE) {
            vertices[i + COLOUR] = Paint.multiplyAbgr(vertices[i + COLOUR], rgb);
            if (coated) {
                float u = (Float.intBitsToFloat(vertices[i + U]) - u0) / du;
                float v = (Float.intBitsToFloat(vertices[i + V]) - v0) / dv;
                vertices[i + U] = Float.floatToRawIntBits(target.getU0() + u * (target.getU1() - target.getU0()));
                vertices[i + V] = Float.floatToRawIntBits(target.getV0() + v * (target.getV1() - target.getV0()));
            }
        }
        // Fabric's BakedQuad is vanilla's (no ambient occlusion flag; NeoForge and Forge add one)
        //? if fabric {
        /*return new BakedQuad(vertices, -1, quad.getDirection(), coated ? target : sprite, quad.isShade());
        *///?} else {
        return new BakedQuad(vertices, -1, quad.getDirection(), coated ? target : sprite, quad.isShade(), quad.hasAmbientOcclusion());
        //?}
    }

    /**
     * A copy of {@code quad} laid exactly over it on {@code target} (an area's sprite: the area's pixels, the rest transparent),
     * each corner where it sat on the quad's own sprite, its colour multiplied by {@code rgb} (or kept, for -1). Drawn after the
     * quad in a cut-out layer, as vanilla draws the grass block's side overlay.
     */
    public static BakedQuad overlay(BakedQuad quad, TextureAtlasSprite target, int rgb) {
        int[] vertices = quad.getVertices().clone();
        TextureAtlasSprite sprite = quad.getSprite();
        float u0 = sprite.getU0();
        float du = sprite.getU1() - u0;
        float v0 = sprite.getV0();
        float dv = sprite.getV1() - v0;
        for (int i = 0; i + STRIDE <= vertices.length; i += STRIDE) {
            if (rgb >= 0) {
                vertices[i + COLOUR] = Paint.multiplyAbgr(vertices[i + COLOUR], rgb);
            }
            float u = (Float.intBitsToFloat(vertices[i + U]) - u0) / du;
            float v = (Float.intBitsToFloat(vertices[i + V]) - v0) / dv;
            vertices[i + U] = Float.floatToRawIntBits(target.getU0() + u * (target.getU1() - target.getU0()));
            vertices[i + V] = Float.floatToRawIntBits(target.getV0() + v * (target.getV1() - target.getV0()));
        }
        // Fabric's BakedQuad is vanilla's (no ambient occlusion flag; NeoForge and Forge add one)
        //? if fabric {
        /*return new BakedQuad(vertices, -1, quad.getDirection(), target, quad.isShade());
        *///?} else {
        return new BakedQuad(vertices, -1, quad.getDirection(), target, quad.isShade(), quad.hasAmbientOcclusion());
        //?}
    }
}
