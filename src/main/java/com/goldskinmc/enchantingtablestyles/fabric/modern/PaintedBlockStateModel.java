package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.ModelHelper;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Fabric 26.x: wraps every block state's model. While a chunk is meshed it looks the block up in the client's paint (one map
 * lookup, none while nothing is painted); a painted block emits the wrapped model's quads as usual, then each quad's area
 * overlays (common.client.Areas), cut-out, culled as the quad is. Unpainted blocks pass straight through.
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
        int[] faces = ClientPaint.any() ? ClientPaint.get(pos) : null;
        inner.emitQuads(emitter, view, pos, state, random, cullTest);
        if (faces == null || !Paint.anyArea(faces)) {
            return;
        }
        // The parts the overlays follow: the blocks that take paint (the enchanting table) have one model, whatever the seed
        List<BlockStateModelPart> parts = new ArrayList<>();
        inner.collectParts(RandomSource.create(state.getSeed(pos)), parts);
        for (BlockStateModelPart part : parts) {
            TriState ao = part.useAmbientOcclusion() ? TriState.DEFAULT : TriState.FALSE;
            for (int i = 0; i <= ModelHelper.NULL_FACE_ID; i++) {
                Direction face = ModelHelper.faceFromIndex(i);
                if (cullTest.test(face)) {
                    continue;
                }
                List<BakedQuad> base = part.getQuads(face);
                if (base.isEmpty()) {
                    continue;
                }
                List<BakedQuad> with = Areas.with(base, base, faces);
                for (int q = base.size(); q < with.size(); q++) {
                    emitter.cullFace(face);
                    emitter.fromBakedQuad(with.get(q));
                    emitter.chunkLayer(ChunkSectionLayer.CUTOUT);
                    emitter.ambientOcclusion(ao);
                    emitter.emit();
                }
            }
        }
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
