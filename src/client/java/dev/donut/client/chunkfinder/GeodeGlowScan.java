// SPDX-License-Identifier: GPL-3.0-only
package dev.donut.client.chunkfinder;

import java.util.function.LongConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** Light observations are attached only to identified amethyst in received block states. */
public final class GeodeGlowScan {
    public static final int MIN_Y = -58;
    public static final int MAX_Y = 30;

    public static boolean isBud(BlockState state) {
        return state.is(Blocks.SMALL_AMETHYST_BUD) || state.is(Blocks.MEDIUM_AMETHYST_BUD)
                || state.is(Blocks.LARGE_AMETHYST_BUD) || state.is(Blocks.AMETHYST_CLUSTER);
    }

    public int scan(ClientLevel level, LevelChunk chunk, LongConsumer hit) {
        int count = 0;
        var pos = new BlockPos.MutableBlockPos();
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            int baseY = (i + chunk.getMinSectionY()) * 16;
            if (baseY > MAX_Y || baseY + 15 < MIN_Y || section.hasOnlyAir()
                    || !section.getStates().maybeHas(GeodeGlowScan::isBud)) continue;
            for (int y = Math.max(MIN_Y, baseY); y <= Math.min(MAX_Y, baseY + 15); y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (!isBud(section.getBlockState(x, y & 15, z))) continue;
                        pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                        if (level.getBrightness(LightLayer.BLOCK, pos) <= 0) continue;
                        count++;
                        if (hit != null) hit.accept(pos.asLong());
                    }
                }
            }
        }
        return count;
    }
}
