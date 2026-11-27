package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.WrappedModel;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import java.util.List;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Approach A: wraps every block state's model. While a chunk is meshed, {@link #getModelData} looks the block up in the
 * client's paint (one map lookup, none when nothing is painted) and carries its faces to {@link #getQuads}, which paints the
 * quads of painted faces. Everything else passes through to the wrapped model.
 */
public final class PaintedBlockModel extends BakedModelWrapper<BakedModel> implements WrappedModel {
    public static final ModelProperty<int[]> PAINT = new ModelProperty<>();
    /** Painted blocks meshed, for the measurements. */
    public static final java.util.concurrent.atomic.AtomicLong paintedQuadCalls = new java.util.concurrent.atomic.AtomicLong();
    /** Blocks meshed through a wrapped model (every block asks for model data once), for timing re-meshes. */
    public static final java.util.concurrent.atomic.LongAdder modelDataCalls = new java.util.concurrent.atomic.LongAdder();

    public PaintedBlockModel(BakedModel original) {
        super(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
        ModelData data = super.getModelData(level, pos, state, modelData);
        modelDataCalls.increment();
        if (RenderSettings.approach != RenderSettings.Approach.A || !ClientPaint.any()) {
            return data;
        }
        int[] faces = ClientPaint.get(pos);
        return faces == null ? data : data.derive().with(PAINT, faces).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData,
            @Nullable RenderType renderType) {
        int[] faces = extraData.get(PAINT);
        if (faces == null) {
            return super.getQuads(state, side, rand, extraData, renderType);
        }
        paintedQuadCalls.incrementAndGet();
        if (!Paint.anyArea(faces) || renderType == null || state == null) {
            List<BakedQuad> quads = super.getQuads(state, side, rand, extraData, renderType);
            return PaintedQuads.paint(quads, faces, RenderSettings.coat());
        }
        // Painted areas draw as cut-out overlays: a solid block's quads move to the cut-out layer with them
        ChunkRenderTypeSet own = super.getRenderTypes(state, RandomSource.create(42), extraData);
        if (renderType == RenderType.solid() && own.contains(RenderType.solid())) {
            return List.of();
        }
        List<BakedQuad> base = super.getQuads(state, side, rand, extraData, renderType);
        if (renderType == RenderType.cutout() && own.contains(RenderType.solid())) {
            base = new java.util.ArrayList<>(base);
            base.addAll(super.getQuads(state, side, rand, extraData, RenderType.solid()));
        }
        return Areas.with(PaintedQuads.paint(base, faces, RenderSettings.coat()), base, faces);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        ChunkRenderTypeSet own = super.getRenderTypes(state, rand, data);
        int[] faces = data.get(PAINT);
        if (faces == null || !Paint.anyArea(faces) || !own.contains(RenderType.solid())) {
            return own;
        }
        java.util.List<RenderType> types = new java.util.ArrayList<>();
        for (RenderType type : own) {
            if (type != RenderType.solid()) {
                types.add(type);
            }
        }
        if (!types.contains(RenderType.cutout())) {
            types.add(RenderType.cutout());
        }
        return ChunkRenderTypeSet.of(types);
    }

    @Override
    public BakedModel original() {
        return originalModel;
    }
}
