package github.com.gengyoubo.TCt.item;

import github.com.gengyoubo.TCt.TCt;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import slimeknights.tconstruct.common.registration.FluidDeferredRegisterExtension;

/** Molten thaumium for smeltery and material casting recipes. */
public final class ThaumiumFluid {
    private static final FluidDeferredRegisterExtension FLUIDS = new FluidDeferredRegisterExtension(TCt.MOD_ID);
    public static final slimeknights.mantle.registration.object.FlowingFluidObject<net.minecraftforge.fluids.ForgeFlowingFluid> MOLTEN = FLUIDS.registerMetal("molten_thaumium")
            .type(FluidType.Properties.create().temperature(1100).lightLevel(12).density(2000).viscosity(10000))
            .burningBlock(MapColor.COLOR_PURPLE, 12, 10, 5f).bucket().commonTag().flowing();

    private ThaumiumFluid() { }
    public static void register(IEventBus bus) { FLUIDS.register(bus); }
}
