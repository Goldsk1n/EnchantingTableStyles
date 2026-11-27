package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.jspecify.annotations.Nullable;

/**
 * NeoForge 26.x: wraps every block state's model. While a chunk is meshed it looks the block up in the client's paint (one map
 * lookup, none while nothing is painted); a painted block gets one more part after the model's own, holding each quad's area
 * overlays (common.client.Areas: the area sprite, cut-out, untinted). Unpainted blocks pass straight through.
 */
final class PaintedBlockStateModel extends DelegateBlockStateModel {
    PaintedBlockStateModel(BlockStateModel delegate) {
        super(delegate);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
        int start = parts.size();
        super.collectParts(level, pos, state, random, parts);
        int[] faces = ClientPaint.any() ? ClientPaint.get(pos) : null;
        if (faces == null || !Paint.anyArea(faces) || parts.size() == start) {
            return;
        }
        parts.add(new Overlays(new ArrayList<>(parts.subList(start, parts.size())), faces));
    }

    /** The area overlays of the model's parts, side by side as the parts have them. */
    private static final class Overlays implements BlockStateModelPart {
        private final List<BlockStateModelPart> base;
        private final int[] faces;
        private final Map<Direction, List<BakedQuad>> sides = new EnumMap<>(Direction.class);
        private List<BakedQuad> unculled;

        Overlays(List<BlockStateModelPart> base, int[] faces) {
            this.base = base;
            this.faces = faces;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable Direction side) {
            if (side == null) {
                if (unculled == null) {
                    unculled = overlays(null);
                }
                return unculled;
            }
            return sides.computeIfAbsent(side, this::overlays);
        }

        private List<BakedQuad> overlays(@Nullable Direction side) {
            List<BakedQuad> out = new ArrayList<>();
            for (BlockStateModelPart part : base) {
                List<BakedQuad> quads = part.getQuads(side);
                if (!quads.isEmpty()) {
                    List<BakedQuad> with = Areas.with(quads, quads, faces);
                    out.addAll(with.subList(quads.size(), with.size()));
                }
            }
            return out;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return base.get(0).useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return base.get(0).particleMaterial();
        }

        @Override
        public int materialFlags() {
            return 0;
        }
    }
}
