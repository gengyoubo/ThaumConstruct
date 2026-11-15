package github.com.gengyoubo.TCt.compat.tc4;

import github.com.gengyoubo.TCt.item.WandItem;
import github.com.gengyoubo.mfcl.api.LegacyMappings;
import github.com.gengyoubo.mfcl.api.LegacyObject;
import github.com.gengyoubo.mfcl.api.LegacyRedirects;
import github.com.gengyoubo.mfcl.api.MfclApi;
import github.com.gengyoubo.mfcl.api.mla.LegacyMethod;
import github.com.gengyoubo.mfcl.api.mla.LegacyType;
import github.com.gengyoubo.mfcl.api.spi.LegacyRedirectProvider;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.server.ServerLifecycleHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** Adds the held wand's warp to TC4's normal equipment warp calculation. */
public final class WandWarpRedirect implements LegacyRedirectProvider {
    private static final ModifierId REBALANCED = new ModifierId("tconstruct:rebalanced");

    @LegacyType(type=EntityPlayer.class)
    public interface OldPlayer {
        @LegacyMethod(name = "func_70694_bm", descriptor = "()Lnet/minecraft/item/ItemStack;")
        LegacyObject held();
        @LegacyMethod(name = "func_70005_c_", descriptor = "()Ljava/lang/String;")
        String name();
    }

    public static int warp(ItemStack stack) {
        return stack.getItem() instanceof WandItem && ToolStack.isInitialized(stack)
                && ToolStack.from(stack).getUpgrades().getLevel(REBALANCED) > 0 ? 1 : 0;
    }

    @Override public void register(LegacyRedirects redirects) {
        redirects.redirect("thaumcraft.common.lib.WarpEvents", "thaumcraft.common.lib.WarpEvents", "getWarpFromGear",
                "(Lnet/minecraft/entity/player/EntityPlayer;)I", call -> {
                    int original = (Integer) call.proceed();
                    var runtime = MfclApi.runtime().orElse(null);
                    if (runtime == null || !(call.arguments()[0] instanceof LegacyObject player)) return original;
                    OldPlayer oldPlayer = runtime.accessor(OldPlayer.class, player);
                    var server = ServerLifecycleHooks.getCurrentServer();
                    var modernPlayer = server == null ? null : server.getPlayerList().getPlayerByName(oldPlayer.name());
                    if (modernPlayer != null) {
                        return original + Math.max(warp(modernPlayer.getMainHandItem()), warp(modernPlayer.getOffhandItem()));
                    }
                    LegacyObject held = oldPlayer.held();
                    if (held == null) return original;
                    ItemStack stack = runtime.mappings().toHost(LegacyMappings.ITEM_STACK, held, ItemStack.class).orElse(ItemStack.EMPTY);
                    return original + warp(stack);
                });
    }
}
