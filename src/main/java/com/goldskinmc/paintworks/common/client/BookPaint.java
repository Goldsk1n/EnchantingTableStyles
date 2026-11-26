package com.goldskinmc.paintworks.common.client;

import com.goldskinmc.paintworks.core.ClientPaint;
import com.goldskinmc.paintworks.core.Paint;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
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

    public static void overlay(BlockPos pos, BookModel model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!ClientPlatform.get().paintBook()) {
            return;
        }
        int[] paint = ClientPaint.get(pos);
        if (paint == null || !Paint.anyArea(paint)) {
            return;
        }
        RegionSprites.Mask mask = RegionSprites.mask(EnchantTableRenderer.BOOK_LOCATION.texture());
        if (mask == null) {
            return;
        }
        for (int a = 0; a < mask.names().size(); a++) {
            int areaPaint = Paint.area(paint, mask.keys()[a]);
            if (!Paint.present(areaPaint)) {
                continue;
            }
            TextureAtlasSprite sprite = Areas.sprite(RegionSprites.spriteId(mask.texture(), mask.names().get(a), Areas.variant(areaPaint)));
            if (sprite == null) {
                continue;
            }
            //? if >=1.21 {
            int colour = Paint.finish(areaPaint) == Paint.Finish.MATERIAL ? -1 : 0xFF000000 | Paint.rgb(areaPaint);
            model.render(pose, sprite.wrap(buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()))), light, overlay, colour);
            //?} else {
            /*int rgb = Paint.finish(areaPaint) == Paint.Finish.MATERIAL ? 0xFFFFFF : Paint.rgb(areaPaint);
            model.render(pose, sprite.wrap(buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()))), light, overlay,
                    ((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f, 1f);
            *///?}
        }
    }
}
