package thelm.packagedexactinputs.mixin.aeallpattern;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.logging.LogUtils;

import appeng.api.crafting.IPatternDetails.IInput;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.inv.ChildCraftingSimulationState;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import thelm.packagedexactinputs.util.AEInputs;

/**
 * AE All Pattern (aeallpattern) replaces AE2's planner for every item request with its own
 * "Tianshu" planner. For a pattern slot it only considers the exact keys from getPossibleInputs()
 * and never asks IInput#isValid, so SimpleInputMixin never ran and plans kept saying "Missing" for
 * a jetpack with an extra Hover tag or a factory with upgrades. Hand it the stored variants that
 * the input accepts, like AE2's own planner does.
 */
@Pseudo
@Mixin(targets = "io.github.langqi99.aeallpattern.internal.routing.ae2.crafting.FastCraftingPlanner", remap = false)
public abstract class FastCraftingPlannerMixin {

	@Unique
	private static final Logger PEI_LOGGER = LogUtils.getLogger();
	@Unique
	private static volatile boolean pei$logged;

	@Inject(method = "idOnlyTemplates", at = @At("RETURN"), cancellable = true, require = 0)
	private static void pei$validVariants(IInput in, boolean idOnly, ChildCraftingSimulationState snapshot,
			ICraftingService craftingService, Map<AEKey, List<AEKey>> craftableVariantCache,
			CallbackInfoReturnable<List<GenericStack>> cir) {
		if(idOnly || !(in instanceof SimpleInput)) {
			return;
		}
		List<GenericStack> base = cir.getReturnValue();
		List<GenericStack> templates = AEInputs.withValidVariants(in, base, snapshot);
		if(templates.size() != base.size()) {
			if(!pei$logged) {
				pei$logged = true;
				PEI_LOGGER.info("PackagedExactInputs: AE All Pattern planner now accepts stored items with extra NBT for PackagedAuto patterns (first: {} -> {})",
						base.isEmpty() ? "?" : base.get(0).what(), templates.get(templates.size()-1).what());
			}
			cir.setReturnValue(templates);
		}
	}
}
