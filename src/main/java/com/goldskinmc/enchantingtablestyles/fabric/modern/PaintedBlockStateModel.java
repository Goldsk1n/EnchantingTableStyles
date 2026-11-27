package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * The 26.3 form of approach A. Baked quads carry no vertex colour any more (a record of positions, packed UVs and material),
 * so the NeoForge path of painting quads in place does not port. Here the wrapper rides Fabric's renderer API, which both
 * vanilla meshing (Fabric's own renderer) and Sodium go through: for a painted block it pushes a quad transform that
 * multiplies the colours of painted faces' quads and drops their tint, then lets the wrapped model emit as usual.
 */
final class PaintedBlockStateModel implements BlockStateModel {
    private final BlockStateModel inner;

    PaintedBlockStateModel(BlockStateModel inner) {
        this.inner = inner;
    }

    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> output) {
        inner.collectParts(random, output);
    }

    @Override
    public Material.Baked particleMaterial() {
        return inner.particleMaterial();
    }

    @Override
    public int materialFlags() {
        return inner.materialFlags();
    }

    @Override
    public void emitQuads(QuadEmitter emitter, BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random,
            Predicate<@Nullable Direction> cullTest) {
        int[] faces = ClientPaint.get(pos);
        if (faces == null) {
            inner.emitQuads(emitter, view, pos, state, random, cullTest);
            return;
        }
        emitter.pushTransform(quad -> paint(quad, faces));
        try {
            inner.emitQuads(emitter, view, pos, state, random, cullTest);
        } finally {
            emitter.popTransform();
        }
    }

    private static boolean paint(MutableQuadView quad, int[] faces) {
        Direction face = quad.nominalFace() != null ? quad.nominalFace() : quad.lightFace();
        int paint = faces[face.get3DDataValue()];
        if (Paint.present(paint)) {
            int rgb = Paint.rgb(paint);
            for (int i = 0; i < 4; i++) {
                quad.color(i, multiplyArgb(quad.color(i), rgb));
            }
            quad.tintIndex(-1);
        }
        return true;
    }

    /** ARGB times 0xRRGGBB, alpha kept (Fabric's renderer API keeps colours as ARGB). */
    static int multiplyArgb(int argb, int rgb) {
        int r = ((argb >> 16) & 0xFF) * ((rgb >> 16) & 0xFF) / 255;
        int g = ((argb >> 8) & 0xFF) * ((rgb >> 8) & 0xFF) / 255;
        int b = (argb & 0xFF) * (rgb & 0xFF) / 255;
        return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    @Override
    public @Nullable Object createGeometryKey(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
        // A painted block's geometry is not its model's alone: no key, so nothing caches it as the bare model
        return ClientPaint.get(pos) != null ? null : inner.createGeometryKey(view, pos, state, random);
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter view, BlockPos pos, BlockState state) {
        return inner.particleMaterial(view, pos, state);
    }

    @Override
    public int materialFlags(BlockAndTintGetter view, BlockPos pos, BlockState state, RandomSource random) {
        return inner.materialFlags(view, pos, state, random);
    }
}
