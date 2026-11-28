package com.goldskinmc.enchantingtablestyles.common.mixin;

import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A block placed from a painted item takes its paint (no event carries the item and the final position together). The
 * client, which places the block before the server answers, shows the paint at once too (common.client.ClientPaintSync:
 * reached only on a client, never loaded on a dedicated server).
 */
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Inject(method = "placeBlock", at = @At("RETURN"))
    private void ets$placed(BlockPlaceContext context, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ()) {
            return;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            PaintServer.placedFrom(level, context.getClickedPos(), context.getItemInHand());
        } else if (context.getLevel().isClientSide()) {
            ItemPaint paint = ItemPaint.get(context.getItemInHand());
            if (paint != null) {
                com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync.predict(context.getClickedPos().asLong(), paint.array());
            }
        }
    }
}
