package com.example.rfbridge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mrcrayfish.furniture.refurbished.client.renderer.blockentity.ElectricBlockEntityRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Рисует родные узел и провода Refurbished (через его рендерер) и поверх них
 * FE-связи до привязанных машин. FE-связи видны, пока в руке FE-провод
 * или гаечный ключ Refurbished.
 */
public class FeAdapterRenderer implements BlockEntityRenderer<FeAdapterBlockEntity> {
    private static final int SEGMENTS = 16;

    private final ElectricBlockEntityRenderer<FeAdapterBlockEntity> delegate;

    public FeAdapterRenderer(BlockEntityRendererProvider.Context context) {
        this.delegate = new ElectricBlockEntityRenderer<>(context);
    }

    @Override
    public void render(FeAdapterBlockEntity adapter, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light, int overlay) {
        delegate.render(adapter, partialTick, poseStack, buffer, light, overlay);

        if (adapter.getTargets().isEmpty() || !holdingTool()) {
            return;
        }
        VertexConsumer lines = buffer.getBuffer(RenderType.lines());
        PoseStack.Pose pose = poseStack.last();
        BlockPos origin = adapter.getBlockPos();
        Vec3 from = new Vec3(0.5, 0.5, 0.5);

        for (BlockPos target : adapter.getTargets()) {
            Vec3 to = new Vec3(target.getX() - origin.getX() + 0.5,
                    target.getY() - origin.getY() + 0.5,
                    target.getZ() - origin.getZ() + 0.5);
            double sag = Math.min(1.0, from.distanceTo(to) * 0.08);

            Vec3 previous = from;
            for (int i = 1; i <= SEGMENTS; i++) {
                double t = i / (double) SEGMENTS;
                Vec3 next = new Vec3(
                        from.x + (to.x - from.x) * t,
                        from.y + (to.y - from.y) * t - sag * 4.0 * t * (1.0 - t),
                        from.z + (to.z - from.z) * t);
                Vec3 dir = next.subtract(previous).normalize();
                lines.vertex(pose.pose(), (float) previous.x, (float) previous.y, (float) previous.z)
                        .color(255, 170, 40, 255)
                        .normal(pose.normal(), (float) dir.x, (float) dir.y, (float) dir.z)
                        .endVertex();
                lines.vertex(pose.pose(), (float) next.x, (float) next.y, (float) next.z)
                        .color(255, 170, 40, 255)
                        .normal(pose.normal(), (float) dir.x, (float) dir.y, (float) dir.z)
                        .endVertex();
                previous = next;
            }
        }
    }

    private static boolean holdingTool() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        return isTool(player.getMainHandItem()) || isTool(player.getOffhandItem());
    }

    private static boolean isTool(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof FeWireItem) {
            return true;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && id.getNamespace().equals("refurbished_furniture") && id.getPath().equals("wrench");
    }

    @Override
    public boolean shouldRenderOffScreen(FeAdapterBlockEntity adapter) {
        return delegate.shouldRenderOffScreen(adapter);
    }

    @Override
    public int getViewDistance() {
        return delegate.getViewDistance();
    }

    @Override
    public boolean shouldRender(FeAdapterBlockEntity adapter, Vec3 cameraPos) {
        return delegate.shouldRender(adapter, cameraPos);
    }
}
