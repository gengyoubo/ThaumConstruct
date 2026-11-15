package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.stats.Aspect;
import github.com.gengyoubo.TCt.stats.WandToolStats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ToolStatsModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.interaction.InventoryTickModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolContext;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

import javax.annotation.Nullable;

/** TC4 rod abilities, applied as independent wand upgrades. */
public final class WandVisModifier extends Modifier implements InventoryTickModifierHook, ToolStatsModifierHook {
    @Nullable private final Aspect aspect;

    public WandVisModifier(@Nullable Aspect aspect) { this.aspect = aspect; }

    @Override protected void registerHooks(ModuleHookMap.Builder builder) {
        // Modifier registers hooks from its constructor, before our aspect is assigned.
        builder.addHook(this, ModifierHooks.TOOL_STATS);
        builder.addHook(this, ModifierHooks.INVENTORY_TICK);
    }

    @Override public void addToolStats(IToolContext tool, ModifierEntry modifier, ModifierStatsBuilder stats) {
        if (aspect == null) WandToolStats.CAPACITY_BONUS.add(stats, 100 * modifier.getLevel());
    }

    @Override public void onInventoryTick(IToolStackView tool, ModifierEntry modifier, Level level,
                                         LivingEntity entity, int slot, boolean selected, boolean correctSlot, ItemStack stack) {
        if (aspect == null || level.isClientSide || !(entity instanceof Player player) || player.tickCount % 200 != 0) return;
        int capacity = WandToolStats.capacity(tool.getStats(), aspect) * 100;
        var data = tool.getPersistentData();
        var key = WandItem.visKey(aspect);
        int current = data.getInt(key);
        if (current < capacity / 10) data.putInt(key, Math.min(capacity, current + 100));
    }
}
