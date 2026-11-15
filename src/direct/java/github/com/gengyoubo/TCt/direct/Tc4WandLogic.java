package github.com.gengyoubo.TCt.direct;

import github.com.gengyoubo.TCt.compat.tc4.Tc4WandAccess;
import net.minecraft.item.ItemStack;
import thaumcraft.common.items.wands.ItemWandCasting;

/** Loaded by MFCL beside TC4, so these are the real 1.7.10 classes. */
public final class Tc4WandLogic implements Tc4WandAccess {
    private ItemWandCasting wand(Object value) {
        return (ItemWandCasting) ((ItemStack) value).getItem();
    }

    @Override public boolean isStaff(Object stack) {
        return wand(stack).isStaff((ItemStack) stack);
    }

    @Override public boolean isSceptre(Object stack) {
        return wand(stack).isSceptre((ItemStack) stack);
    }

    @Override public int getMaxVis(Object stack) {
        return wand(stack).getMaxVis((ItemStack) stack);
    }
}
