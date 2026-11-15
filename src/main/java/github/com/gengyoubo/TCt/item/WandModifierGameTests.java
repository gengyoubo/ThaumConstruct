package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.compat.tc4.WandWarpRedirect;
import github.com.gengyoubo.mfcl.api.LegacyObject;
import github.com.gengyoubo.mfcl.api.LegacyRedirects;
import github.com.gengyoubo.mfcl.api.MfclApi;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.common.util.FakePlayerFactory;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import java.util.concurrent.atomic.AtomicReference;

@GameTestHolder(TCt.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WandModifierGameTests {
    private WandModifierGameTests() { }

    private static ItemStack build(WandItem item) {
        var wood = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:wood"));
        var iron = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:iron"));
        return ToolBuildHandler.buildItemFromMaterials(item, item.kind() == WandItem.Kind.SCEPTRE
                ? MaterialNBT.of(wood, iron, iron, iron) : MaterialNBT.of(wood, iron, iron));
    }

    private static void check(WandItem item, String modifier, boolean allowed) {
        ToolStack tool = ToolStack.from(build(item));
        tool.addModifier(new ModifierId("tconstruct:" + modifier), 1);
        if ((tool.tryValidate() == null) != allowed)
            throw new AssertionError(item.kind() + " / " + modifier + " validation: " + tool.tryValidate());
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void categoriesAndWarp(GameTestHelper helper) {
        for (WandItem item : new WandItem[] {TCtItems.WAND.get(), TCtItems.SCEPTRE.get(), TCtItems.STAFF.get()}) {
            check(item, "writable", true);
            check(item, "rebalanced", true);
            check(item, "bucketing", item.kind() == WandItem.Kind.SCEPTRE);
            check(item, "sharpness", item.kind() == WandItem.Kind.STAFF);
            check(item, "silky", false);
            ItemStack stack = build(item);
            if (WandWarpRedirect.warp(stack) != 0) throw new AssertionError("Unmodified wand has warp");
            ToolStack.from(stack).addModifier(new ModifierId("tconstruct:rebalanced"), 1);
            if (WandWarpRedirect.warp(stack) != 1) throw new AssertionError("Rebalanced wand is missing warp");
        }
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        ItemStack held = build(TCtItems.WAND.get());
        ToolStack.from(held).addModifier(new ModifierId("tconstruct:rebalanced"), 1);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        var handler = new AtomicReference<LegacyRedirects.Handler>();
        new WandWarpRedirect().register((caller, owner, name, descriptor, h) -> handler.set(h));
        MfclApi.runtime().orElseThrow().withPlayer(player, old -> {
            try {
                Object result = handler.get().handle(new LegacyRedirects.Call() {
                    public String caller() { return "test"; }
                    public LegacyObject receiver() { return null; }
                    public Object[] arguments() { return new Object[]{old}; }
                    public Object proceed(Object... values) { return 4; }
                });
                if (!Integer.valueOf(5).equals(result)) throw new AssertionError("Held wand did not add gear warp: " + result);
            } catch (Throwable error) {
                throw new AssertionError("Failed to calculate held wand warp", error);
            }
            return null;
        });
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }
}
