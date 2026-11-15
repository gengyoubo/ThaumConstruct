package github.com.gengyoubo.TCt.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import github.com.gengyoubo.TCt.item.WandItem;
import github.com.gengyoubo.mfcl.bridge.LegacyVertexStream;
import github.com.gengyoubo.mfcl.client.LegacyBlockEntityRenderer;
import github.com.gengyoubo.mfcl.content.LegacyBlockEntity;
import github.com.gengyoubo.mfcl.content.ModernContentBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Keep MFCL's original tile rendering, but draw TCt wands on worktables with their native model. */
public final class ArcaneWorkbenchWandRenderer implements BlockEntityRenderer<LegacyBlockEntity> {
    private static final String TABLE_TEXTURE = "thaumcraft:textures/models/worktable.png";
    private final ModernContentBridge bridge;
    private final LegacyBlockEntityRenderer original;
    private final WandOnTableRenderer wandRenderer = new WandOnTableRenderer();
    private final Map<LegacyBlockEntity, Long> retryAfter = new WeakHashMap<>();

    public ArcaneWorkbenchWandRenderer(ModernContentBridge bridge) {
        this.bridge = bridge;
        original = new LegacyBlockEntityRenderer(bridge);
    }

    @Override public void render(LegacyBlockEntity tile, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
        if (tile.isRemoved() || tile.getLevel() == null || tile.getLevel() != Minecraft.getInstance().level) return;
        var block = bridge.legacyBlock(tile.getBlockState());
        if (!block.legacyKey().equals("Thaumcraft:blockTable") || block.metadata() != 15
                || System.nanoTime() < retryAfter.getOrDefault(tile, 0L)) {
            original.render(tile, partial, pose, buffers, light, overlay);
            return;
        }
        try {
            ItemStack wand = tile.getCapability(ForgeCapabilities.ITEM_HANDLER).resolve()
                    .filter(inventory -> inventory.getSlots() > 10)
                    .map(inventory -> inventory.getStackInSlot(10)).orElse(ItemStack.EMPTY);
            if (!(wand.getItem() instanceof WandItem)) {
                original.render(tile, partial, pose, buffers, light, overlay);
                return;
            }
            var mc = Minecraft.getInstance();
            var camera = mc.gameRenderer.getMainCamera();
            var eye = camera.getPosition();
            var rendering = bridge.blockRendering().tiles();
            rendering.view(bridge.services().worlds().bound(tile.getLevel()), eye.x, eye.y, eye.z,
                    camera.getYRot(), camera.getXRot(), mc.player == null ? 0 : mc.player.tickCount,
                    mc.player == null ? null : bridge.renderSnapshot(mc.player.getMainHandItem()));
            var pos = tile.getBlockPos();
            var primitives = rendering.capture(tile.legacyOrNull(), partial,
                    pos.getX() - eye.x, pos.getY() - eye.y, pos.getZ() - eye.z);
            List<LegacyVertexStream.Primitive> table = primitives.stream()
                    .filter(primitive -> TABLE_TEXTURE.equalsIgnoreCase(primitive.texture())).toList();
            if (table.isEmpty()) {
                // If another TC4 version changes the table model, keep its complete original rendering.
                original.render(tile, partial, pose, buffers, light, overlay);
                return;
            }
            original.render(table, pose, buffers, light, overlay);
            wandRenderer.render(wand, tile.getLevel(), pose, buffers, light, overlay);
            retryAfter.remove(tile);
        } catch (Exception | LinkageError failure) {
            retryAfter.put(tile, System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(5));
            LogUtils.getLogger().warn("Cannot render Tinkers wand on arcane worktable at {}; falling back to TC4", tile.getBlockPos(), failure);
            original.render(tile, partial, pose, buffers, light, overlay);
        }
    }

    @Override public boolean shouldRenderOffScreen(LegacyBlockEntity tile) { return original.shouldRenderOffScreen(tile); }
}
