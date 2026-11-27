package com.goldskinmc.enchantingtablestyles.common;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Which enchanting table's book a look ray meets: the book floats over the table, outside its block shape, so the game's
 * own hit test passes through it. Its box, in the table's block: x and z 0.2-0.8, y 0.75-1.1 (the book bobs about 0.85 and
 * turns to face the player, so the box is the space it turns in). Shared by both sides: the client asks on a click on a
 * block, the server on a click in the air.
 */
public final class BookHit {
    private static final AABB BOOK = new AABB(0.2, 0.75, 0.2, 0.8, 1.1, 0.8);

    private BookHit() {
    }

    /** The nearest table whose book the ray from {@code eye} along {@code look} meets within {@code reach}, or null. */
    @Nullable
    public static BlockPos find(Level level, Vec3 eye, Vec3 look, double reach) {
        Vec3 dir = look.normalize();
        Vec3 end = eye.add(dir.scale(reach));
        Set<BlockPos> tables = new LinkedHashSet<>();
        for (double t = 0; t <= reach; t += 0.25) {
            BlockPos at = BlockPos.containing(eye.add(dir.scale(t)));
            for (BlockPos pos : new BlockPos[] {at, at.below()}) {
                if (level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) {
                    tables.add(pos.immutable());
                }
            }
        }
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : tables) {
            var hit = BOOK.move(pos).clip(eye, end);
            if (hit.isPresent() && hit.get().distanceTo(eye) < bestDistance) {
                bestDistance = hit.get().distanceTo(eye);
                best = pos;
            }
        }
        return best;
    }
}
