package github.com.gengyoubo.TCt.compat.tc4;

import github.com.gengyoubo.mfcl.api.LegacyObject;
import github.com.gengyoubo.mfcl.api.LegacyFeatures;
import github.com.gengyoubo.mfcl.api.LegacyRuntime;
import github.com.gengyoubo.mfcl.api.LegacyStack;
import github.com.gengyoubo.mfcl.api.MfclApi;
import github.com.gengyoubo.mfcl.api.mla.LegacyMethod;
import github.com.gengyoubo.mfcl.api.mla.LegacyType;
import github.com.gengyoubo.tcmodern.api.wand.TcWandVis;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Reads the actual TC4 focus and its appearance from the wand's saved legacy data. */
public final class WandFocusAppearance {
    private WandFocusAppearance() { }
    public record Appearance(int color, @Nullable String ornament, @Nullable String depth) { }
    private static final Map<String, Appearance> CACHE = new LinkedHashMap<>(32, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Appearance> eldest) { return size() > 128; }
    };
    private static LegacyRuntime accessRuntime;
    private static Tc4FocusAccess focusAccess;

    @LegacyType("thaumcraft.common.items.wands.ItemWandCasting")
    public interface Wand {
        @LegacyMethod(name = "getFocusItem", descriptor = "(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;")
        LegacyObject focusItem(LegacyObject wand);
        @LegacyMethod(name = "getFocus", descriptor = "(Lnet/minecraft/item/ItemStack;)Lthaumcraft/api/wands/ItemFocusBasic;")
        LegacyObject focus(LegacyObject wand);
    }
    @LegacyType("thaumcraft.api.wands.ItemFocusBasic")
    public interface Focus {
        @LegacyMethod(name = "getFocusColor", descriptor = "(Lnet/minecraft/item/ItemStack;)I") int color(LegacyObject stack);
        @LegacyMethod(name = "getOrnament", descriptor = "(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/util/IIcon;") LegacyObject ornament(LegacyObject stack);
        @LegacyMethod(name = "getFocusDepthLayerIcon", descriptor = "(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/util/IIcon;") LegacyObject depth(LegacyObject stack);
    }
    @LegacyType("net.minecraft.util.IIcon")
    public interface Icon {
        @LegacyMethod(name = "func_94215_i", descriptor = "()Ljava/lang/String;") String name();
    }

    /** Cache the proxy per runtime; retain MLA for MFCL versions without direct classes. */
    public static synchronized Tc4FocusAccess access(LegacyRuntime runtime) {
        if (runtime != accessRuntime) {
            if (runtime.supports(LegacyFeatures.DIRECT)) {
                focusAccess = runtime.direct(Tc4FocusAccess.class, "github.com.gengyoubo.TCt.direct.Tc4FocusLogic");
            } else {
                focusAccess = new Tc4FocusAccess() {
                    private Focus focus(Object stack) {
                        var item = runtime.accessor(TcWandVis.Stack.class, (LegacyObject) stack).item();
                        return runtime.accessor(Focus.class, item);
                    }
                    @Override public Object focusStack(Object value) {
                        var stack = (LegacyObject) value;
                        var item = runtime.accessor(TcWandVis.Stack.class, stack).item();
                        var wand = runtime.accessor(Wand.class, item);
                        return wand.focus(stack) == null ? null : wand.focusItem(stack);
                    }
                    @Override public int color(Object stack) { return focus(stack).color((LegacyObject) stack); }
                    @Override public String ornament(Object stack) { return iconName(runtime, focus(stack).ornament((LegacyObject) stack)); }
                    @Override public String depth(Object stack) { return iconName(runtime, focus(stack).depth((LegacyObject) stack)); }
                };
            }
            CACHE.clear();
            accessRuntime = runtime;
        }
        return focusAccess;
    }

    @Nullable public static Appearance get(ItemStack stack) {
        var tag = stack.getTag();
        if (tag == null || !tag.contains("tc_t_legacy_wand")) return null;
        String saved = tag.getString("tc_t_legacy_wand");
        if (!saved.contains("focus")) return null;
        var runtime = MfclApi.runtime().orElse(null);
        if (runtime == null) return null;
        try {
            var focus = access(runtime);
            var cached = CACHE.get(saved);
            if (cached != null) return cached;
            var oldStack = runtime.stack(new LegacyStack(Tc4WandBridge.WAND_KEY, 0, 1, saved));
            var focusStack = (LegacyObject) focus.focusStack(oldStack);
            if (focusStack == null) return null;
            int color = focus.color(focusStack);
            String ornament = null, depth = null;
            try { ornament = focus.ornament(focusStack); } catch (RuntimeException ignored) { }
            try { depth = focus.depth(focusStack); } catch (RuntimeException ignored) { }
            // TC4's icons may not yet have been registered when a saved wand is first rendered.
            // Its own foci have stable texture names; addon-provided icon names still take priority.
            String key = runtime.snapshot(focusStack).key();
            if (ornament == null) ornament = switch (key) {
                case "Thaumcraft:FocusTrade" -> "thaumcraft:focus_trade_orn";
                case "Thaumcraft:FocusHellbat" -> "thaumcraft:focus_hellbat_orn";
                case "Thaumcraft:FocusWarding" -> "thaumcraft:focus_warding_orn";
                default -> null;
            };
            if (depth == null) depth = switch (key) {
                case "Thaumcraft:FocusPrimal" -> "thaumcraft:focus_primal_depth";
                case "Thaumcraft:FocusPech" -> "thaumcraft:focus_pech_depth";
                case "Thaumcraft:FocusPortableHole" -> "thaumcraft:focus_portablehole_depth";
                case "Thaumcraft:FocusWarding" -> "thaumcraft:focus_warding_depth";
                default -> null;
            };
            var result = new Appearance(color, ornament, depth);
            CACHE.put(saved, result);
            return result;
        } catch (RuntimeException failure) {
            return null;
        }
    }
    @Nullable private static String iconName(github.com.gengyoubo.mfcl.api.LegacyRuntime runtime, @Nullable LegacyObject icon) {
        return icon == null ? null : runtime.accessor(Icon.class, icon).name();
    }
}
