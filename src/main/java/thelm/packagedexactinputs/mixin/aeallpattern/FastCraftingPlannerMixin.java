package thelm.packagedexactinputs.mixin.aeallpattern;

import java.util.List;
import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.crafting.IPatternDetails.IInput;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.inv.ChildCraftingSimulationState;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import thelm.packagedexactinputs.util.AEInputs;
import thelm.packagedexactinputs.util.Diagnostics;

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

	@Inject(method = "idOnlyTemplates", at = @At("HEAD"), require = 0)
	private static void pei$seeSlot(IInput in, boolean idOnly, ChildCraftingSimulationState snapshot,
			ICraftingService craftingService, Map<AEKey, List<AEKey>> craftableVariantCache,
			CallbackInfoReturnable<List<GenericStack>> cir) {
		GenericStack[] possible = in.getPossibleInputs();
		Diagnostics.once("Tianshu slot input {} (idOnly={}) for {}", in.getClass().getName(), idOnly,
				possible.length > 0 ? possible[0].what() : "?");
	}

	@Inject(method = "idOnlyTemplates", at = @At("RETURN"), cancellable = true, require = 0)
	private static void pei$validVariants(IInput in, boolean idOnly, ChildCraftingSimulationState snapshot,
			ICraftingService craftingService, Map<AEKey, List<AEKey>> craftableVariantCache,
			CallbackInfoReturnable<List<GenericStack>> cir) {
		if(idOnly || !(in instanceof SimpleInput)) {
			return;
		}
		List<GenericStack> base = cir.getReturnValue();
		List<GenericStack> templates = AEInputs.withValidVariants(in, base, snapshot);
		Diagnostics.once("AE All Pattern planner slot {}: {} pattern key(s) -> {} usable key(s) {}",
				base.isEmpty() ? "?" : base.get(0).what(), base.size(), templates.size(),
				templates.stream().map(GenericStack::what).toList());
		if(templates.size() != base.size()) {
			cir.setReturnValue(templates);
		}
	}

	/** Whether Tianshu took the request (otherwise AE2's own planner runs) and what it left missing. */
	@Inject(method = "tryAttempt(Lappeng/api/networking/crafting/ICraftingService;Lappeng/crafting/inv/CraftingSimulationState;Lnet/minecraft/world/level/Level;Lappeng/api/stacks/AEKey;JZLio/github/langqi99/aeallpattern/internal/routing/ae2/crafting/ReservedStockCraftingRequester;Lio/github/langqi99/aeallpattern/internal/routing/ae2/crafting/CraftingRoutePolicy;)Lio/github/langqi99/aeallpattern/internal/routing/ae2/crafting/FastCraftingPlanner$FastAttempt;",
			at = @At("RETURN"), require = 0)
	private static void pei$seeAttempt(CallbackInfoReturnable<Object> cir) {
		Object attempt = cir.getReturnValue();
		if(attempt == null) {
			return;
		}
		try {
			boolean handled = (Boolean)attempt.getClass().getMethod("handled").invoke(attempt);
			Object plan = attempt.getClass().getMethod("plan").invoke(attempt);
			if(plan instanceof ICraftingPlan p) {
				Diagnostics.once("Tianshu attempt handled={} for {}: missing {}", handled, p.finalOutput(), Diagnostics.keys(p.missingItems()));
			}
			else {
				Diagnostics.once("Tianshu attempt handled={} (no plan)", handled);
			}
		}
		catch(ReflectiveOperationException | RuntimeException e) {
			Diagnostics.once("Tianshu attempt: could not read result: {}", e.toString());
		}
	}
}
