package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.stats.Aspect;
import github.com.gengyoubo.TCt.stats.WandToolStats;
import github.com.gengyoubo.mfcl.api.LegacyMappings;
import github.com.gengyoubo.mfcl.api.LegacyStack;
import github.com.gengyoubo.mfcl.api.MfclApi;
import net.minecraft.core.BlockPos;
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
import slimeknights.tconstruct.library.recipe.modifiers.adding.ModifierRecipe;
import slimeknights.tconstruct.library.tools.SlotType;
import slimeknights.tconstruct.library.tools.helper.ToolBuildHandler;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tables.TinkerTables;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tables.block.entity.inventory.TinkerStationContainerWrapper;

@GameTestHolder(TCt.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WandVisGameTests {
    private WandVisGameTests() { }

    private static ItemStack build(WandItem item) {
        var wood = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:wood"));
        var iron = MaterialVariant.of((MaterialVariantId) new MaterialId("tconstruct:iron"));
        return ToolBuildHandler.buildItemFromMaterials(item, item.kind() == WandItem.Kind.SCEPTRE
                ? MaterialNBT.of(wood, iron, iron, iron) : MaterialNBT.of(wood, iron, iron));
    }

    private static ItemStack legacy(String item, int metadata) {
        var runtime = MfclApi.runtime().orElseThrow();
        var old = runtime.stack(new LegacyStack(item, metadata, 1, ""));
        return runtime.mappings().toHost(LegacyMappings.ITEM_STACK, old, ItemStack.class).orElseThrow();
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void displayedIngredientsAndMatching(GameTestHelper helper) {
        String[] names = {"bone", "reed", "blaze", "obsidian", "frost", "quartz", "silverwood"};
        int[] shards = {5, 0, 1, 3, 2, 4, 0};
        int[] rods = {7, 5, 6, 1, 3, 4, 2};
        helper.setBlock(new BlockPos(0, 1, 0), TinkerTables.tinkersAnvil.get());
        var station = (TinkerStationBlockEntity) helper.getBlockEntity(new BlockPos(0, 1, 0));
        var wrapper = new TinkerStationContainerWrapper(station);
        for (int n = 0; n < names.length; n++) {
            var recipe = (ModifierRecipe) helper.getLevel().getRecipeManager()
                    .byKey(TCt.getResource("tools/modifiers/upgrade/" + names[n])).orElseThrow();
            ItemStack[] expected = {legacy("Thaumcraft:ItemShard", 6),
                    n == 6 ? legacy("Thaumcraft:blockMagicalLog", 1) : recipe.getDisplayItems(1).get(0),
                    legacy("Thaumcraft:ItemShard", shards[n]), legacy("Thaumcraft:WandRod", rods[n])};
            station.setItem(0, build(TCtItems.WAND.get()));
            for (int i = 0; i < 4; i++) {
                int slot = i;
                if (recipe.getDisplayItems(i).stream().noneMatch(stack -> ItemStack.isSameItemSameTags(stack, expected[slot])))
                    throw new AssertionError(names[n] + " displays wrong ingredient " + i + ": " + recipe.getDisplayItems(i));
                station.setItem(i + 1, expected[i].copy());
            }
            if (!recipe.matches(wrapper, helper.getLevel()) || !recipe.getValidatedResult(wrapper, helper.getLevel().registryAccess()).isSuccess())
                throw new AssertionError(names[n] + " rejects correct ingredients");
            if (n == 6) for (int meta = 0; meta < 6; meta++) {
                station.setItem(3, legacy("Thaumcraft:ItemShard", meta));
                if (!recipe.matches(wrapper, helper.getLevel())) throw new AssertionError("Silverwood rejects shard " + meta);
            }
            station.setItem(3, expected[2].copy());
            ItemStack malformed = expected[3].copy();
            malformed.getOrCreateTagElement("mfcl_legacy").putInt("metadata", 0);
            station.setItem(4, malformed);
            if (recipe.matches(wrapper, helper.getLevel())) throw new AssertionError(names[n] + " accepts wrong rod metadata");
        }
        helper.succeed();
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void recipesAndCapacity(GameTestHelper helper) {
        for (String name : new String[]{"bone", "reed", "blaze", "obsidian", "frost", "quartz", "silverwood"}) {
            var recipe = helper.getLevel().getRecipeManager().byKey(TCt.getResource("tools/modifiers/upgrade/" + name)).orElseThrow();
            if (!(recipe instanceof ModifierRecipe modifier) || modifier.getInputCount() != 4 || modifier.getSlotType() != SlotType.UPGRADE)
                throw new AssertionError("Incorrect upgrade recipe: " + name);
            for (int i = 0; i < 4; i++) if (modifier.getDisplayItems(i).isEmpty())
                throw new AssertionError("Missing ingredient " + i + " for " + name);
            for (WandItem item : new WandItem[]{TCtItems.WAND.get(), TCtItems.SCEPTRE.get(), TCtItems.STAFF.get()}) {
                ToolStack tool = WandItem.toolWithAspectStats(build(item));
                int[] old = java.util.Arrays.stream(Aspect.values()).mapToInt(a -> WandToolStats.capacity(tool.getStats(), a)).toArray();
                tool.addModifier(new ModifierId("tc_t:" + name), 1);
                if (tool.tryValidate() != null) throw new AssertionError("Upgrade rejected: " + name + " " + item.kind());
                for (Aspect a : Aspect.values()) {
                    int expected = old[a.ordinal()] + (name.equals("silverwood") ? 100 : 0);
                    if (WandToolStats.capacity(tool.getStats(), a) != expected)
                        throw new AssertionError("Wrong capacity for " + name + " " + item.kind() + " " + a);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "arcane_test", templateNamespace = TCt.MOD_ID)
    public static void regeneration(GameTestHelper helper) {
        String[] names = {"reed", "obsidian", "blaze", "frost", "quartz", "bone"};
        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        for (Aspect aspect : Aspect.values()) {
            ItemStack stack = build(TCtItems.WAND.get());
            ToolStack tool = WandItem.toolWithAspectStats(stack);
            tool.addModifier(new ModifierId("tc_t:" + names[aspect.ordinal()]), 1);
            int threshold = WandToolStats.capacity(tool.getStats(), aspect) * 10;
            tool.getPersistentData().putInt(WandItem.visKey(aspect), threshold - 1);
            player.tickCount = 199;
            stack.getItem().inventoryTick(stack, helper.getLevel(), player, 1, false);
            if (tool.getPersistentData().getInt(WandItem.visKey(aspect)) != threshold - 1) throw new AssertionError("Regenerated too early");
            player.tickCount = 200;
            stack.getItem().inventoryTick(stack, helper.getLevel(), player, 1, false);
            if (tool.getPersistentData().getInt(WandItem.visKey(aspect)) != threshold + 99) throw new AssertionError("Wrong regeneration for " + aspect + ": " + tool.getPersistentData().getInt(WandItem.visKey(aspect)) + " expected " + (threshold + 99));
            stack.getItem().inventoryTick(stack, helper.getLevel(), player, 1, false);
            if (tool.getPersistentData().getInt(WandItem.visKey(aspect)) != threshold + 99) throw new AssertionError("Regenerated above threshold");
            for (Aspect other : Aspect.values()) if (other != aspect && tool.getPersistentData().getInt(WandItem.visKey(other)) != 0)
                throw new AssertionError("Regenerated wrong aspect " + other);
        }
        helper.succeed();
    }
}
