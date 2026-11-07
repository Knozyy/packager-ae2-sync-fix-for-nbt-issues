package thelm.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.networking.crafting.ICraftingPlan;
import appeng.crafting.CraftingCalculation;
import thelm.packagedexactinputs.util.Diagnostics;

/** Diagnostics only: the final plan of every crafting request and what it left missing. */
@Mixin(value = CraftingCalculation.class, remap = false)
public abstract class CraftingCalculationMixin {

	@Inject(method = "run", at = @At("RETURN"), require = 0)
	private void pei$seePlan(CallbackInfoReturnable<ICraftingPlan> cir) {
		ICraftingPlan plan = cir.getReturnValue();
		if(plan != null && !plan.missingItems().isEmpty()) {
			Diagnostics.once("final plan for {}: missing {}", plan.finalOutput(), Diagnostics.keys(plan.missingItems()));
		}
	}
}
