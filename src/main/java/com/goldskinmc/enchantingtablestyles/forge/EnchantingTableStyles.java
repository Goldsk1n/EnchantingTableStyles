package com.goldskinmc.enchantingtablestyles.forge;

import com.goldskinmc.enchantingtablestyles.common.BrushItem;
import com.goldskinmc.enchantingtablestyles.common.ChunkPaint;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.PartRecipe;
import com.goldskinmc.enchantingtablestyles.common.Platform;
import com.goldskinmc.enchantingtablestyles.common.ScraperItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Forge 1.20.1: registration and the loader's side of the shared code (common): chunk paint in a capability
 * ({@link PaintCapability}), item paint in the stack's tag (common.ItemPaint on 1.20.1), a SimpleChannel
 * ({@link ForgeNetwork}), the part recipe and the configs. The game's events are in {@link ServerEvents}, the client's in client.ClientEvents.
 */
@Mod(Ids.MOD_ID)
public final class EnchantingTableStyles implements Platform {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Ids.MOD_ID);
    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Ids.MOD_ID);

    /** A table crafted with a dye, a material's item or a stone: that part changed (common.DyeParts.craft). */
    public static final RegistryObject<net.minecraft.world.item.crafting.RecipeSerializer<PartRecipe>> PART = RECIPE_SERIALIZERS.register("part",
            () -> PartRecipe.SERIALIZER = new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(PartRecipe::new));

    /** The developer's tools, registered only in dev runs (Ids.DEV_TOOLS); null in the release. */
    public static final RegistryObject<BrushItem> BRUSH = Ids.DEV_TOOLS ? ITEMS.register("paint_brush",
            () -> new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))) : null;
    public static final RegistryObject<ScraperItem> SCRAPER = Ids.DEV_TOOLS ? ITEMS.register("scraper",
            () -> new ScraperItem(new Item.Properties().stacksTo(1))) : null;

    public EnchantingTableStyles() {
        Platform.set(this);
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, StylesConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, StylesConfig.COMMON_SPEC);
        ITEMS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        ForgeNetwork.register();
        modBus.addListener(PaintCapability::register);
        MinecraftForge.EVENT_BUS.addGenericListener(LevelChunk.class, PaintCapability::attach);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.goldskinmc.enchantingtablestyles.forge.client.ClientEvents.init(modBus));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (Ids.DEV_TOOLS && event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BRUSH.get());
                event.accept(SCRAPER.get());
            }
            // The crafted looks right after the vanilla table they are made from
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                java.util.List<net.minecraft.world.item.ItemStack> tables = com.goldskinmc.enchantingtablestyles.common.VariantNames.enchantingTables();
                for (int i = tables.size() - 1; i >= 0; i--) {
                    event.getEntries().putAfter(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ENCHANTING_TABLE), tables.get(i),
                            net.minecraft.world.item.CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                }
            }
        });
    }

    /** Every level chunk carries an (often empty) paint capability: none is reported while it is empty. */
    @Override
    @Nullable
    public ChunkPaint chunkPaint(LevelChunk chunk) {
        ChunkPaint paint = PaintCapability.of(chunk);
        return paint == null || paint.blocks().isEmpty() ? null : paint;
    }

    @Override
    public ChunkPaint chunkPaintOrCreate(LevelChunk chunk) {
        ChunkPaint paint = PaintCapability.of(chunk);
        // A chunk without the capability (not a level chunk of ours): paint there is kept nowhere
        return paint != null ? paint : new ChunkPaint();
    }

    @Override
    public void removeChunkPaint(LevelChunk chunk) {
        // The capability stays, empty
    }

    @Override
    public boolean partEnabled(String area) {
        return StylesConfig.partEnabled(area);
    }

    @Override
    public void sendToPlayer(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        ForgeNetwork.sendTo(player, payload);
    }
}
