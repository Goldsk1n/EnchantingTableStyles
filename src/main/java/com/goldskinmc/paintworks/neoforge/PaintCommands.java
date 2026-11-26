package com.goldskinmc.paintworks.neoforge;

import com.goldskinmc.paintworks.neoforge.Paintworks;
import com.goldskinmc.paintworks.core.Paint;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /paintworks colour #rrggbb} and {@code finish stain|light|paint} set the held Brush; {@code fill <from> <to> <colour>
 * <finish>} paints every face of the box's blocks that shows (load tests), {@code clear <from> <to>} takes it off, and
 * {@code stats} reports what is stored and sent.
 */
@EventBusSubscriber(modid = Paintworks.MOD_ID)
public final class PaintCommands {
    private PaintCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("paintworks").requires(s -> s.hasPermission(2))
                .then(Commands.literal("colour").then(Commands.argument("hex", StringArgumentType.word()).executes(PaintCommands::colour)))
                .then(Commands.literal("finish").then(Commands.argument("finish", StringArgumentType.word()).executes(PaintCommands::finish)))
                .then(Commands.literal("dye").then(Commands.argument("dye", StringArgumentType.word()).executes(c -> {
                    String name = StringArgumentType.getString(c, "dye");
                    if (!Paint.DYES.contains(name)) {
                        c.getSource().sendFailure(Component.literal("Dyes: " + String.join(", ", Paint.DYES)));
                        return 0;
                    }
                    return updateBrush(c, paint -> Paint.dye(name));
                })))
                .then(Commands.literal("material").then(Commands.argument("material", StringArgumentType.word()).executes(c -> {
                    String name = StringArgumentType.getString(c, "material");
                    if (!Paint.MATERIALS.contains(name) && !Paint.MASONRY.contains(name)) {
                        c.getSource().sendFailure(Component.literal("Materials: " + String.join(", ", Paint.MATERIALS) + "; masonry: "
                                + String.join(", ", Paint.MASONRY)));
                        return 0;
                    }
                    return updateBrush(c, paint -> Paint.material(name));
                })))
                .then(Commands.literal("fill").then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos()).then(Commands.argument("hex", StringArgumentType.word())
                                .then(Commands.argument("finish", StringArgumentType.word()).executes(c -> fill(c, false))))))
                        )
                .then(Commands.literal("clear").then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(c -> fill(c, true)))))
                .then(Commands.literal("stats").executes(PaintCommands::stats)));
    }

    private static int colour(CommandContext<CommandSourceStack> c) {
        int rgb;
        try {
            rgb = Paint.parseHex(StringArgumentType.getString(c, "hex"));
        } catch (NumberFormatException e) {
            c.getSource().sendFailure(Component.literal(e.getMessage()));
            return 0;
        }
        return updateBrush(c, paint -> Paint.of(rgb, Paint.finish(paint) == Paint.Finish.MATERIAL ? Paint.Finish.STAIN : Paint.finish(paint)));
    }

    private static int finish(CommandContext<CommandSourceStack> c) {
        Paint.Finish finish = Paint.Finish.valueOf(StringArgumentType.getString(c, "finish").toUpperCase());
        return updateBrush(c, paint -> Paint.of(Paint.finish(paint) == Paint.Finish.MATERIAL ? 0xC0392B : Paint.rgb(paint), finish));
    }

    private static int updateBrush(CommandContext<CommandSourceStack> c, java.util.function.IntUnaryOperator change) {
        ServerPlayer player = c.getSource().getPlayer();
        ItemStack stack = player == null ? ItemStack.EMPTY : player.getMainHandItem();
        if (!(stack.getItem() instanceof BrushItem)) {
            c.getSource().sendFailure(Component.literal("Hold a Brush"));
            return 0;
        }
        int paint = change.applyAsInt(BrushItem.paintOf(stack));
        stack.set(Paintworks.BRUSH_PAINT.get(), paint);
        c.getSource().sendSuccess(() -> Component.literal(Paint.isDye(paint) ? "Brush: dye " + Paint.dyeName(paint)
                : Paint.finish(paint) == Paint.Finish.MATERIAL ? "Brush: material " + Paint.materialName(paint)
                : String.format("Brush: #%06x %s", Paint.rgb(paint), Paint.finish(paint).name().toLowerCase())), false);
        return 1;
    }

    private static int fill(CommandContext<CommandSourceStack> c, boolean clear) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerLevel level = c.getSource().getLevel();
        BlockPos from = BlockPosArgument.getLoadedBlockPos(c, "from");
        BlockPos to = BlockPosArgument.getLoadedBlockPos(c, "to");
        int paint = 0;
        if (!clear) {
            paint = Paint.of(Paint.parseHex(StringArgumentType.getString(c, "hex")),
                    Paint.Finish.valueOf(StringArgumentType.getString(c, "finish").toUpperCase()));
        }
        int faces = fillBox(level, from, to, paint, clear);
        c.getSource().sendSuccess(() -> Component.literal((clear ? "Cleared " : "Painted ") + faces + " faces"), false);
        return faces;
    }

    /** Paints (or clears) every face of the box's non-air blocks that is not hidden by its neighbour; sends it per chunk. */
    public static int fillBox(ServerLevel level, BlockPos from, BlockPos to, int paint, boolean clear) {
        Map<ChunkPos, List<PaintNetwork.Entry>> byChunk = new HashMap<>();
        int faces = 0;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            int[] painted = new int[Paint.FACES];
            if (!clear) {
                for (Direction d : Direction.values()) {
                    BlockPos next = pos.relative(d);
                    if (net.minecraft.world.level.block.Block.shouldRenderFace(state, level, pos, d, next)) {
                        painted[d.get3DDataValue()] = paint;
                        faces++;
                    }
                }
                if (Paint.bare(painted)) {
                    continue;
                }
            }
            if (PaintServer.setQuietly(level, pos, clear ? null : painted)) {
                byChunk.computeIfAbsent(new ChunkPos(pos), k -> new ArrayList<>()).add(new PaintNetwork.Entry(pos.asLong(), painted));
            }
        }
        byChunk.forEach((chunk, entries) -> PaintServer.send(level, chunk, entries));
        return faces;
    }

    private static int stats(CommandContext<CommandSourceStack> c) {
        c.getSource().sendSuccess(() -> Component.literal(String.format("Paint payloads sent: %d, %d bytes", PaintServer.payloadsSent,
                PaintServer.bytesSent)), false);
        return 1;
    }
}
