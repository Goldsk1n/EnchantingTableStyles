package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Day 4 probe: the server half on Fabric 26.3, as small as P11 needs. Paint is kept per level in memory (no saving: storage
 * was proven on NeoForge), sent to everyone in the level when it changes and to a player when they join.
 * {@code /enchantingtablestyles face <pos> <down|up|north|south|west|east|all> <hex>}, {@code fill <from> <to> <hex>} (faces that
 * show), {@code clear <from> <to>}.
 */
public final class EnchantingTableStylesFabric implements ModInitializer {
    public static final String MOD_ID = "enchantingtablestyles";
    private static final Map<ServerLevel, Long2ObjectOpenHashMap<int[]>> PAINT = new WeakHashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(PaintPayload.TYPE, PaintPayload.CODEC);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            Long2ObjectOpenHashMap<int[]> paint = PAINT.get(player.level());
            if (paint != null && !paint.isEmpty()) {
                List<PaintPayload.Entry> entries = new ArrayList<>();
                paint.long2ObjectEntrySet().forEach(e -> entries.add(new PaintPayload.Entry(e.getLongKey(), e.getValue())));
                ServerPlayNetworking.send(player, new PaintPayload(entries));
            }
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(Commands.literal("enchantingtablestyles")
                .then(Commands.literal("face").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.argument("face", StringArgumentType.word()).then(Commands.argument("hex", StringArgumentType.word())
                                .executes(EnchantingTableStylesFabric::face)))))
                .then(Commands.literal("fill").then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos()).then(Commands.argument("hex", StringArgumentType.word())
                                .executes(c -> fill(c, false))))))
                .then(Commands.literal("clear").then(Commands.argument("from", BlockPosArgument.blockPos())
                        .then(Commands.argument("to", BlockPosArgument.blockPos()).executes(c -> fill(c, true)))))));
    }

    private static int face(CommandContext<CommandSourceStack> c) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos pos = BlockPosArgument.getBlockPos(c, "pos");
        String which = StringArgumentType.getString(c, "face");
        int paint = Paint.of(Paint.parseHex(StringArgumentType.getString(c, "hex")), Paint.Finish.STAIN);
        int[] faces = PAINT.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>()).getOrDefault(pos.asLong(), new int[Paint.FACES]).clone();
        if (which.equals("all")) {
            java.util.Arrays.fill(faces, paint);
        } else {
            faces[Direction.byName(which).get3DDataValue()] = paint;
        }
        set(level, List.of(new PaintPayload.Entry(pos.asLong(), faces)));
        return 1;
    }

    private static int fill(CommandContext<CommandSourceStack> c, boolean clear) {
        ServerLevel level = c.getSource().getLevel();
        BlockPos from = BlockPosArgument.getBlockPos(c, "from");
        BlockPos to = BlockPosArgument.getBlockPos(c, "to");
        int paint = clear ? 0 : Paint.of(Paint.parseHex(StringArgumentType.getString(c, "hex")), Paint.Finish.STAIN);
        List<PaintPayload.Entry> entries = new ArrayList<>();
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            int[] faces = new int[Paint.FACES];
            if (!clear) {
                for (Direction d : Direction.values()) {
                    if (Block.shouldRenderFace(state, level.getBlockState(pos.relative(d)), d)) {
                        faces[d.get3DDataValue()] = paint;
                        count++;
                    }
                }
            }
            entries.add(new PaintPayload.Entry(pos.asLong(), faces));
        }
        set(level, entries);
        int faces = count;
        c.getSource().sendSuccess(() -> Component.literal((clear ? "Cleared " : "Painted ") + faces + " faces"), false);
        return faces;
    }

    private static void set(ServerLevel level, List<PaintPayload.Entry> entries) {
        Long2ObjectOpenHashMap<int[]> paint = PAINT.computeIfAbsent(level, l -> new Long2ObjectOpenHashMap<>());
        for (PaintPayload.Entry e : entries) {
            if (Paint.bare(e.faces())) {
                paint.remove(e.pos());
            } else {
                paint.put(e.pos(), e.faces());
            }
        }
        PaintPayload payload = new PaintPayload(entries);
        for (ServerPlayer player : level.players()) {
            ServerPlayNetworking.send(player, payload);
        }
    }
}
