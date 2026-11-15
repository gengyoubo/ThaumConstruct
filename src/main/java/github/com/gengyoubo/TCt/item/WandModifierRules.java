package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.stats.WandRodStats;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.IEventBus;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.build.ToolStatsModifierHook;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.ModifierTooltip;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.stats.HeadMaterialStats;

import javax.annotation.Nullable;

/** Restricts applied upgrades, without restricting the materials' own traits. */
public final class WandModifierRules extends Modifier implements ValidateModifierHook, ToolStatsModifierHook {
    private static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(TCt.MOD_ID);
    public static final net.minecraft.tags.TagKey<Modifier> GENERAL = ModifierManager.getTag(TCt.getResource("wand/general"));
    public static final net.minecraft.tags.TagKey<Modifier> TOOL = ModifierManager.getTag(TCt.getResource("wand/tool"));
    public static final net.minecraft.tags.TagKey<Modifier> WEAPON = ModifierManager.getTag(TCt.getResource("wand/weapon"));
    static {
        MODIFIERS.register("wand_restrictions", WandModifierRules::new);
        MODIFIERS.register("thaumic", ThaumicModifier::new);
        MODIFIERS.register("bone", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.PERDITIO));
        MODIFIERS.register("reed", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.AER));
        MODIFIERS.register("blaze", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.IGNIS));
        MODIFIERS.register("obsidian", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.TERRA));
        MODIFIERS.register("frost", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.AQUA));
        MODIFIERS.register("quartz", () -> new WandVisModifier(github.com.gengyoubo.TCt.stats.Aspect.ORDO));
        MODIFIERS.register("silverwood", () -> new WandVisModifier(null));
    }

    public static void register(IEventBus bus) { MODIFIERS.register(bus); }

    @Override protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.VALIDATE);
        builder.addHook(this, ModifierHooks.TOOL_STATS);
    }

    @Override public boolean shouldDisplay(ModifierTooltip tooltip) { return false; }

    @Override public void addToolStats(IToolContext tool, ModifierEntry modifier, ModifierStatsBuilder stats) {
        if (!(tool.getItem() instanceof WandItem wand) || wand.kind() != WandItem.Kind.STAFF || tool.getMaterials().isEmpty()) return;
        var material = tool.getMaterials().get(0).getVariant().getId();
        var registry = MaterialRegistry.getInstance();
        WandRodStats rod = registry.<WandRodStats>getMaterialStats(material, WandRodStats.ID).orElse(null);
        float attack = rod != null && rod.staffAttack() >= 0 ? rod.staffAttack()
                : registry.<HeadMaterialStats>getMaterialStats(material, HeadMaterialStats.ID)
                        .map(HeadMaterialStats::attack).orElse(2f);
        // A staff starts at iron-sword material strength; tougher rods use their sword head value.
        ToolStats.ATTACK_DAMAGE.add(stats, Math.max(2f, attack));
    }

    @Override @Nullable public Component validate(IToolStackView tool, ModifierEntry ignored) {
        if (!(tool.getItem() instanceof WandItem wand)) return null;
        for (ModifierEntry upgrade : tool.getUpgrades()) {
            Modifier modifier = upgrade.getModifier();
            if (modifier.is(GENERAL) || wand.kind() == WandItem.Kind.SCEPTRE && modifier.is(TOOL)
                    || wand.kind() == WandItem.Kind.STAFF && modifier.is(WEAPON)) continue;
            return Component.translatable("modifier.tc_t.wand_restrictions.error", upgrade.getDisplayName());
        }
        return null;
    }
}
