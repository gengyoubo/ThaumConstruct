package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.IEventBus;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.hook.build.ValidateModifierHook;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.modifiers.util.ModifierTooltip;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

import javax.annotation.Nullable;

/** Restricts applied upgrades, without restricting the materials' own traits. */
public final class WandModifierRules extends Modifier implements ValidateModifierHook {
    private static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(TCt.MOD_ID);
    public static final net.minecraft.tags.TagKey<Modifier> GENERAL = ModifierManager.getTag(TCt.getResource("wand/general"));
    public static final net.minecraft.tags.TagKey<Modifier> TOOL = ModifierManager.getTag(TCt.getResource("wand/tool"));
    public static final net.minecraft.tags.TagKey<Modifier> WEAPON = ModifierManager.getTag(TCt.getResource("wand/weapon"));
    static { MODIFIERS.register("wand_restrictions", WandModifierRules::new); }

    public static void register(IEventBus bus) { MODIFIERS.register(bus); }

    @Override protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.VALIDATE);
    }

    @Override public boolean shouldDisplay(ModifierTooltip tooltip) { return false; }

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
