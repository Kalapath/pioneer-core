package com.kalapath.pioneercore.world;

import com.kalapath.pioneercore.block.DepositBlock;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

/** A patch of rubble on the surface with one to three deposit blocks of the same richness in the middle. */
public class DepositFeature extends Feature<BlockStateConfiguration> {
    private static final int RADIUS = 3;

    public DepositFeature(Codec<BlockStateConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos center = surface(level, context.origin());
        if (!level.getFluidState(center).isEmpty() || !level.getBlockState(center).isSolidRender(level, center)) {
            return false;
        }

        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                BlockPos ground = surface(level, center.offset(x, 0, z));
                boolean inPatch = x * x + z * z <= RADIUS * RADIUS - random.nextInt(4);
                if (inPatch && Math.abs(ground.getY() - center.getY()) <= 2 && level.getFluidState(ground).isEmpty()) {
                    level.setBlock(ground, rubble(random), Block.UPDATE_CLIENTS);
                    level.setBlock(ground.below(), rubble(random), Block.UPDATE_CLIENTS);
                }
            }
        }

        DepositBlock.Richness[] levels = DepositBlock.Richness.values();
        BlockState deposit = context.config().state.setValue(DepositBlock.RICHNESS, levels[random.nextInt(levels.length)]);
        level.setBlock(center, deposit, Block.UPDATE_CLIENTS);
        // Two blocks apart, so every deposit has room for its own drill and belt.
        for (int extra = random.nextInt(3), i = 0; i < extra; i++) {
            BlockPos pos = surface(level, center.offset(i == 0 ? 2 : -2, 0, 0));
            if (level.getFluidState(pos).isEmpty()) {
                level.setBlock(pos, deposit, Block.UPDATE_CLIENTS);
            }
        }
        return true;
    }

    private static BlockPos surface(WorldGenLevel level, BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos).below();
    }

    private static BlockState rubble(RandomSource random) {
        return switch (random.nextInt(4)) {
            case 0 -> Blocks.COBBLESTONE.defaultBlockState();
            case 1 -> Blocks.ANDESITE.defaultBlockState();
            case 2 -> Blocks.TUFF.defaultBlockState();
            default -> Blocks.STONE.defaultBlockState();
        };
    }
}
