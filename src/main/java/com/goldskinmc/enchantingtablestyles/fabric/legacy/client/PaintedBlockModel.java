package com.goldskinmc.enchantingtablestyles.fabric.legacy.client;

import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.WrappedModel;
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Fabric 1.21.1: wraps every block state's model through Fabric's renderer API. While a chunk is meshed it looks the block up
 * in the client's paint (one map lookup, none when nothing is painted); a painted block emits its painted quads, and the
 * area overlays as cut-out (the block's own quads go cut-out with them, as on NeoForge). Unpainted blocks pass straight
 * through to the wrapped model, whatever it is.
 */
public final class PaintedBlockModel extends ForwardingBakedModel implements WrappedModel {
    private static final Direction[] SIDES = {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    public PaintedBlockModel(BakedModel original) {
        this.wrapped = original;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter level, BlockState state, BlockPos pos, Supplier<RandomSource> random, RenderContext context) {
        int[] faces = ClientPaint.any() ? ClientPaint.get(pos) : null;
        if (faces == null) {
            super.emitBlockQuads(level, state, pos, random, context);
            return;
        }
        boolean areas = Paint.anyArea(faces);
        RenderMaterial material = areas ? cutout() : null;
        QuadEmitter emitter = context.getEmitter();
        for (Direction side : SIDES) {
            RandomSource rand = random.get();
            List<BakedQuad> base = wrapped.getQuads(state, side, rand);
            if (base.isEmpty()) {
                continue;
            }
            List<BakedQuad> painted = PaintedQuads.paint(base, faces, RenderSettings.coat());
            if (areas) {
                painted = Areas.with(painted, base, faces);
            }
            for (BakedQuad quad : painted) {
                emitter.fromVanilla(quad, material, side);
                emitter.emit();
            }
        }
    }

    @Nullable
    private static RenderMaterial cutout() {
        Renderer renderer = RendererAccess.INSTANCE.getRenderer();
        return renderer == null ? null : renderer.materialFinder().blendMode(BlendMode.CUTOUT).find();
    }

    @Override
    public BakedModel original() {
        return wrapped;
    }
}
