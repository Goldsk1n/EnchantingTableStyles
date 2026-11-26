package com.goldskinmc.paintworks.neoforge.client;

import com.goldskinmc.paintworks.core.Paint;
import com.goldskinmc.paintworks.neoforge.PaintNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The client's half of a Brush click: which painted area of the texture is under the cursor. It finds the face's quad of
 * the block's bare model that contains the click, works out the texture pixel there from the quad's corners, and looks it up
 * in the texture's mask. Sneaking paints the whole block, so it sends no area.
 */
public final class ClientBrush {
    private static final int STRIDE = 8;

    private ClientBrush() {
    }

    public static void click(UseOnContext context) {
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        if (!sneaking && context.getPlayer() != null) {
            // The enchanting table's book floats outside the block's shape: a ray that meets it before the clicked face paints its cover
            Vec3 eye = context.getPlayer().getEyePosition();
            BlockPos book = com.goldskinmc.paintworks.neoforge.BookHit.find(context.getLevel(), eye, context.getPlayer().getLookAngle(),
                    eye.distanceTo(context.getClickLocation()) + 0.01);
            if (book != null) {
                PacketDistributor.sendToServer(new PaintNetwork.ClickPayload(book, Direction.UP.get3DDataValue(), false, Paint.areaKey("cover")));
                return;
            }
        }
        String area = sneaking ? null : areaAt(context.getClickedPos(), context.getClickedFace(), context.getClickLocation());
        PacketDistributor.sendToServer(new PaintNetwork.ClickPayload(context.getClickedPos(), context.getClickedFace().get3DDataValue(), sneaking,
                area == null ? 0 : Paint.areaKey(area)));
    }

    /** The painted area under a click, or null when the face has none there. */
    @Nullable
    public static String areaAt(BlockPos pos, Direction face, Vec3 hit) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return null;
        }
        BlockState state = level.getBlockState(pos);
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        if (model instanceof PaintedBlockModel painted) {
            model = painted.original();
        }
        ModelData data = model.getModelData(level, pos, state, ModelData.EMPTY);
        float[] local = {(float) (hit.x - pos.getX()), (float) (hit.y - pos.getY()), (float) (hit.z - pos.getZ())};
        RandomSource random = RandomSource.create();
        random.setSeed(state.getSeed(pos));
        for (RenderType layer : model.getRenderTypes(state, random, data)) {
            for (Direction side : new Direction[] {face, null}) {
                random.setSeed(state.getSeed(pos));
                for (BakedQuad quad : model.getQuads(state, side, random, data, layer)) {
                    TextureAtlasSprite sprite = quad.getSprite();
                    if (quad.getDirection() != face || sprite == null) {
                        continue;
                    }
                    RegionSprites.Mask mask = RegionSprites.mask(sprite.contents().name());
                    if (mask == null) {
                        continue;
                    }
                    float[] uv = uvAt(quad, local, face);
                    if (uv == null) {
                        continue;
                    }
                    int x = (int) Math.floor((uv[0] - sprite.getU0()) / (sprite.getU1() - sprite.getU0()) * mask.width());
                    int y = (int) Math.floor((uv[1] - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * mask.height());
                    String area = mask.at(Math.clamp(x, 0, mask.width() - 1), Math.clamp(y, 0, mask.height() - 1));
                    if (area != null) {
                        return area;
                    }
                }
            }
        }
        return null;
    }

    /** The UV at a point on the quad's plane (block-local), or null when the point is off the quad. */
    @Nullable
    static float[] uvAt(BakedQuad quad, float[] p, Direction face) {
        int[] v = quad.getVertices();
        int n = face.getAxis().ordinal();
        int a = (n + 1) % 3;
        int b = (n + 2) % 3;
        float[][] pos = new float[4][3];
        float[][] uv = new float[4][2];
        float minA = Float.MAX_VALUE;
        float maxA = -Float.MAX_VALUE;
        float minB = Float.MAX_VALUE;
        float maxB = -Float.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) {
                pos[i][k] = Float.intBitsToFloat(v[i * STRIDE + k]);
            }
            uv[i][0] = Float.intBitsToFloat(v[i * STRIDE + 4]);
            uv[i][1] = Float.intBitsToFloat(v[i * STRIDE + 5]);
            minA = Math.min(minA, pos[i][a]);
            maxA = Math.max(maxA, pos[i][a]);
            minB = Math.min(minB, pos[i][b]);
            maxB = Math.max(maxB, pos[i][b]);
        }
        float eps = 1e-3f;
        if (Math.abs(pos[0][n] - p[n]) > 0.03f || p[a] < minA - eps || p[a] > maxA + eps || p[b] < minB - eps || p[b] > maxB + eps) {
            return null;
        }
        // UV is affine in the face's two axes: solve it from three corners that are not in a line
        for (int[] tri : new int[][] {{0, 1, 2}, {0, 2, 3}, {0, 1, 3}}) {
            float a0 = pos[tri[0]][a], b0 = pos[tri[0]][b];
            float a1 = pos[tri[1]][a], b1 = pos[tri[1]][b];
            float a2 = pos[tri[2]][a], b2 = pos[tri[2]][b];
            float det = (a1 - a0) * (b2 - b0) - (a2 - a0) * (b1 - b0);
            if (Math.abs(det) < 1e-6f) {
                continue;
            }
            float s = ((p[a] - a0) * (b2 - b0) - (a2 - a0) * (p[b] - b0)) / det;
            float t = ((a1 - a0) * (p[b] - b0) - (p[a] - a0) * (b1 - b0)) / det;
            float[] out = new float[2];
            for (int k = 0; k < 2; k++) {
                out[k] = uv[tri[0]][k] + s * (uv[tri[1]][k] - uv[tri[0]][k]) + t * (uv[tri[2]][k] - uv[tri[0]][k]);
            }
            return out;
        }
        return null;
    }
}
