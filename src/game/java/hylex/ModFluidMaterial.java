package hylex;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.MaterialLiquid;

public class ModFluidMaterial extends MaterialLiquid {

	public final ModFluids.Fluid fluid;

	public ModFluidMaterial(ModFluids.Fluid fluid) {
		super(MapColor.waterColor);
		this.fluid = fluid;
	}
}
