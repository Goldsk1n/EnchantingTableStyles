package com.goldskinmc.enchantingtablestyles.fabric.modern.mixin;

import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 26.x draws a block item from the model's quads, handed to the item's render state: a stack carrying paint gets its area
 * overlays added there (Areas), and its paint is part of the model's identity, or 26.x's cache of item icons would show one
 * styled table for every look.
 */
@Mixin(CuboidItemModelWrapper.class)
abstract class ItemModelMixin {
    @Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
    private void ets$paintQuads(ItemStackRenderState.LayerRenderState layer, ItemQuads quads, ItemStackRenderState output, ItemStack item,
            ItemModelResolver resolver, ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed) {
        ItemPaint paint = ItemPaint.get(item);
        int[] faces = paint == null ? null : paint.array();
        if (faces != null && Paint.anyArea(faces)) {
            List<BakedQuad> painted = Areas.with(quads.all(), quads.all(), faces);
            if (painted != quads.all()) {
                output.appendModelIdentityElement(Arrays.toString(faces));
                quads = ItemQuads.split(painted);
            }
        }
        layer.setQuads(quads);
    }
}
