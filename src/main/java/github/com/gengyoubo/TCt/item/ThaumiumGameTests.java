package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.compat.tc4.ArcaneVis;
import github.com.gengyoubo.TCt.stats.Aspect;
import github.com.gengyoubo.TCt.stats.WandToolStats;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

import java.util.EnumMap;

@GameTestHolder(TCt.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ThaumiumGameTests {
    private ThaumiumGameTests() { }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void thaumiumTraitsAndCasting(GameTestHelper helper) {
        var iron = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:iron"));
        var thaumium = MaterialVariant.of((MaterialVariantId) new MaterialId("tc_t:thaumium"));
        for (int level = 0; level <= 3; level++) {
            ItemStack stack = ToolBuildHandler.buildItemFromMaterials(TCtItems.WAND.get(), MaterialNBT.of(
                    level > 0 ? thaumium : iron, level > 1 ? thaumium : iron, level > 2 ? thaumium : iron));
            var tool = WandItem.toolWithAspectStats(stack);
            int actualLevel = tool.getModifierLevel(new ModifierId("tc_t:thaumic"));
            if (actualLevel != level) throw new AssertionError("Incorrect thaumic level: " + actualLevel + " expected " + level);
            for (Aspect aspect : Aspect.values()) {
                float cost = tool.getStats().get(WandToolStats.VIS_COST.get(aspect));
                if (Math.abs(cost - (1.1f - level * .05f)) > .0001f)
                    throw new AssertionError("Wrong thaumic vis cost " + level + " " + aspect + ": " + cost);
                tool.getPersistentData().putInt(WandItem.visKey(aspect), 3000);
            }
            var cost = new EnumMap<Aspect, Integer>(Aspect.class);
            for (Aspect aspect : Aspect.values()) cost.put(aspect, 1000);
            ItemStack paid = ArcaneVis.pay(FakePlayerFactory.getMinecraft(helper.getLevel()), stack, cost, false).orElseThrow();
            int expected = 3000 - Math.round(1000 * (1.1f - level * .05f));
            int remaining = WandItem.toolWithAspectStats(paid).getPersistentData().getInt(WandItem.visKey(Aspect.AER));
            if (remaining != expected)
                throw new AssertionError("Thaumic level " + level + " payment: " + remaining + " expected " + expected);
        }
        for (String id : new String[]{"smeltery/melting/thaumium_ingot", "smeltery/casting/thaumium_ingot_gold",
                "smeltery/casting/thaumium_ingot_sand", "tools/materials/casting/thaumium", "tools/materials/melting/thaumium"})
            if (helper.getLevel().getRecipeManager().byKey(TCt.getResource(id)).isEmpty())
                throw new AssertionError("Missing thaumium recipe " + id);
        if (ThaumiumFluid.MOLTEN.getStill() == net.minecraft.world.level.material.Fluids.EMPTY)
            throw new AssertionError("Molten thaumium not registered");
        helper.succeed();
    }
}
