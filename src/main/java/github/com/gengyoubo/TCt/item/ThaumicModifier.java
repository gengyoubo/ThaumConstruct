package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.stats.WandToolStats;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ToolStatsModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

/** Each thaumium part reduces wand vis costs by five percentage points, up to three parts. */
public final class ThaumicModifier extends Modifier implements ToolStatsModifierHook {
    @Override public net.minecraft.network.chat.Component getDisplayName(int level) {
        return super.getDisplayName(Math.min(3, level));
    }

    @Override protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.TOOL_STATS);
    }

    @Override public void addToolStats(IToolContext tool, ModifierEntry modifier, ModifierStatsBuilder stats) {
        if (!(tool.getItem() instanceof WandItem)) return;
        float reduction = .05f * Math.min(3, modifier.getLevel());
        WandToolStats.VIS_COST.values().forEach(stat -> stat.add(stats, -reduction));
    }
}
