package github.com.gengyoubo.TCt.compat.tc4;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.item.TCtItems;
import github.com.gengyoubo.mfcl.api.LegacyMappings;
import github.com.gengyoubo.mfcl.api.LegacyObject;
import github.com.gengyoubo.mfcl.api.LegacyRuntime;
import github.com.gengyoubo.mfcl.api.LegacyStack;
import github.com.gengyoubo.mfcl.api.MfclApi;
import github.com.gengyoubo.mfcl.api.mla.LegacyMethod;
import github.com.gengyoubo.mfcl.api.mla.LegacyType;
import github.com.gengyoubo.tcmodern.api.wand.TcWandVis;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

@GameTestHolder(TCt.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WandFocusGameTests {
    @LegacyType("thaumcraft.common.items.wands.ItemWandCasting")
    public interface Wand {
        @LegacyMethod(name = "setFocus", descriptor = "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)V")
        void setFocus(LegacyObject wand, LegacyObject focus);
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void focusAppearance(GameTestHelper helper) {
        var wood = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:wood"));
        var iron = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:iron"));
        ItemStack wand = ToolBuildHandler.buildItemFromMaterials(TCtItems.WAND.get(), MaterialNBT.of(wood, iron, iron));
        if (WandFocusAppearance.get(wand) != null) throw new AssertionError("Empty wand has a focus appearance");
        var runtime = MfclApi.runtime().orElseThrow();
        if (!runtime.supports(github.com.gengyoubo.mfcl.api.LegacyFeatures.DIRECT)
                || WandFocusAppearance.access(runtime) != WandFocusAppearance.access(runtime))
            throw new AssertionError("Direct focus access is unavailable or not reused");
        String focusKey = runtime.registryKeys(LegacyRuntime.Registry.ITEM).stream()
                .filter(key -> key.equalsIgnoreCase("Thaumcraft:FocusFire")).findFirst().orElseThrow();
        var host = Tc4WandBridge.toHost(wand);
        var legacy = runtime.mappings().toLegacy(LegacyMappings.ITEM_STACK, host).orElseThrow();
        var item = runtime.accessor(TcWandVis.Stack.class, legacy).item();
        runtime.accessor(Wand.class, item).setFocus(legacy, runtime.stack(new LegacyStack(focusKey, 0, 1, "{}")));
        var direct = WandFocusAppearance.access(runtime);
        var directFocus = direct.focusStack(legacy);
        if (directFocus == null || direct.color(directFocus) != 15028484)
            throw new AssertionError("Direct focus access returned the wrong fire focus");
        Tc4WandBridge.fromHost(runtime.mappings().toHost(LegacyMappings.ITEM_STACK, legacy, ItemStack.class).orElseThrow(), wand);
        var appearance = WandFocusAppearance.get(wand);
        if (appearance == null || appearance.color() != 15028484)
            throw new AssertionError("Fire focus appearance was not recovered: " + appearance);
        var copy = wand.copy();
        if (!appearance.equals(WandFocusAppearance.get(copy))) throw new AssertionError("Focus appearance did not survive copying");
        String warding = runtime.registryKeys(LegacyRuntime.Registry.ITEM).stream()
                .filter(key -> key.equalsIgnoreCase("Thaumcraft:FocusWarding")).findFirst().orElseThrow();
        runtime.accessor(Wand.class, item).setFocus(legacy, runtime.stack(new LegacyStack(warding, 0, 1, "{}")));
        Tc4WandBridge.fromHost(runtime.mappings().toHost(LegacyMappings.ITEM_STACK, legacy, ItemStack.class).orElseThrow(), wand);
        var wardingAppearance = WandFocusAppearance.get(wand);
        if (wardingAppearance == null || !"thaumcraft:focus_warding_orn".equals(wardingAppearance.ornament())
                || !"thaumcraft:focus_warding_depth".equals(wardingAppearance.depth()))
            throw new AssertionError("Warding focus lost its ornament or depth texture: " + wardingAppearance);
        runtime.accessor(Wand.class, item).setFocus(legacy, null);
        Tc4WandBridge.fromHost(runtime.mappings().toHost(LegacyMappings.ITEM_STACK, legacy, ItemStack.class).orElseThrow(), wand);
        if (WandFocusAppearance.get(wand) != null) throw new AssertionError("Removed focus still renders");
        helper.succeed();
    }
}
