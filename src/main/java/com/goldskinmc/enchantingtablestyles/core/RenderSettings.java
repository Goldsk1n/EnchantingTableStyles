package com.goldskinmc.enchantingtablestyles.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** Which drawing approach the client uses (the spike compares them), and the paint coat sprite. */
public final class RenderSettings {
    public enum Approach {
        /** Painted quads in the chunk mesh, from wrapped block models. */
        A,
        /** Extra paint geometry drawn after terrain. */
        B
    }

    public static volatile Approach approach = Approach.valueOf(System.getProperty("enchantingtablestyles.approach", "A").toUpperCase());
    public static final ResourceLocation COAT = id("block/paint_coat");
    @Nullable
    private static volatile TextureAtlasSprite coat;
    /** Each sprite's lifted copy (or null when there is none), found once per resource load; meshing threads read it. */
    private static final java.util.Map<TextureAtlasSprite, java.util.Optional<TextureAtlasSprite>> LIFTED =
            new java.util.concurrent.ConcurrentHashMap<>();
    /** Where the light stain's lifted copies sit in the block atlas: {@code enchantingtablestyles:lifted/<namespace>/<path>}. */
    public static ResourceLocation liftedId(ResourceLocation sprite) {
        return id("lifted/" + sprite.getNamespace() + "/" + sprite.getPath());
    }

    /** The lifted copy of {@code sprite}, or null when it has none (a texture outside block/ and item/, or animated past its first frame). */
    @Nullable
    public static TextureAtlasSprite lifted(TextureAtlasSprite sprite) {
        return LIFTED.computeIfAbsent(sprite, s -> {
            TextureAtlas atlas = Minecraft.getInstance().getModelManager().getAtlas(s.atlasLocation());
            TextureAtlasSprite found = atlas.getSprite(liftedId(s.contents().name()));
            boolean missing = found.contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation());
            return missing ? java.util.Optional.empty() : java.util.Optional.of(found);
        }).orElse(null);
    }

    private RenderSettings() {
    }

    @Nullable
    public static TextureAtlasSprite coat() {
        TextureAtlasSprite sprite = coat;
        if (sprite == null) {
            sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(COAT);
            coat = sprite;
        }
        return sprite;
    }

    /** After a resource reload the atlas is new. */
    public static void forgetSprites() {
        coat = null;
        LIFTED.clear();
    }

    /** Ours, on every version: vanilla 1.20.1 has only the constructor (Forge 47.3 and later add the factory too). */
    private static ResourceLocation id(String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath("enchantingtablestyles", path);
        //?} else {
        /*return new ResourceLocation("enchantingtablestyles", path);
        *///?}
    }
}
