package com.kalapath.pioneercore.client;

import com.kalapath.pioneercore.power.PowerGrid;
import com.kalapath.pioneercore.power.PylonBlock;
import com.kalapath.pioneercore.power.PylonBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws sagging wires from a pylon to everything it is linked to. Red wires mean a blown fuse. */
public class PylonRenderer implements BlockEntityRenderer<PylonBlockEntity> {
    /** The pylon model is taller than its block; wires hang from its crossbar. */
    private static final double PYLON_TOP = 1.75;
    private static final double MACHINE_TOP = 1.0;
    private static final int SEGMENTS = 12;

    public PylonRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(PylonBlockEntity pylon, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (pylon.wires().isEmpty()) {
            return;
        }
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        int color = pylon.isTripped() ? 0xFFD03A2E : 0xFF26262B;
        Vec3 from = new Vec3(0.5, PYLON_TOP, 0.5);
        for (BlockPos target : pylon.wires()) {
            boolean toPylon = pylon.getLevel().getBlockState(target).getBlock() instanceof PylonBlock;
            Vec3 to = Vec3.atLowerCornerOf(target.subtract(pylon.getBlockPos())).add(0.5, toPylon ? PYLON_TOP : MACHINE_TOP, 0.5);
            double sag = from.distanceTo(to) * 0.06;
            Vec3 previous = from;
            for (int i = 1; i <= SEGMENTS; i++) {
                double t = (double) i / SEGMENTS;
                Vec3 point = from.lerp(to, t).subtract(0, sag * 4 * t * (1 - t), 0);
                line(lines, pose.last(), previous, point, color);
                previous = point;
            }
        }
    }

    private static void line(VertexConsumer lines, PoseStack.Pose pose, Vec3 a, Vec3 b, int color) {
        Vec3 normal = b.subtract(a).normalize();
        for (Vec3 v : new Vec3[] {a, b}) {
            lines.addVertex(pose, (float) v.x, (float) v.y, (float) v.z).setColor(color)
                    .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        }
    }

    @Override
    public AABB getRenderBoundingBox(PylonBlockEntity pylon) {
        return new AABB(pylon.getBlockPos()).inflate(PowerGrid.PYLON_RANGE + 1);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
