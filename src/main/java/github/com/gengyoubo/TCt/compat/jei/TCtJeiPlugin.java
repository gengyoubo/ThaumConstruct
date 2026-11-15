package github.com.gengyoubo.TCt.compat.jei;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.arcane.ArcaneAnvil;
import github.com.gengyoubo.TCt.arcane.StaffRodCasting;
import github.com.gengyoubo.TCt.arcane.ArcaneWandRecipe;
import github.com.gengyoubo.TCt.compat.tc4.Tc4WandBridge;
import github.com.gengyoubo.TCt.item.TCtItems;
import github.com.gengyoubo.TCt.item.WandItem;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.plugin.jei.util.ToolPartSubtypeInterpreter;
import slimeknights.tconstruct.smeltery.TinkerSmeltery;
import slimeknights.mantle.recipe.helper.RecipeHelper;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe;
import slimeknights.tconstruct.plugin.jei.TConstructJEIConstants;
import net.minecraft.world.item.ItemStack;
import java.util.List;

@JeiPlugin
public final class TCtJeiPlugin implements IModPlugin {
    private List<ToolBuildingRecipe> wandRecipes = List.of();
    private static List<ItemStack> craftingWands = List.of();
    static List<ItemStack> craftingWands() { return craftingWands; }
    @Override public ResourceLocation getPluginUid() { return TCt.getResource("jei"); }

    @Override public void registerItemSubtypes(ISubtypeRegistration registration) {
        // Finished parts are registered by Tinkers via its tool-parts tag. Blanks are not tool parts.
        registration.registerSubtypeInterpreter(TCtItems.STAFF_ROD_BLANK.get(), ToolPartSubtypeInterpreter.INSTANCE);
        registration.registerSubtypeInterpreter(ArcaneAnvil.ITEM.get(), (stack, context) -> {
            if (context != UidContext.Ingredient) return "";
            String texture = RetexturedHelper.getTextureName(stack);
            return texture.isEmpty() ? ToolPartSubtypeInterpreter.INSTANCE.apply(stack, context) : "texture:" + texture;
        });
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new StaffRodRecipeCategory(gui), new AnvilConversionCategory(gui), new ArcaneWandRecipeCategory(gui));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var recipes = MaterialRegistry.getInstance().getVisibleMaterials().stream()
                .filter(material -> TCtItems.STAFF_ROD.get().canUseMaterial(material))
                .filter(material -> TCtItems.STAFF_ROD_BLANK.get().canUseMaterial(material))
                .map(material -> new StaffRodRecipeCategory.Recipe(
                        TCtItems.STAFF_ROD_BLANK.get().withMaterial(material.getIdentifier()),
                        TCtItems.STAFF_ROD.get().withMaterial(material.getIdentifier())))
                .filter(recipe -> !recipe.blank().isEmpty() && !recipe.result().isEmpty())
                .toList();
        registration.addRecipes(StaffRodRecipeCategory.TYPE, recipes);
        var wands = registration.getIngredientManager().getAllIngredients(VanillaTypes.ITEM_STACK).stream()
                .filter(stack -> {
                    var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    return stack.getItem() instanceof WandItem
                            || (id.getNamespace().equals("thaumcraft") && id.getPath().contains("wand"));
                })
                .filter(Tc4WandBridge::isHostWand)
                .map(stack -> stack.copyWithCount(1)).toList();
        registration.addRecipes(AnvilConversionCategory.TYPE, AnvilConversionCategory.recipes(wands));
        craftingWands = wands.stream().filter(Tc4WandBridge::canCraftWith).toList();
        var level = Minecraft.getInstance().level;
        wandRecipes = List.of();
        if (level != null) {
            wandRecipes = RecipeHelper.getJEIRecipes(level.registryAccess(), level.getRecipeManager(),
                    TinkerRecipeTypes.TINKER_STATION.get(), ToolBuildingRecipe.class).stream()
                    .filter(recipe -> recipe instanceof ArcaneWandRecipe).toList();
            registration.addRecipes(ArcaneWandRecipeCategory.TYPE, wandRecipes);
        }
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(StaffRodRecipeCategory.TYPE, TinkerSmeltery.searedTable, TinkerSmeltery.scorchedTable);
        registration.addRecipeCatalysts(ArcaneWandRecipeCategory.TYPE, ArcaneAnvil.ITEM.get());
    }

    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        runtime.getRecipeManager().hideRecipes(TConstructJEIConstants.TOOL_BUILDING, wandRecipes);
        if (Boolean.getBoolean("tc_t.jeiWandSmokeTest")) Minecraft.getInstance().tell(() -> verifyWandJei(runtime));
    }

    /** Opt-in client acceptance check for JEI registration, hiding, and all three layouts. */
    private void verifyWandJei(IJeiRuntime runtime) {
        var manager = runtime.getRecipeManager();
        var recipes = manager.createRecipeLookup(ArcaneWandRecipeCategory.TYPE).get().toList();
        if (recipes.size() != 3 || manager.createRecipeLookup(TConstructJEIConstants.TOOL_BUILDING).get()
                .anyMatch(recipe -> recipe instanceof ArcaneWandRecipe))
            throw new IllegalStateException("Wand recipes were not registered exclusively in the arcane category");
        var category = manager.getRecipeCategory(ArcaneWandRecipeCategory.TYPE);
        var focus = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        for (var recipe : recipes) {
            var layout = manager.createRecipeLayoutDrawable(category, recipe, focus).orElseThrow();
            layout.setPosition(0, 0);
            layout.tick();
            var slots = layout.getRecipeSlotsView().getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole.INPUT);
            int count = ((WandItem) recipe.getOutput()).kind() == WandItem.Kind.SCEPTRE ? 5 : 3;
            if (slots.size() != count || layout.getRecipeSlotUnderMouse(175, 41).isEmpty())
                throw new IllegalStateException("Incorrect wand JEI slots: " + recipe.getId());
            layout.getRecipeSlotsView().findSlotByName("result").flatMap(slot -> slot.getDisplayedItemStack())
                    .ifPresent(github.com.gengyoubo.TCt.arcane.ArcaneAnvilBlockEntity::cost);
        }
        com.mojang.logging.LogUtils.getLogger().info("TC_T_JEI_WAND_SMOKE_PASS: three arcane layouts, original category hidden");
    }
}
