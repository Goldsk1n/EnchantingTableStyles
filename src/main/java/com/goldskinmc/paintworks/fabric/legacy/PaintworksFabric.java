package com.goldskinmc.paintworks.fabric.legacy;

import com.mojang.serialization.Codec;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric 1.21.1 (before 26.x): the same mod as the NeoForge layer, on Fabric API: a data attachment for chunk storage, the
 * vanilla item components, Fabric's payload registry, and events in place of NeoForge's.
 */
public final class PaintworksFabric implements ModInitializer {
    public static final String MOD_ID = "paintworks";
    public static final Logger LOGGER = LoggerFactory.getLogger("Paintworks");

    /** Paint carried by an item: a painted block's six faces, or one colour on a plain item. */
    public static final DataComponentType<ItemPaint> ITEM_PAINT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("paint"),
            DataComponentType.<ItemPaint>builder().persistent(ItemPaint.CODEC).networkSynchronized(ItemPaint.STREAM_CODEC).build());
    /** The Brush's colour and finish, packed as one face (core.Paint). */
    public static final DataComponentType<Integer> BRUSH_PAINT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("brush"),
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());
    @SuppressWarnings("UnstableApiUsage")
    public static final AttachmentType<ChunkPaint> CHUNK_PAINT = AttachmentRegistry.<ChunkPaint>builder()
            .persistent(ChunkPaint.CODEC).initializer(ChunkPaint::new).buildAndRegister(id("paint"));

    public static final BrushItem BRUSH = Registry.register(BuiltInRegistries.ITEM, id("paint_brush"),
            new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final ScraperItem SCRAPER = Registry.register(BuiltInRegistries.ITEM, id("scraper"),
            new ScraperItem(new Item.Properties().stacksTo(1)));

    @Override
    public void onInitialize() {
        PaintNetwork.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> PaintCommands.register(dispatcher));
        ServerTickEvents.END_SERVER_TICK.register(server -> PaintServer.tickEnd());
        ServerEntityEvents.ENTITY_LOAD.register(PaintServer::entityLoaded);
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
            entries.accept(BRUSH);
            entries.accept(SCRAPER);
        });
        // With a Brush or Scraper in hand the tool goes first: blocks that open a screen (the enchanting table) would
        // otherwise never let it act
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            ItemStack stack = player.getItemInHand(hand);
            if (player.isSpectator() || !(stack.getItem() instanceof BrushItem || stack.getItem() instanceof ScraperItem)) {
                return InteractionResult.PASS;
            }
            return stack.useOn(new UseOnContext(player, hand, hit));
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
