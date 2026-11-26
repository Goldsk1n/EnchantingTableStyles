package com.goldskinmc.paintworks.fabric.legacy.mixin;

import com.goldskinmc.paintworks.fabric.legacy.PaintServer;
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
    private static void paintworks$sendPaint(ServerGamePacketListenerImpl listener, ServerLevel level, LevelChunk chunk, CallbackInfo ci) {
        PaintServer.chunkSent(listener.player, chunk);
    }
}
