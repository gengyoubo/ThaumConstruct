package github.com.gengyoubo.TCt.compat.jei;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.arcane.ArcaneAnvil;
import github.com.gengyoubo.TCt.client.ArcaneWandJeiBackground;
import github.com.gengyoubo.TCt.item.WandItem;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.recipe.tinkerstation.building.ToolBuildingRecipe;
import slimeknights.tconstruct.plugin.jei.ToolBuildingCategory;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/** Displays the actual Tinkers building recipe in the arcane anvil's own layout. */
public final class ArcaneWandRecipeCategory implements IRecipeCategory<ToolBuildingRecipe> {
    public static final RecipeType<ToolBuildingRecipe> TYPE = RecipeType.create(TCt.MOD_ID, "wand_building", ToolBuildingRecipe.class);
    private final IDrawable icon, arrow;
    private final ToolBuildingCategory tinkers;

    public ArcaneWandRecipeCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(ArcaneAnvil.ITEM.get());
        arrow = gui.getRecipeArrow();
        tinkers = new ToolBuildingCategory(gui);
    }
    @Override public RecipeType<ToolBuildingRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.tc_t.wand_building.title"); }
    @Override public int getWidth() { return 188; }
    @Override public int getHeight() { return 141; }
    @Override public IDrawable getIcon() { return icon; }
    @Override public ResourceLocation getRegistryName(ToolBuildingRecipe recipe) { return recipe.getId(); }

    @Override public void setRecipe(IRecipeLayoutBuilder builder, ToolBuildingRecipe recipe, IFocusGroup focuses) {
        List<IRecipeSlotBuilder> inputSlots = new ArrayList<>();
        // Keep Tinkers' material variants, output-focus handling and hidden ingredients. Only move its slots.
        var relocated = (IRecipeLayoutBuilder) Proxy.newProxyInstance(IRecipeLayoutBuilder.class.getClassLoader(),
                new Class<?>[]{IRecipeLayoutBuilder.class}, (proxy, method, args) -> {
                    if (method.getName().equals("addInputSlot") && args != null && args.length == 2) {
                        var slot = builder.addInputSlot((int) args[0] + 2, (int) args[1] - 3);
                        inputSlots.add(slot);
                        return slot;
                    }
                    if (method.getName().equals("addOutputSlot") && args != null && args.length == 2)
                        return builder.addOutputSlot(167, 33);
                    try { return method.invoke(builder, args); }
                    catch (InvocationTargetException e) { throw e.getCause(); }
                });
        tinkers.setRecipe(relocated, recipe, focuses);
        if (recipe.getOutput() instanceof WandItem wand && wand.kind() == WandItem.Kind.SCEPTRE && inputSlots.size() >= 4)
            builder.createFocusLink(List.of(inputSlots.get(1), inputSlots.get(2), inputSlots.get(3)));
        builder.addSlot(RecipeIngredientRole.CATALYST, 139, 5)
                .setStandardSlotBackground()
                .addItemStacks(TCtJeiPlugin.craftingWands())
                .addRichTooltipCallback((slot, tooltip) -> tooltip.add(Component.translatable("jei.tc_t.wand_building.vis_wand")));
    }

    @Override public void onDisplayedIngredientsUpdate(ToolBuildingRecipe recipe, List<IRecipeSlotDrawable> slots, IFocusGroup focuses) {
        tinkers.onDisplayedIngredientsUpdate(recipe, slots, focuses);
    }

    @Override public void draw(ToolBuildingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        ItemStack result = slots.findSlotByName("result").flatMap(slot -> slot.getDisplayedItemStack()).orElse(ItemStack.EMPTY);
        boolean sceptre = recipe.getOutput() instanceof WandItem wand && wand.kind() == WandItem.Kind.SCEPTRE;
        ArcaneWandJeiBackground.draw(graphics, sceptre, result);
        arrow.draw(graphics, 137, 34);
    }
}
