package com.goldskinmc.enchantingtablestyles.neoforge;

import com.goldskinmc.enchantingtablestyles.common.Ids;
//? if <26
import com.goldskinmc.enchantingtablestyles.common.PaintCommands;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
//? if >=26 {
/*import net.minecraft.util.TriState;
*///?} else {
import net.neoforged.neoforge.common.util.TriState;
//?}
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** NeoForge's game events, handed to the shared PaintServer. */
@EventBusSubscriber(modid = Ids.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (PaintServer.toolGoesFirst(event.getItemStack())) {
            event.setUseBlock(TriState.FALSE);
            return;
        }
        // A dye on a block's dyeable part (both sides: the client only says it was handled)
        net.minecraft.world.InteractionResult dyed = com.goldskinmc.enchantingtablestyles.common.DyeParts.onBlock(event.getEntity(), event.getHand(),
                event.getPos(), event.getHitVec().getLocation(), event.getItemStack());
        if (dyed != null) {
            event.setCanceled(true);
            event.setCancellationResult(dyed);
        }
    }

    /** A dye used in the air at an enchanting table's book. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        net.minecraft.world.InteractionResult dyed = com.goldskinmc.enchantingtablestyles.common.DyeParts.onAir(event.getEntity(), event.getHand(),
                event.getItemStack(), event.getEntity().blockInteractionRange());
        if (dyed != null) {
            event.setCanceled(true);
            event.setCancellationResult(dyed);
        }
    }

    /** A painted block's own item keeps its paint. */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        int[] faces = PaintServer.dropPaint(event.getLevel(), event.getPos());
        if (faces == null) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            PaintServer.paintDrop(drop.getItem(), event.getState().getBlock(), faces);
        }
    }

    @SubscribeEvent
    public static void onTickEnd(ServerTickEvent.Post event) {
        PaintServer.tickEnd();
    }

    @SubscribeEvent
    public static void onChunkSent(ChunkWatchEvent.Sent event) {
        ServerPlayer player = event.getPlayer();
        PaintServer.chunkSent(player, event.getChunk());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        //? if <26 {
        if (com.goldskinmc.enchantingtablestyles.common.Ids.DEV_TOOLS) {
            PaintCommands.register(event.getDispatcher());
        }
        //?}
    }
}
