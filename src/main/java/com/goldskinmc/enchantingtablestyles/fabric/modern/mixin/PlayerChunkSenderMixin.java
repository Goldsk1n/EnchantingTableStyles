package com.goldskinmc.enchantingtablestyles.fabric.modern.mixin;

import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no chunk-sent event (NeoForge's ChunkWatchEvent.Sent): a chunk's paint follows the chunk to the player. */
@Mixin(PlayerChunkSender.class)
abstract class PlayerChunkSenderMixin {
    @Inject(method = "sendChunk", at = @At("TAIL"))
    private static void ets$sendPaint(ServerGamePacketListenerImpl listener, ServerLevel level, LevelChunk chunk, CallbackInfo ci) {
        PaintServer.chunkSent(listener.player, chunk);
    }
}
