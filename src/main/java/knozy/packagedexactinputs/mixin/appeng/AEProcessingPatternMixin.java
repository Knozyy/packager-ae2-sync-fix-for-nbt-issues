package knozy.packagedexactinputs.mixin.appeng;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.crafting.pattern.AEProcessingPattern;
import knozy.packagedexactinputs.util.AEInputs;

/**
 * A processing pattern with gaps or repeated inputs pushes slot by slot and looks every slot up by
 * the pattern's exact key. AEProcessingInputMixin lets the plan extract a weak-components variant
 * instead (an energy cell with other data), which that lookup counted as 0: "Expected at least 1 of
 * ae2:energy_cell when pushing pattern" crashed the grid. When the exact keys do not cover the
 * pattern, push the extracted variants in the same slot order (AEInputs#planSparsePush). Otherwise
 * AE2's own code runs untouched.
 */
@Mixin(value = AEProcessingPattern.class, remap = false)
public abstract class AEProcessingPatternMixin {

	@Shadow
	@Final
	private List<GenericStack> sparseInputs;

	@Inject(method = "pushInputsToExternalInventory", at = @At("HEAD"), cancellable = true)
	private void pei$pushWeakComponents(KeyCounter[] inputHolder, IPatternDetails.PatternInputSink inputSink, CallbackInfo ci) {
		if(sparseInputs.size() == ((IPatternDetails)(Object)this).getInputs().length) {
			// AE2 pushes the extracted stacks as they are, variants included.
			return;
		}
		KeyCounter available = new KeyCounter();
		for(KeyCounter counter : inputHolder) {
			available.addAll(counter);
		}
		KeyCounter wanted = new KeyCounter();
		for(GenericStack input : sparseInputs) {
			if(input != null) {
				wanted.add(input.what(), input.amount());
			}
		}
		boolean exactCovers = true;
		for(var entry : wanted) {
			if(available.get(entry.getKey()) < entry.getLongValue()) {
				exactCovers = false;
				break;
			}
		}
		if(exactCovers) {
			return;
		}
		for(GenericStack stack : AEInputs.planSparsePush(sparseInputs, available)) {
			inputSink.pushInput(stack.what(), stack.amount());
		}
		ci.cancel();
	}
}
