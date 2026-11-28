package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Dyeable;
import com.goldskinmc.enchantingtablestyles.core.Leather;
import com.goldskinmc.enchantingtablestyles.core.MaterialParts;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
//? if <26
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Dyes and materials in survival (owner, Nov 26; core.Dyeable, core.MaterialParts): a block's dyeable part takes a dye
 * right-clicked on it, using the dye up outside creative; in crafting its item takes a dye, or one item of a material on
 * its material part (never on a click: lapis and ingots in hand must still open the table). The loaders call {@link #onBlock} and {@link #onAir} from their
 * right-click events, on both sides (the client only to say it was handled), and wrap {@link #craft} in a crafting recipe.
 */
public final class DyeParts {
    private DyeParts() {
    }

    /** The dye an item is ("light_blue"), or null. */
    @Nullable
    public static String dyeOf(ItemStack stack) {
        //? if >=26 {
        /*net.minecraft.world.item.DyeColor colour = stack.get(net.minecraft.core.component.DataComponents.DYE);
        return colour == null ? null : colour.getName();
        *///?} else {
        return stack.getItem() instanceof DyeItem dye ? dye.getDyeColor().getName() : null;
        //?}
    }

    /**
     * The vanilla block a block is or stands in for ("enchanting_table"), or null: a block of minecraft's own, or one
     * of another mod's whose item is vanilla's. Easy Magic gives the vanilla item a block of its own
     * (easymagic:enchanting_table, keeping the table's items) and turns placed tables into it; it is still the table.
     */
    @Nullable
    public static String standsFor(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id.getNamespace().equals("minecraft")) {
            return id.getPath();
        }
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(block.asItem());
        return item.getNamespace().equals("minecraft") && !item.getPath().equals("air") ? item.getPath() : null;
    }

    /** Whether a block has parts players can change (the enchanting table, or another mod's stand-in for it). */
    public static boolean hasParts(Block block) {
        String name = standsFor(block);
        return name != null && (Dyeable.of(name) != null || MaterialParts.of(name) != null || MaterialParts.stonePartOf(name) != null);
    }

    /**
     * Whether a block's models are wrapped: only blocks with parts (owner, Nov 28: wrapping all 24,000 block models cost
     * every block the renderer's fast path for one table); every block with the developer's tools, which paint any face.
     */
    public static boolean wraps(Block block) {
        return WRAP_ALL || hasParts(block) || namedAsPartsBlock(BuiltInRegistries.BLOCK.getKey(block));
    }

    /**
     * Models are baked before some mods tie their stand-in blocks to the vanilla item (Easy Magic's table had no item yet
     * on Fabric 26.3, so standsFor knew it only later): such a block also counts when its id ends in "minecraft/<vanilla
     * name>", the way Easy Magic names its copies of vanilla blocks.
     */
    private static boolean namedAsPartsBlock(ResourceLocation id) {
        String path = id.getPath();
        if (!path.startsWith("minecraft/")) {
            return false;
        }
        String name = path.substring("minecraft/".length());
        return Dyeable.of(name) != null || MaterialParts.of(name) != null || MaterialParts.stonePartOf(name) != null;
    }

    /** The developer's tools paint any face; -Denchantingtablestyles.wrapAll=true wraps everything too, to compare. */
    private static final boolean WRAP_ALL = Ids.DEV_TOOLS || Boolean.getBoolean("enchantingtablestyles.wrapAll");

    //? if <26 {
    /** The same for a model by its block state or item model's id (the loaders before 26.x key models so). */
    public static boolean wrapsModel(ResourceLocation id, boolean item) {
        if (WRAP_ALL) {
            return true;
        }
        if (item) {
            return BuiltInRegistries.ITEM.get(id) instanceof BlockItem blockItem && hasParts(blockItem.getBlock());
        }
        return hasParts(BuiltInRegistries.BLOCK.get(id)) || namedAsPartsBlock(id);
    }
    //?}

    @Nullable
    static Dyeable.Part partOf(Block block) {
        String name = standsFor(block);
        return name == null ? null : Dyeable.of(name);
    }

    /**
     * A right-click on a block with a dye: the enchanting table's book when the look ray meets it first, else the block's
     * part. The result to end the click with, or null to let the game go on (no dye, nothing to dye, already that colour).
     */
    @Nullable
    public static InteractionResult onBlock(Player player, InteractionHand hand, BlockPos clicked, Vec3 hit, ItemStack stack) {
        String dye = dyeOf(stack);
        if (dye == null) {
            return null;
        }
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        BlockPos book = BookHit.find(level, eye, player.getLookAngle(), eye.distanceTo(hit) + 0.01);
        if (book != null) {
            return dye(player, hand, book, Dyeable.BOOK_COVER, dye, stack);
        }
        Dyeable.Part part = partOf(level.getBlockState(clicked).getBlock());
        return part == null ? null : dye(player, hand, clicked, part, dye, stack);
    }

    /** A right-click in the air with a dye, at an enchanting table's book (it floats outside the table's shape). */
    @Nullable
    public static InteractionResult onAir(Player player, InteractionHand hand, ItemStack stack, double reach) {
        String dye = dyeOf(stack);
        if (dye == null) {
            return null;
        }
        BlockPos book = BookHit.find(player.level(), player.getEyePosition(), player.getLookAngle(), reach);
        return book == null ? null : dye(player, hand, book, Dyeable.BOOK_COVER, dye, stack);
    }

    @Nullable
    private static InteractionResult dye(Player player, InteractionHand hand, BlockPos pos, Dyeable.Part part, String dye, ItemStack stack) {
        if (!player.mayBuild() || !Platform.get().partEnabled(part.area())) {
            return null;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            // The client cannot tell whether the colour changes; the server opens the menu when it does not
            return InteractionResult.SUCCESS;
        }
        if (!level.mayInteract(player, pos)) {
            return null;
        }
        int[] now = PaintServer.get(level, pos);
        int[] next = Dyeable.dyed(now, part, dye);
        if (next == now) {
            return null;
        }
        PaintServer.set(level, pos, Paint.bare(next) ? null : next);
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1f, 1f);
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** A book's own colour, as vanilla stores a dyed item's (Scholar and Colorful Books dye books so), or null. */
    @Nullable
    static Integer bookColour(ItemStack book) {
        //? if >=1.21 {
        net.minecraft.world.item.component.DyedItemColor colour = book.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        return colour == null ? null : colour.rgb() & 0xFFFFFF;
        //?} else {
        /*net.minecraft.nbt.CompoundTag display = book.getTagElement("display");
        return display != null && display.contains("color", 99) ? display.getInt("color") & 0xFFFFFF : null;
        *///?}
    }

    /**
     * What a styled item's changed parts are, one grey line each ("Book: Blue"), book first: the item's icon cannot show the
     * book, which only a placed table draws, so a cover craft's result would look like its input. Parts left as drawn get no
     * line, so an unchanged table's tooltip stays vanilla (owner, Nov 28: no how-to hint either).
     */
    public static List<net.minecraft.network.chat.Component> styleLines(ItemStack stack) {
        List<net.minecraft.network.chat.Component> lines = new java.util.ArrayList<>();
        ItemPaint paint = ItemPaint.get(stack);
        if (paint == null || !(stack.getItem() instanceof BlockItem)) {
            return lines;
        }
        int[] array = paint.array();
        String[][] parts = {{Dyeable.BOOK_COVER.area(), "book"}, {"cloth", "cloth"}, {"corners", "corners"},
                {com.goldskinmc.enchantingtablestyles.core.Variants.BASE_AREA, "base"}};
        for (String[] part : parts) {
            int value = Paint.area(array, Paint.areaKey(part[0]));
            if (!Paint.present(value)) {
                continue;
            }
            net.minecraft.network.chat.Component name;
            if (Paint.isDye(value)) {
                name = net.minecraft.network.chat.Component.translatable("color.minecraft." + Paint.dyeName(value));
            } else if (Paint.isMasonry(value)) {
                name = Ids.block(Paint.materialName(value)).getName();
            } else if (Paint.finish(value) == Paint.Finish.MATERIAL) {
                name = net.minecraft.network.chat.Component.translatable("enchantingtablestyles.material." + Paint.materialName(value));
            } else {
                continue;
            }
            lines.add(net.minecraft.network.chat.Component.translatable("enchantingtablestyles.part." + part[1], name)
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        return lines;
    }

    /** The masonry a crafting item stands for (a deepslate block is deepslate; obsidian too), or null. */
    @Nullable
    public static String stoneOf(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("minecraft") ? MaterialParts.stoneOf(id.getPath()) : null;
    }

    /** The material a crafting item stands for (core.MaterialParts: a gold ingot is gold), or null. */
    @Nullable
    public static String materialOf(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("minecraft") ? MaterialParts.materialOf(id.getPath()) : null;
    }

    /**
     * Crafting: one block item with a part and one item that changes it give that item changed, its other paint kept (a
     * deepslate table stays deepslate): a dye on its dyeable part (the cloth), a material's item on its material part (the
     * corners), a stone block on its base, a book and a dye (or a dyed book alone) on the enchanting table's book cover.
     * Null when the grid holds anything else or nothing would change.
     */
    @Nullable
    public static ItemStack craft(List<ItemStack> grid) {
        ItemStack block = null;
        ItemStack changer = null;
        ItemStack book = null;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(net.minecraft.world.item.Items.BOOK)) {
                // A book stands for the table's book: with a dye, or dyed itself (Scholar, Colorful Books), it dyes the cover
                if (book != null) {
                    return null;
                }
                book = stack;
                continue;
            }
            boolean isChanger = dyeOf(stack) != null || materialOf(stack) != null || stoneOf(stack) != null;
            if (isChanger) {
                if (changer != null) {
                    return null;
                }
                changer = stack;
            } else if (block == null) {
                block = stack;
            } else {
                return null;
            }
        }
        if (block == null || !(block.getItem() instanceof BlockItem item)) {
            return null;
        }
        ItemPaint paint = ItemPaint.get(block);
        int[] now = paint == null ? null : paint.array();
        int[] next;
        if (book != null) {
            if (!Dyeable.BOOK_COVER.block().equals(standsFor(item.getBlock()))) {
                return null;
            }
            Integer bookColour = bookColour(book);
            String coverDye;
            if (changer != null) {
                // A plain book and a dye; a dyed book with a dye as well is not a recipe
                coverDye = bookColour == null ? dyeOf(changer) : null;
            } else {
                coverDye = bookColour == null ? null : Leather.nearestDye(bookColour);
            }
            if (coverDye == null) {
                return null;
            }
            if (!Platform.get().partEnabled(Dyeable.BOOK_COVER.area())) {
                return null;
            }
            next = Dyeable.dyed(now, Dyeable.BOOK_COVER, coverDye);
        } else if (changer == null) {
            return null;
        } else if (dyeOf(changer) != null) {
            String dye = dyeOf(changer);
            Dyeable.Part part = partOf(item.getBlock());
            if (part == null) {
                return null;
            }
            if (!Platform.get().partEnabled(part.area())) {
                return null;
            }
            next = Dyeable.dyed(now, part, dye);
        } else if (materialOf(changer) != null) {
            MaterialParts.Part part = materialPartOf(item.getBlock());
            if (part == null) {
                return null;
            }
            if (!Platform.get().partEnabled(part.area())) {
                return null;
            }
            next = MaterialParts.swapped(now, part, materialOf(changer));
        } else {
            String name = standsFor(item.getBlock());
            MaterialParts.Part part = name == null ? null : MaterialParts.stonePartOf(name);
            if (part == null) {
                return null;
            }
            if (!Platform.get().partEnabled(part.area())) {
                return null;
            }
            next = MaterialParts.swapped(now, part, stoneOf(changer));
        }
        if (next == now) {
            return null;
        }
        ItemStack out = block.copy();
        out.setCount(1);
        if (Paint.bare(next)) {
            ItemPaint.remove(out);
        } else {
            ItemPaint.set(out, ItemPaint.of(next));
        }
        return out;
    }

    @Nullable
    static MaterialParts.Part materialPartOf(Block block) {
        String name = standsFor(block);
        return name == null ? null : MaterialParts.of(name);
    }
}
