package com.goldskinmc.paintworks.fabric.legacy;

import com.goldskinmc.paintworks.fabric.legacy.PaintworksFabric;
import com.goldskinmc.paintworks.core.Paint;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Takes paint off: the face looked at, the whole block when sneaking, or the item in the other hand when used in the air. */
public final class ScraperItem extends Item {
    public ScraperItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            BlockPos pos = context.getClickedPos();
            int[] faces = PaintServer.get(level, pos);
            if (faces == null) {
                return InteractionResult.PASS;
            }
            if (player.isShiftKeyDown()) {
                // Sneaking: everything, faces and areas
                PaintServer.set(server, pos, null);
            } else {
                int[] six = java.util.Arrays.copyOf(faces, Paint.FACES);
                six[context.getClickedFace().get3DDataValue()] = Paint.NONE;
                PaintServer.set(server, pos, Paint.withFaces(faces, six));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack scraper = player.getItemInHand(hand);
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!other.has(PaintworksFabric.ITEM_PAINT)) {
            return InteractionResultHolder.pass(scraper);
        }
        if (!level.isClientSide) {
            other.remove(PaintworksFabric.ITEM_PAINT);
        }
        return InteractionResultHolder.sidedSuccess(scraper, level.isClientSide);
    }
}
