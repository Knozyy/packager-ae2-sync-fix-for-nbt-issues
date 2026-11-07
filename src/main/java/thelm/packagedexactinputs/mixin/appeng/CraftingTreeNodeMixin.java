package thelm.packagedexactinputs.mixin.appeng;

import java.lang.reflect.Field;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.IPatternDetails.IInput;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.CraftingTreeNode;
import appeng.crafting.CraftingTreeProcess;
import appeng.crafting.inv.CraftingSimulationState;
import thelm.packagedexactinputs.util.Diagnostics;

/** Diagnostics only: for every "Missing" item, which kind of pattern asked for it. */
@Mixin(value = CraftingTreeNode.class, remap = false)
public abstract class CraftingTreeNodeMixin {

	@Shadow
	@Final
	IInput parentInput;

	@Shadow
	@Final
	private CraftingTreeProcess parent;

	@Shadow
	@Final
	private AEKey what;

	@Inject(method = "request", at = @At(value = "INVOKE",
			target = "Lappeng/crafting/CraftingCalculation;addMissing(Lappeng/api/stacks/AEKey;J)V"), require = 0)
	private void pei$seeMissing(CraftingSimulationState inv, long requestedAmount, KeyCounter containerItems, CallbackInfo ci) {
		String pattern = "none (requested directly)";
		if(parent != null) {
			try {
				Field field = CraftingTreeProcess.class.getDeclaredField("details");
				field.setAccessible(true);
				IPatternDetails details = (IPatternDetails)field.get(parent);
				pattern = details.getClass().getName() + " " + details.getDefinition();
			}
			catch(ReflectiveOperationException | RuntimeException e) {
				pattern = "? (" + e + ")";
			}
		}
		Diagnostics.once("MISSING {}{} — asked by pattern {} through input {}", what,
				what instanceof AEItemKey item && item.getTag() != null ? item.getTag() : "",
				pattern, parentInput == null ? "-" : parentInput.getClass().getName());
	}
}
