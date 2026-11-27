package com.goldskinmc.enchantingtablestyles.neoforge;

//? if <26
import com.goldskinmc.enchantingtablestyles.common.BrushItem;
import com.goldskinmc.enchantingtablestyles.common.ChunkPaint;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.ItemPaint;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.PartRecipe;
import com.goldskinmc.enchantingtablestyles.common.Platform;
//? if <26
import com.goldskinmc.enchantingtablestyles.common.ScraperItem;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge: registration and the loader's side of the shared code (common): chunk paint in a data attachment, the item
 * components, the payloads. The game's events are in {@link ServerEvents}, the client's in client.ClientEvents.
 */
@Mod(Ids.MOD_ID)
public final class EnchantingTableStyles implements Platform {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Ids.MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Ids.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Ids.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Ids.MOD_ID);

    /** A block item crafted with a dye or a material's item: that part changed (common.DyeParts.craft); data/enchantingtablestyles/recipe/part.json. */
    public static final Supplier<net.minecraft.world.item.crafting.RecipeSerializer<PartRecipe>> PART = RECIPE_SERIALIZERS.register("part",
            //? if >=26 {
            /*() -> PartRecipe.SERIALIZER = PartRecipe.serializer());
            *///?} else {
            () -> PartRecipe.SERIALIZER = new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(PartRecipe::new));
            //?}

    static {
        // Paint carried by an item: a painted block's six faces, or one colour on a plain item
        COMPONENTS.register("paint", () -> ItemPaint.TYPE = DataComponentType.<ItemPaint>builder().persistent(ItemPaint.CODEC)
                .networkSynchronized(ItemPaint.STREAM_CODEC).build());
        // The Brush's colour and finish, packed as one face (core.Paint); the Brush is not built for 26.x
        //? if <26 {
        COMPONENTS.register("brush", () -> ItemPaint.BRUSH_TYPE = DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT)
                .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.INT).build());
        //?}
    }

    public static final Supplier<AttachmentType<ChunkPaint>> CHUNK_PAINT = ATTACHMENTS.register("paint",
            //? if >=26 {
            /*() -> AttachmentType.builder(ChunkPaint::new).serialize(ChunkPaint.CODEC.fieldOf("paint")).build());
            *///?} else {
            () -> AttachmentType.builder(ChunkPaint::new).serialize(ChunkPaint.CODEC).build());
            //?}

    //? if <26 {
    /** The developer's tools, registered only in dev runs (Ids.DEV_TOOLS); null in the release. */
    public static final DeferredItem<BrushItem> BRUSH = Ids.DEV_TOOLS ? ITEMS.register("paint_brush",
            () -> new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))) : null;
    public static final DeferredItem<ScraperItem> SCRAPER = Ids.DEV_TOOLS ? ITEMS.register("scraper",
            () -> new ScraperItem(new Item.Properties().stacksTo(1))) : null;
    //?}

    public EnchantingTableStyles(IEventBus modBus, ModContainer container) {
        Platform.set(this);
        container.registerConfig(ModConfig.Type.CLIENT, StylesConfig.SPEC);
        //? if >=26 {
        /*container.registerConfig(ModConfig.Type.LOCAL, StylesConfig.COMMON_SPEC);
        *///?} else {
        container.registerConfig(ModConfig.Type.COMMON, StylesConfig.COMMON_SPEC);
        //?}
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener(EnchantingTableStyles::registerPayloads);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            //? if <26 {
            if (Ids.DEV_TOOLS && event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BRUSH.get());
                event.accept(SCRAPER.get());
            }
            //?}
            // The crafted looks right after the vanilla table they are made from
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                java.util.List<net.minecraft.world.item.ItemStack> tables = com.goldskinmc.enchantingtablestyles.common.VariantNames.enchantingTables();
                for (int i = tables.size() - 1; i >= 0; i--) {
                    event.insertAfter(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTING_TABLE), tables.get(i),
                            CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                }
            }
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(PaintNetwork.PaintPayload.TYPE, PaintNetwork.PaintPayload.CODEC,
                        (payload, context) -> context.enqueueWork(() -> ClientHooks.apply(payload)))
                //? if >=26 {
                /*;
                *///?} else {
                .playToServer(PaintNetwork.ClickPayload.TYPE, PaintNetwork.ClickPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        BrushItem.applyClick(player, payload);
                    }
                }));
                //?}
    }

    @Override
    @Nullable
    public ChunkPaint chunkPaint(LevelChunk chunk) {
        return chunk.hasData(CHUNK_PAINT) ? chunk.getData(CHUNK_PAINT) : null;
    }

    @Override
    public ChunkPaint chunkPaintOrCreate(LevelChunk chunk) {
        return chunk.getData(CHUNK_PAINT);
    }

    @Override
    public void removeChunkPaint(LevelChunk chunk) {
        chunk.removeData(CHUNK_PAINT);
    }

    @Override
    public boolean partEnabled(String area) {
        return StylesConfig.partEnabled(area);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Kept apart so the server never loads client classes. */
    private static final class ClientHooks {
        static void apply(PaintNetwork.PaintPayload payload) {
            com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync.apply(payload.entries());
        }
    }
}
