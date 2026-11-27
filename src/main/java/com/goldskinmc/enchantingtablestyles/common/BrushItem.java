package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Creative Brush: right-click paints the area of the texture under the click when the block has areas (the enchanting
 * table's cloth, its corners) and the Brush holds a dye or material (areas take no free colours), else the face; sneak-right-click paints the whole block; used in the air it paints the item
 * in the other hand. The client works out the area (it knows the textures) and sends the click; the server applies it with
 * the Brush's own paint. Colour and finish: {@code /enchantingtablestyles colour #rrggbb}, {@code /enchantingtablestyles finish stain|light|paint},
 * a material swap: {@code /enchantingtablestyles material gold}.
 */
public final class BrushItem extends Item {
    public static final int DEFAULT = Paint.of(0xC0392B, Paint.Finish.STAIN);

    public BrushItem(Properties properties) {
        super(properties);
    }

    public static int paintOf(ItemStack stack) {
        return ItemPaint.brush(stack, DEFAULT);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (context.getLevel().isClientSide) {
            ClientHooks.click(context);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    /** The server's half of a click: the paint comes from the Brush in the player's main hand, never from the client. */
    public static void applyClick(ServerPlayer player, PaintNetwork.ClickPayload click) {
        ItemStack stack = player.getMainHandItem();
        if (!player.isCreative() || !(stack.getItem() instanceof BrushItem) || click.face() < 0 || click.face() >= Paint.FACES
                || player.distanceToSqr(click.pos().getCenter()) > 64 * 64 || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos pos = click.pos();
        int paint = paintOf(stack);
        int[] current = PaintServer.get(level, pos);
        int[] next;
        if (click.area() != 0 && Paint.finish(paint) == Paint.Finish.MATERIAL) {
            // Areas take dyes, materials and masonry; a free colour paints the face as on a block without areas
            next = Paint.withArea(current, click.area(), paint);
        } else if (Paint.finish(paint) == Paint.Finish.MATERIAL) {
            // A material belongs to an area: on a face without areas it does nothing
            player.displayClientMessage(Component.literal("Materials go on parts of a block with areas (the enchanting table's corners)"), true);
            return;
        } else {
            int[] faces = new int[Paint.FACES];
            if (current != null) {
                System.arraycopy(current, 0, faces, 0, Paint.FACES);
            }
            if (click.sneaking()) {
                java.util.Arrays.fill(faces, paint);
            } else {
                faces[Direction.from3DDataValue(click.face()).get3DDataValue()] = paint;
            }
            next = Paint.withFaces(current, faces);
        }
        PaintServer.set(level, pos, next);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack brush = player.getItemInHand(hand);
        if (player.isCreative() && !player.isShiftKeyDown()) {
            // In the air, but at an enchanting table's book (outside the table's shape): paint its cover
            //? if >=1.21 {
            double reach = player.blockInteractionRange();
            //?} else {
            /*double reach = player.getBlockReach();
            *///?}
            BlockPos book = BookHit.find(level, player.getEyePosition(), player.getLookAngle(), reach);
            if (book != null && Paint.isDye(paintOf(brush))) {
                if (level instanceof ServerLevel server) {
                    PaintServer.set(server, book, Paint.withArea(PaintServer.get(server, book), Paint.areaKey("cover"), paintOf(brush)));
                }
                return InteractionResultHolder.sidedSuccess(brush, level.isClientSide);
            }
        }
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!player.isCreative() || other.isEmpty() || other.getItem() instanceof BrushItem) {
            return InteractionResultHolder.pass(brush);
        }
        if (!level.isClientSide && Paint.finish(paintOf(brush)) != Paint.Finish.MATERIAL) {
            ItemPaint.set(other, ItemPaint.all(paintOf(brush)));
        }
        return InteractionResultHolder.sidedSuccess(brush, level.isClientSide);
    }

    @Override
    //? if >=1.21 {
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
    //?} else {
    /*public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
    *///?}
        int paint = paintOf(stack);
        tooltip.add(Component.literal(Paint.isDye(paint) ? "dye: " + Paint.dyeName(paint) : Paint.finish(paint) == Paint.Finish.MATERIAL ? "material: " + Paint.materialName(paint)
                : String.format("#%06x, %s", Paint.rgb(paint), Paint.finish(paint).name().toLowerCase())));
    }

    /** Kept apart so the server never loads client classes. */
    private static final class ClientHooks {
        static void click(UseOnContext context) {
            com.goldskinmc.enchantingtablestyles.common.client.ClientBrush.click(context);
        }
    }
}
