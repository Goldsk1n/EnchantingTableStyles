package com.goldskinmc.enchantingtablestyles.common.mixin;

import com.goldskinmc.enchantingtablestyles.common.DyeParts;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Paint belongs to a block: when a block becomes a different block (broken, replaced, moved by a piston, set by a command),
 * the server takes its paint off and tells the clients. A state change within one block (a log's axis, a door opening) keeps
 * it, and so does a block turned into another mod's stand-in for it (Easy Magic's table: DyeParts.standsFor). There is no
 * event for every block change, so this is a mixin.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    //? if >=26 {
    /*private void ets$blockChanged(BlockPos pos, BlockState state, int flags, CallbackInfoReturnable<BlockState> cir) {
    *///?} else {
    private void ets$blockChanged(BlockPos pos, BlockState state, boolean isMoving, CallbackInfoReturnable<BlockState> cir) {
    //?}
        BlockState old = cir.getReturnValue();
        LevelChunk self = (LevelChunk) (Object) this;
        if (old == null || old.getBlock() == state.getBlock()) {
            return;
        }
        if (self.getLevel().isClientSide()) {
            // A placement the server refused puts the old block back: a guessed paint there goes (client only)
            if (com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync.predicted(pos.asLong()) && !sameBlock(old, state)) {
                com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync.forget(pos.asLong());
            }
        } else if (!sameBlock(old, state)) {
            PaintServer.blockChanged(self, pos, old.getBlock());
        }
    }

    private static boolean sameBlock(BlockState old, BlockState now) {
        String was = DyeParts.standsFor(old.getBlock());
        return was != null && was.equals(DyeParts.standsFor(now.getBlock()));
    }
}
