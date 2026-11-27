package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

/**
 * Wraps every item model: its overrides, which pick a model per stack, hand back a painted copy for a stack carrying paint.
 * Items drawn by their own renderer (shields, tridents, chests) never ask for quads, so they show no paint.
 */
public final class PaintedItemModel extends BakedModelWrapper<BakedModel> {
    private final ItemOverrides overrides;

    public PaintedItemModel(BakedModel original) {
        super(original);
        ItemOverrides inner = original.getOverrides();
        this.overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                BakedModel resolved = inner.resolve(model == PaintedItemModel.this ? originalModel : model, stack, level, entity, seed);
                ItemPaint paint = ItemPaint.get(stack);
                if (paint == null || resolved == null) {
                    return resolved;
                }
                return new Painted(resolved, paint.array());
            }
        };
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }

    /** One stack's painted model. */
    static final class Painted extends BakedModelWrapper<BakedModel> {
        private final int[] faces;

        Painted(BakedModel original, int[] faces) {
            super(original);
            this.faces = faces;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
            List<BakedQuad> base = super.getQuads(state, side, rand);
            return Areas.with(PaintedQuads.paint(base, faces, RenderSettings.coat()), base, faces);
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                @Nullable RenderType renderType) {
            List<BakedQuad> base = super.getQuads(state, side, rand, data, renderType);
            return Areas.with(PaintedQuads.paint(base, faces, RenderSettings.coat()), base, faces);
        }

        /**
         * The item renderer swaps the model for the one its display transform returns: the wrapper base passes that call on
         * and so would hand back the bare model, dropping the paint. Keep the result painted.
         */
        @Override
        public BakedModel applyTransform(net.minecraft.world.item.ItemDisplayContext context, com.mojang.blaze3d.vertex.PoseStack poseStack,
                boolean leftHand) {
            BakedModel transformed = originalModel.applyTransform(context, poseStack, leftHand);
            return transformed == originalModel ? this : new Painted(transformed, faces);
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack stack, boolean fabulous) {
            // Area overlays have see-through pixels: a cut-out sheet, or they draw black
            return com.goldskinmc.enchantingtablestyles.core.Paint.anyArea(faces)
                    ? List.of(net.neoforged.neoforge.client.RenderTypeHelper.getEntityRenderType(RenderType.cutout(), true))
                    : super.getRenderTypes(stack, fabulous);
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return originalModel.getRenderPasses(stack, fabulous).stream().map(p -> (BakedModel) new Painted(p, faces)).toList();
        }
    }
}
