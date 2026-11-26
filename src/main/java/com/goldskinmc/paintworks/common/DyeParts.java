package com.goldskinmc.paintworks.common;

import com.goldskinmc.paintworks.core.Dyeable;
import com.goldskinmc.paintworks.core.MaterialParts;
import com.goldskinmc.paintworks.core.Paint;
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
        return stack.getItem() instanceof DyeItem dye ? dye.getDyeColor().getName() : null;
    }

    @Nullable
    static Dyeable.Part partOf(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id.getNamespace().equals("minecraft") ? Dyeable.of(id.getPath()) : null;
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
        if (!player.mayBuild()) {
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

    /** The tooltip hint on a block item whose block has parts (the enchanting table), or null. */
    @Nullable
    public static net.minecraft.network.chat.Component hint(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) {
            return null;
        }
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(item.getBlock());
        if (!id.getNamespace().equals("minecraft") || (Dyeable.of(id.getPath()) == null && MaterialParts.of(id.getPath()) == null
                && MaterialParts.stonePartOf(id.getPath()) == null)) {
            return null;
        }
        return net.minecraft.network.chat.Component.translatable("paintworks.hint.parts").withStyle(net.minecraft.ChatFormatting.DARK_GRAY);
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
     * corners), a stone block on its base. Null when the grid holds anything else or nothing would change.
     */
    @Nullable
    public static ItemStack craft(List<ItemStack> grid) {
        ItemStack block = null;
        ItemStack changer = null;
        for (ItemStack stack : grid) {
            if (stack.isEmpty()) {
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
        if (block == null || changer == null || !(block.getItem() instanceof BlockItem item)) {
            return null;
        }
        ItemPaint paint = ItemPaint.get(block);
        int[] now = paint == null ? null : paint.array();
        int[] next;
        String dye = dyeOf(changer);
        if (dye != null) {
            Dyeable.Part part = partOf(item.getBlock());
            if (part == null) {
                return null;
            }
            next = Dyeable.dyed(now, part, dye);
        } else if (materialOf(changer) != null) {
            MaterialParts.Part part = materialPartOf(item.getBlock());
            if (part == null) {
                return null;
            }
            next = MaterialParts.swapped(now, part, materialOf(changer));
        } else {
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(item.getBlock());
            MaterialParts.Part part = blockId.getNamespace().equals("minecraft") ? MaterialParts.stonePartOf(blockId.getPath()) : null;
            if (part == null) {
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
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return id.getNamespace().equals("minecraft") ? MaterialParts.of(id.getPath()) : null;
    }
}
