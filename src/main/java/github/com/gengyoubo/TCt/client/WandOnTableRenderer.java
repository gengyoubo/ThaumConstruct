package github.com.gengyoubo.TCt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import github.com.gengyoubo.TCt.item.WandItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Draws a wand resting in the same position as on the TC4 arcane worktable. */
final class WandOnTableRenderer {
    private final WandRenderer wandRenderer = new WandRenderer();

    void render(ItemStack wand, Level level, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (wand.isEmpty()) return;
        pose.pushPose();
        try {
            pose.translate(0.5, 1.095, 0.5);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.mulPose(Axis.ZP.rotationDegrees(70));
            pose.scale(0.5f, 0.5f, 0.5f);
            pose.translate(-0.5, -0.5, -0.5);
            if (wand.getItem() instanceof WandItem) {
                wandRenderer.renderByItem(wand, ItemDisplayContext.FIXED, pose, buffers, light, overlay);
            } else {
                Minecraft.getInstance().getItemRenderer().renderStatic(wand, ItemDisplayContext.FIXED,
                        light, overlay, pose, buffers, level, 0);
            }
        } finally {
            pose.popPose();
        }
    }
}
