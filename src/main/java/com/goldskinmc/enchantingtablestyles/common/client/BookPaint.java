package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.mojang.blaze3d.vertex.PoseStack;
//? if >=26 {
/*import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
*///?} else {
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//?}
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;

/**
 * The enchanting table's book painted (docs/regions-format.md, "Textures drawn by block entities"): after vanilla draws the
 * book, each painted area of its texture is drawn again over it with the area's sprite, cutout, as the block model's overlay
 * quads are. Called from the renderer's mixin; the book's pose and animation are vanilla's.
 */
public final class BookPaint {
    private BookPaint() {
    }

    //? if >=26 {
    /*public static void overlay(BlockPos pos, BookModel model, BookModel.State state, PoseStack pose, SubmitNodeCollector collector, int light,
            int overlay) {
    *///?} else {
    public static void overlay(BlockPos pos, BookModel model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
    //?}
        if (!ClientPlatform.get().paintBook()) {
            return;
        }
        int[] paint = ClientPaint.get(pos);
        if (paint == null || !Paint.anyArea(paint)) {
            return;
        }
        //? if >=26 {
        /*RegionSprites.Mask mask = RegionSprites.mask(EnchantTableRenderer.BOOK_TEXTURE.texture());
        *///?} else {
        RegionSprites.Mask mask = RegionSprites.mask(EnchantTableRenderer.BOOK_LOCATION.texture());
        //?}
        if (mask == null) {
            return;
        }
        for (int a = 0; a < mask.names().size(); a++) {
            int areaPaint = Paint.area(paint, mask.keys()[a]);
            if (!Paint.present(areaPaint)) {
                continue;
            }
            String variant = Areas.variant(areaPaint);
            TextureAtlasSprite sprite = variant == null ? null : Areas.sprite(RegionSprites.spriteId(mask.texture(), mask.names().get(a), variant));
            if (sprite == null) {
                continue;
            }
            // 26.x: a later order than vanilla's book (0), since it draws submissions by render type and the cover on the very
            // same surface lost to the book in some runs (Fabric 26.3, Nov 28)
            //? if >=26.3 {
            /*collector.order(1).submitModel(model, state, pose, RenderTypes.entityCutout(sprite.atlasLocation()), light, overlay, -1, sprite, 0);
            *///?} else if >=26 {
            /*collector.order(1).submitModel(model, state, pose, RenderTypes.entityCutout(sprite.atlasLocation()), light, overlay, -1, sprite, 0, null);
            *///?} else if >=1.21 {
            model.render(pose, sprite.wrap(buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()))), light, overlay, -1);
            //?} else {
            /*model.render(pose, sprite.wrap(buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()))), light, overlay, 1f, 1f, 1f, 1f);
            *///?}
        }
    }
}
