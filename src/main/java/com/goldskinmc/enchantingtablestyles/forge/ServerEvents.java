package com.goldskinmc.enchantingtablestyles.forge;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.PaintCommands;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

/** Forge 1.20.1's game events, handed to the shared PaintServer. It has no block drops event: drops take paint as they appear. */
@EventBusSubscriber(modid = Ids.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (PaintServer.toolGoesFirst(event.getItemStack())) {
            event.setUseBlock(Event.Result.DENY);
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
                event.getItemStack(), event.getEntity().getBlockReach());
        if (dyed != null) {
            event.setCanceled(true);
            event.setCancellationResult(dyed);
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity drop && event.getLevel() instanceof ServerLevel level) {
            PaintServer.itemAppeared(drop, level);
        }
    }

    @SubscribeEvent
    public static void onTickEnd(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            PaintServer.tickEnd();
        }
    }

    @SubscribeEvent
    public static void onChunkSent(ChunkWatchEvent.Watch event) {
        PaintServer.chunkSent(event.getPlayer(), event.getChunk());
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        if (Ids.DEV_TOOLS) {
            PaintCommands.register(event.getDispatcher());
        }
    }
}
