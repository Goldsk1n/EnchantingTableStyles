package com.goldskinmc.enchantingtablestyles.fabric.legacy.client;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import java.util.List;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric 1.21.1: wraps every item model. A stack carrying paint emits its painted quads through Fabric's renderer API, the
 * area overlays cut-out (on a solid item sheet their see-through pixels would draw black). Items drawn by their own
 * renderer (shields, chests) never emit quads, so they show no paint.
 */
public final class PaintedItemModel extends ForwardingBakedModel {
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public PaintedItemModel(BakedModel original) {
        this.wrapped = original;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> random, RenderContext context) {
        ItemPaint paint = ItemPaint.get(stack);
        if (paint == null) {
            super.emitItemQuads(stack, random, context);
            return;
        }
        int[] faces = paint.array();
        RenderMaterial material = Paint.anyArea(faces) ? cutout() : null;
        QuadEmitter emitter = context.getEmitter();
        for (Direction side : SIDES) {
            List<BakedQuad> base = wrapped.getQuads(null, side, random.get());
            if (base.isEmpty()) {
                continue;
            }
            for (BakedQuad quad : Areas.with(PaintedQuads.paint(base, faces, RenderSettings.coat()), base, faces)) {
                emitter.fromVanilla(quad, material, side);
                emitter.emit();
            }
        }
    }

    private static RenderMaterial cutout() {
        Renderer renderer = RendererAccess.INSTANCE.getRenderer();
        return renderer == null ? null : renderer.materialFinder().blendMode(BlendMode.CUTOUT).find();
    }
}
