package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.core.Lift;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.metadata.animation.FrameSize;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * An atlas source (type {@code enchantingtablestyles:lifted}, listed in the block atlas) that adds, for every texture under
 * {@code textures/block} and {@code textures/item} of every namespace, its light-stain base: greyed and lifted by
 * {@link Lift}, at {@link RenderSettings#liftedId}. Built when the atlas is stitched, from whatever resource packs are on,
 * so a pack's own textures get theirs too. Animated textures keep their first frame only (the spike's limit).
 */
public final class LiftedSprites implements SpriteSource {
    private static final LiftedSprites INSTANCE = new LiftedSprites();
    public static final MapCodec<LiftedSprites> CODEC = MapCodec.unit(INSTANCE);
    private static SpriteSourceType type;
    /** Lifted copies made at the last stitch, and the time spent making them, for the log. */
    public static final AtomicInteger made = new AtomicInteger();
    public static final java.util.concurrent.atomic.AtomicLong nanos = new java.util.concurrent.atomic.AtomicLong();

    private LiftedSprites() {
    }

    /** The source's id; each loader registers {@link #CODEC} under it and hands back the type. */
    public static final ResourceLocation ID = Ids.id("lifted");

    public static void setType(SpriteSourceType registered) {
        type = registered;
    }

    @Override
    public void run(ResourceManager resourceManager, Output output) {
        made.set(0);
        nanos.set(0);
        if (!com.goldskinmc.enchantingtablestyles.common.Ids.DEV_TOOLS) {
            // Light stain is a dev-only finish: the release makes no lifted copies (they cost a copy of every block texture)
            return;
        }
        int listed = 0;
        for (String dir : new String[] {"block", "item"}) {
            FileToIdConverter files = new FileToIdConverter("textures/" + dir, ".png");
            for (Map.Entry<ResourceLocation, Resource> entry : files.listMatchingResources(resourceManager).entrySet()) {
                ResourceLocation id = TEXTURE_ID_CONVERTER.fileToId(entry.getKey());
                ResourceLocation lifted = RenderSettings.liftedId(id);
                Resource resource = entry.getValue();
                //? if >=1.21 {
                output.add(lifted, loader -> load(lifted, id, resource));
                //?} else {
                /*output.add(lifted, () -> load(lifted, id, resource));
                *///?}
                listed++;
            }
        }
        Log.LOGGER.info("Enchanting Table Styles: {} textures listed for lifted copies", listed);
    }

    private static SpriteContents load(ResourceLocation lifted, ResourceLocation source, Resource resource) {
        long start = System.nanoTime();
        try (InputStream in = resource.open(); NativeImage original = NativeImage.read(in)) {
            int width = original.getWidth();
            // An animation strip: its first frame only
            int height = Math.min(original.getHeight(), width);
            int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    pixels[y * width + x] = original.getPixelRGBA(x, y);
                }
            }
            Lift.lift(pixels);
            NativeImage image = new NativeImage(width, height, false);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    image.setPixelRGBA(x, y, pixels[y * width + x]);
                }
            }
            made.incrementAndGet();
            return new SpriteContents(lifted, new FrameSize(width, height), image, metadata());
        } catch (IOException | RuntimeException e) {
            Log.LOGGER.warn("Enchanting Table Styles: no lifted copy of {}: {}", source, e.toString());
            return null;
        } finally {
            nanos.addAndGet(System.nanoTime() - start);
        }
    }

    @Override
    public SpriteSourceType type() {
        return type;
    }

    private static
    //? if >=1.21 {
    net.minecraft.server.packs.resources.ResourceMetadata metadata() {
        return net.minecraft.server.packs.resources.ResourceMetadata.EMPTY;
    //?} else {
    /*net.minecraft.client.resources.metadata.animation.AnimationMetadataSection metadata() {
        return net.minecraft.client.resources.metadata.animation.AnimationMetadataSection.EMPTY;
    *///?}
    }
}
