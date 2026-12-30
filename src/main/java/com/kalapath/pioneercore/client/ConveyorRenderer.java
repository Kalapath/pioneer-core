package com.kalapath.pioneercore.client;

import com.kalapath.pioneercore.block.ConveyorBlockEntity;
import com.kalapath.pioneercore.block.LiftBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws the items riding on belts and lifts. */
public class ConveyorRenderer implements BlockEntityRenderer<ConveyorBlockEntity> {
    private final ItemRenderer itemRenderer;

    public ConveyorRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ConveyorBlockEntity belt, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (belt.items().isEmpty()) {
            return;
        }
        Direction out = belt.outputSide();
        boolean lift = belt.getBlockState().getBlock() instanceof LiftBlock;
        for (ConveyorBlockEntity.BeltItem item : belt.items()) {
            float progress = Mth.lerp(partialTick, item.lastProgress, item.progress);
            // Belts run edge to edge; lifts start in the middle of the shaft.
            float offset = lift ? progress * 0.5F : progress - 0.5F;
            pose.pushPose();
            if (out == Direction.UP) {
                pose.translate(0.5F, 0.3F + progress, 0.5F);
            } else {
                pose.translate(0.5F + out.getStepX() * offset, 0.3F, 0.5F + out.getStepZ() * offset);
            }
            pose.mulPose(Axis.YP.rotationDegrees(-out.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.7F, 0.7F, 0.7F);
            itemRenderer.renderStatic(item.stack, ItemDisplayContext.FIXED, light, overlay, pose, buffers, belt.getLevel(), 0);
            pose.popPose();
        }
    }
}
