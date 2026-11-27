package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.common.ChunkPaint;
import com.goldskinmc.enchantingtablestyles.common.DyeParts;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import com.goldskinmc.enchantingtablestyles.common.PartRecipe;
import com.goldskinmc.enchantingtablestyles.common.Platform;
import com.goldskinmc.enchantingtablestyles.common.VariantNames;
import com.goldskinmc.enchantingtablestyles.fabric.StylesConfig;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Fabric 26.x: registration and the loader's side of the shared code (common), as Fabric 1.21.1's (fabric.legacy): chunk
 * paint in a data attachment, the item component, the part recipe, the payload, Fabric's events. The developer's tools are
 * not built for 26.x. A chunk's paint follows it to the player through mixin.PlayerChunkSenderMixin.
 */
public final class EnchantingTableStylesFabric implements ModInitializer, Platform {
    static {
        // Paint carried by an item: a styled table's parts
        ItemPaint.TYPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Ids.id("paint"),
                DataComponentType.<ItemPaint>builder().persistent(ItemPaint.CODEC).networkSynchronized(ItemPaint.STREAM_CODEC).build());
        // A table crafted with a dye, a material's item or a stone: that part changed (common.DyeParts.craft)
        PartRecipe.SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Ids.id("part"), PartRecipe.serializer());
    }

    @SuppressWarnings("UnstableApiUsage")
    public static final AttachmentType<ChunkPaint> CHUNK_PAINT = AttachmentRegistry.<ChunkPaint>builder()
            .persistent(ChunkPaint.CODEC).initializer(ChunkPaint::new).buildAndRegister(Ids.id("paint"));

    @Override
    public void onInitialize() {
        Platform.set(this);
        PayloadTypeRegistry.clientboundPlay().register(PaintNetwork.PaintPayload.TYPE, PaintNetwork.PaintPayload.CODEC);
        ServerTickEvents.END_SERVER_TICK.register(server -> PaintServer.tickEnd());
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity drop) {
                PaintServer.itemAppeared(drop, level);
            }
        });
        // The crafted looks right after the vanilla table they are made from
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> entries.insertAfter(Items.ENCHANTING_TABLE,
                VariantNames.enchantingTables()));
        // A dye on a block's dyeable part (both sides: the client only says it was handled)
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (player.isSpectator()) {
                return InteractionResult.PASS;
            }
            InteractionResult dyed = DyeParts.onBlock(player, hand, hit.getBlockPos(), hit.getLocation(), player.getItemInHand(hand));
            return dyed != null ? dyed : InteractionResult.PASS;
        });
        // A dye used in the air at an enchanting table's book
        UseItemCallback.EVENT.register((player, level, hand) -> {
            InteractionResult dyed = player.isSpectator() ? null
                    : DyeParts.onAir(player, hand, player.getItemInHand(hand), player.blockInteractionRange());
            return dyed != null ? dyed : InteractionResult.PASS;
        });
    }

    @Override
    @Nullable
    @SuppressWarnings("UnstableApiUsage")
    public ChunkPaint chunkPaint(LevelChunk chunk) {
        return chunk.getAttached(CHUNK_PAINT);
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public ChunkPaint chunkPaintOrCreate(LevelChunk chunk) {
        return chunk.getAttachedOrCreate(CHUNK_PAINT);
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void removeChunkPaint(LevelChunk chunk) {
        chunk.removeAttached(CHUNK_PAINT);
    }

    @Override
    public boolean partEnabled(String area) {
        return StylesConfig.partEnabled(area);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }
}
