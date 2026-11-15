package github.com.gengyoubo.TCt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import github.com.gengyoubo.TCt.arcane.ArcaneAnvilBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

/** Renders the wand stored in the arcane anvil on its top surface. */
public final class ArcaneAnvilWandRenderer implements BlockEntityRenderer<ArcaneAnvilBlockEntity> {
    private final WandOnTableRenderer wandRenderer = new WandOnTableRenderer();

    @Override public void render(ArcaneAnvilBlockEntity tile, float partialTick, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (!tile.isRemoved() && tile.getLevel() != null) {
            wandRenderer.render(tile.wandSlot().getItem(0), tile.getLevel(), pose, buffers, light, overlay);
        }
    }
}
