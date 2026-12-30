package com.kalapath.pioneercore.item;

import com.kalapath.pioneercore.block.DepositBlock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Points to the nearest deposit of each kind in the loaded chunks around the player. */
public class ScannerItem extends Item {
    private static final int CHUNK_RADIUS = 8;
    private static final String[] COMPASS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    public ScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, 40);
        level.playSound(player, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.6F, 1.6F);
        if (level instanceof ServerLevel server) {
            Map<DepositBlock, BlockPos> found = scan(server, player.blockPosition());
            if (found.isEmpty()) {
                player.sendSystemMessage(Component.translatable("message.pioneercore.scanner.none").withStyle(ChatFormatting.RED));
            }
            found.forEach((deposit, pos) -> player.sendSystemMessage(describe(server, player, deposit, pos)));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static Map<DepositBlock, BlockPos> scan(ServerLevel level, BlockPos origin) {
        Map<DepositBlock, BlockPos> nearest = new LinkedHashMap<>();
        int centerX = SectionPos.blockToSectionCoord(origin.getX());
        int centerZ = SectionPos.blockToSectionCoord(origin.getZ());
        for (int cx = centerX - CHUNK_RADIUS; cx <= centerX + CHUNK_RADIUS; cx++) {
            for (int cz = centerZ - CHUNK_RADIUS; cz <= centerZ + CHUNK_RADIUS; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int i = 0; i < chunk.getSectionsCount(); i++) {
                    LevelChunkSection section = chunk.getSection(i);
                    // The palette check skips nearly every section without looking at its blocks.
                    if (!section.hasOnlyAir() && section.maybeHas(state -> state.getBlock() instanceof DepositBlock)) {
                        scanSection(section, SectionPos.of(cx, chunk.getSectionYFromSectionIndex(i), cz).origin(), origin, nearest);
                    }
                }
            }
        }
        return nearest;
    }

    private static void scanSection(LevelChunkSection section, BlockPos corner, BlockPos origin, Map<DepositBlock, BlockPos> nearest) {
        for (BlockPos local : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
            BlockState state = section.getBlockState(local.getX(), local.getY(), local.getZ());
            if (state.getBlock() instanceof DepositBlock deposit) {
                nearest.merge(deposit, corner.offset(local), (a, b) -> a.distSqr(origin) <= b.distSqr(origin) ? a : b);
            }
        }
    }

    private static Component describe(ServerLevel level, Player player, DepositBlock deposit, BlockPos pos) {
        double dx = pos.getX() + 0.5 - player.getX();
        double dz = pos.getZ() + 0.5 - player.getZ();
        int distance = (int) Math.sqrt(dx * dx + dz * dz);
        // Same convention as player yaw: 0 is south, 90 is west.
        int octant = Mth.floor(Math.toDegrees(Mth.atan2(-dx, dz)) / 45.0 + 0.5) & 7;
        return Component.translatable("message.pioneercore.scanner.found", deposit.getName(),
                level.getBlockState(pos).getValue(DepositBlock.RICHNESS).label(), distance,
                Component.translatable("direction.pioneercore." + COMPASS[octant]), pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.AQUA);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
