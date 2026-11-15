package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.stats.Aspect;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariant;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

@GameTestHolder(TCt.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StaffCombatGameTests {
    private StaffCombatGameTests() { }

    private static ItemStack staff(String material) {
        var part = MaterialVariant.of((MaterialVariantId) new MaterialId(material));
        return ToolBuildHandler.buildItemFromMaterials(TCtItems.STAFF.get(), MaterialNBT.of(part, part, part));
    }

    private static void checkHit(GameTestHelper helper, ItemStack staff, float expected) {
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        var cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        player.setItemInHand(InteractionHand.MAIN_HAND, staff);
        var tool = WandItem.toolWithAspectStats(staff);
        var modifiers = staff.getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE);
        if (modifiers.size() != 1) throw new AssertionError("Unexpected attack attributes: " + modifiers);
        float attribute = (float) modifiers.iterator().next().getAmount();
        if (Math.abs(attribute + 1 - expected) > 0.001f) throw new AssertionError("Wrong displayed attack: " + attribute);
        var context = ToolAttackContext.attacker(player).target(cow).hand(InteractionHand.MAIN_HAND)
                .toolAttributes(tool).cooldown(1).build();
        float before = cow.getHealth();
        ToolAttackUtil.performAttack(tool, context);
        float damage = before - cow.getHealth();
        cow.discard();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        if (Math.abs(damage - expected) > 0.001f) throw new AssertionError("Expected " + expected + " damage, got " + damage);
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void staffDamageMatchesSwordMaterials(GameTestHelper helper) {
        ItemStack iron = staff("tconstruct:iron");
        ItemStack netherite = staff("tc_t:netherite");
        var manyullyn = WandItem.toolWithAspectStats(staff("tconstruct:manyullyn"));
        if (Math.abs(manyullyn.getStats().get(ToolStats.ATTACK_DAMAGE) - 7.5f) > 0.001f)
            throw new AssertionError("Staff did not use the Tinkers sword-head material damage");
        checkHit(helper, iron, 7f);
        checkHit(helper, netherite, 9f);
        var tool = ToolStack.from(iron);
        tool.addModifier(new ModifierId("tconstruct:sharpness"), 1);
        checkHit(helper, iron, 7.75f);
        // Old saved tools rebuild their stats without losing stored Vis or their existing modifiers.
        var persisted = ToolStack.from(netherite);
        persisted.getPersistentData().putInt(WandItem.visKey(Aspect.ORDO), 1234);
        persisted.addModifier(new ModifierId("tconstruct:sharpness"), 1);
        netherite.getOrCreateTag().putInt("tc_t_wand_stats_version", 3);
        netherite.getAttributeModifiers(EquipmentSlot.MAINHAND);
        if (netherite.getOrCreateTag().getInt("tc_t_wand_stats_version") != 4)
            throw new AssertionError("Holding an old staff did not rebuild its stats");
        var restored = ToolStack.from(netherite);
        if (Math.abs(restored.getStats().get(ToolStats.ATTACK_DAMAGE) - 8.75f) > 0.001f
                || restored.getPersistentData().getInt(WandItem.visKey(Aspect.ORDO)) != 1234
                || restored.getUpgrades().getLevel(new ModifierId("tconstruct:sharpness")) != 1)
            throw new AssertionError("Staff stat migration lost its damage, Vis, or modifier");
        helper.succeed();
    }
}
