package github.com.gengyoubo.TCt.client;

import github.com.gengyoubo.TCt.arcane.ArcaneAnvilBlockEntity;
import github.com.gengyoubo.TCt.stats.Aspect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.util.Map;

/** The same TC4 cloth, grid and aspect positions used by the arcane anvil screen. */
public final class ArcaneWandJeiBackground {
    private static final int[][] ASPECTS = {{72, 21}, {24, 43}, {24, 102}, {72, 124}, {120, 102}, {120, 43}};
    private ArcaneWandJeiBackground() { }

    public static void draw(GuiGraphics graphics, boolean sceptre, ItemStack result) {
        var texture = sceptre
                ? Tc4Textures.gui("gui_arcaneworkbench", "gui_arcaneworkbench_sceptre", Tc4GridEraser.keeping(
                        new int[]{1, 0}, new int[]{2, 0}, new int[]{1, 1}, new int[]{2, 1}, new int[]{0, 2}))
                : Tc4Textures.gui("gui_arcaneworkbench", "gui_arcaneworkbench_wand", Tc4GridEraser.keeping(
                        new int[]{2, 0}, new int[]{1, 1}, new int[]{0, 2}));
        if (texture.isPresent()) graphics.blit(texture.get(), 0, 0, 6, 5, 132, 136);
        else {
            graphics.fill(0, 0, 132, 136, 0xff03461a);
            int[][] cells = sceptre ? new int[][]{{58, 59}, {58, 35}, {82, 59}, {34, 83}, {82, 35}}
                    : new int[][]{{58, 59}, {82, 35}, {34, 83}};
            for (int[] cell : cells) {
                graphics.fill(cell[0] - 1, cell[1] - 1, cell[0] + 17, cell[1] + 17, 0xff756d5c);
                graphics.fill(cell[0], cell[1], cell[0] + 16, cell[1] + 16, 0xff29251e);
            }
        }
        Map<Aspect, Integer> costs = result.isEmpty() ? Map.of() : ArcaneAnvilBlockEntity.cost(result);
        var font = Minecraft.getInstance().font;
        Aspect[] aspects = Aspect.values();
        for (int i = 0; i < aspects.length; i++) {
            var aspect = aspects[i];
            int x = ASPECTS[i][0] - 6, y = ASPECTS[i][1] - 5;
            int rgb = aspect.getColor().getValue(), amount = costs.getOrDefault(aspect, 0);
            float alpha = amount > 0 ? 1f : 0.3f;
            var icon = Tc4Textures.aspect(aspect.getId());
            if (icon.isPresent()) {
                graphics.setColor(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, alpha);
                graphics.blit(icon.get(), x - 8, y - 8, 0, 0, 16, 16, 16, 16);
                graphics.setColor(1, 1, 1, 1);
            } else graphics.fill(x - 4, y - 4, x + 4, y + 4, Math.round(alpha * 255) << 24 | rgb);
            if (amount > 0) {
                String value = BigDecimal.valueOf(amount, 2).stripTrailingZeros().toPlainString();
                graphics.drawString(font, value, x + 9 - font.width(value), y + 1, 0xffffffff, true);
            }
        }
    }
}
