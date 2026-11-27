package com.goldskinmc.enchantingtablestyles.fabric.legacy;

import com.goldskinmc.enchantingtablestyles.common.BrushItem;
import com.goldskinmc.enchantingtablestyles.common.ChunkPaint;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.PaintCommands;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.PaintServer;
import com.goldskinmc.enchantingtablestyles.common.Platform;
import com.goldskinmc.enchantingtablestyles.common.ScraperItem;
import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * Fabric 1.21.1 (before 26.x): registration and the loader's side of the shared code (common): chunk paint in a data
 * attachment, the vanilla item components, Fabric's payload registry, and Fabric's events. It has no block drops or
 * chunk-sent events: drops take paint as they appear, and mixin.PlayerChunkSenderMixin sends a chunk's paint after it.
 */
public final class EnchantingTableStylesFabric implements ModInitializer, Platform {
    static {
        // Paint carried by an item: a painted block's six faces, or one colour on a plain item
        ItemPaint.TYPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Ids.id("paint"),
                DataComponentType.<ItemPaint>builder().persistent(ItemPaint.CODEC).networkSynchronized(ItemPaint.STREAM_CODEC).build());
        // The Brush's colour and finish, packed as one face (core.Paint)
        ItemPaint.BRUSH_TYPE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Ids.id("brush"),
                DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
    }

    @SuppressWarnings("UnstableApiUsage")
    public static final AttachmentType<ChunkPaint> CHUNK_PAINT = AttachmentRegistry.<ChunkPaint>builder()
            .persistent(ChunkPaint.CODEC).initializer(ChunkPaint::new).buildAndRegister(Ids.id("paint"));

    public static final BrushItem BRUSH = Registry.register(BuiltInRegistries.ITEM, Ids.id("paint_brush"),
            new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final ScraperItem SCRAPER = Registry.register(BuiltInRegistries.ITEM, Ids.id("scraper"),
            new ScraperItem(new Item.Properties().stacksTo(1)));

    @Override
    public void onInitialize() {
        Platform.set(this);
        PayloadTypeRegistry.playS2C().register(PaintNetwork.PaintPayload.TYPE, PaintNetwork.PaintPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(PaintNetwork.ClickPayload.TYPE, PaintNetwork.ClickPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(PaintNetwork.ClickPayload.TYPE, (payload, context) -> BrushItem.applyClick(context.player(), payload));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> PaintCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> PaintServer.tickEnd());
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof ItemEntity drop) {
                PaintServer.itemAppeared(drop, level);
            }
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(BRUSH);
            entries.accept(SCRAPER);
        });
        // With a Brush or Scraper in hand the tool goes first: blocks that open a screen (the enchanting table) would
        // otherwise never let it act
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !PaintServer.toolGoesFirst(stack)) {
                return InteractionResult.PASS;
            }
            return stack.useOn(new UseOnContext(player, hand, hit));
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
    public void sendToPlayer(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }
}
