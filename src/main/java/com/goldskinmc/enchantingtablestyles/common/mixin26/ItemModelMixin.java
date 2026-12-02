package com.goldskinmc.enchantingtablestyles.common.mixin26;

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
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//? if >=26.3 {
/*import net.minecraft.client.resources.model.geometry.ItemQuads;
*///?} else if >=26 {
/*import java.util.Collection;
*///?}

/**
 * 26.x draws a block item from the model's quads, handed to the item's render state: a stack carrying paint gets its area
 * overlays added there (Areas), and its paint is part of the model's identity, or 26.x's cache of item icons would show one
 * styled table for every look.
 */
@Mixin(CuboidItemModelWrapper.class)
abstract class ItemModelMixin {
    //? if >=26.3 {
    /*@Redirect(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;setQuads(Lnet/minecraft/client/resources/model/geometry/ItemQuads;)V"))
    private void ets$paintQuads(ItemStackRenderState.LayerRenderState layer, ItemQuads quads, ItemStackRenderState output, ItemStack item,
            ItemModelResolver resolver, ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed) {
        List<BakedQuad> painted = painted(quads.all(), output, item);
        layer.setQuads(painted == quads.all() ? quads : ItemQuads.split(painted));
    }
    *///?} else if >=26 {
    /*// 26.2 adds the model's quads to the layer's own list
    @Redirect(method = "update", at = @At(value = "INVOKE", target = "Ljava/util/List;addAll(Ljava/util/Collection;)Z"))
    private boolean ets$paintQuads(List<BakedQuad> layer, Collection<BakedQuad> quads, ItemStackRenderState output, ItemStack item,
            ItemModelResolver resolver, ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed) {
        return layer.addAll(quads instanceof List<BakedQuad> list ? painted(list, output, item) : quads);
    }
    *///?}

    /** The quads with the stack's areas laid over them, or the same list when it carries no paint. */
    private static List<BakedQuad> painted(List<BakedQuad> quads, ItemStackRenderState output, ItemStack item) {
        ItemPaint paint = ItemPaint.get(item);
        int[] faces = paint == null ? null : paint.array();
        if (faces == null || !Paint.anyArea(faces)) {
            return quads;
        }
        List<BakedQuad> painted = Areas.with(quads, quads, faces);
        if (painted != quads) {
            output.appendModelIdentityElement(Arrays.toString(faces));
        }
        return painted;
    }
}
