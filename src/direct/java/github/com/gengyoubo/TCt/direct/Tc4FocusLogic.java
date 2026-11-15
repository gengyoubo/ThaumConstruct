package github.com.gengyoubo.TCt.direct;

import github.com.gengyoubo.TCt.compat.tc4.Tc4FocusAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.common.items.wands.ItemWandCasting;

/** Reads focus data inside MFCL's isolated 1.7.10 runtime. */
public final class Tc4FocusLogic implements Tc4FocusAccess {
    @Override public Object focusStack(Object value) {
        ItemStack stack = (ItemStack) value;
        ItemWandCasting wand = (ItemWandCasting) stack.getItem();
        return wand.getFocus(stack) == null ? null : wand.getFocusItem(stack);
    }

    private ItemFocusBasic focus(Object value) {
        return (ItemFocusBasic) ((ItemStack) value).getItem();
    }

    @Override public int color(Object stack) {
        return focus(stack).getFocusColor((ItemStack) stack);
    }

    @Override public String ornament(Object stack) {
        IIcon icon = focus(stack).getOrnament((ItemStack) stack);
        return icon == null ? null : icon.getIconName();
    }

    @Override public String depth(Object stack) {
        IIcon icon = focus(stack).getFocusDepthLayerIcon((ItemStack) stack);
        return icon == null ? null : icon.getIconName();
    }
}
