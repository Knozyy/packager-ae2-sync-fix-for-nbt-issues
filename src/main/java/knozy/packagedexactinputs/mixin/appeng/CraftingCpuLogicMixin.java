package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.crafting.execution.CraftingCpuLogic;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.crafting.inv.ListCraftingInventory;
import knozy.packagedexactinputs.util.ExactInputs;

/**
 * A crafting job only counts a result whose components are exactly the pattern's output. A recipe that
 * carries data over from its real inputs (Mekanism copies a machine's upgrades onto the factory
 * made from it) returns the expected item with extra data; AE2 stores it and the job waits forever.
 *
 * When such a stack comes back and the job is not waiting for it by its exact key, but is waiting
 * for the same item with no more data than it carries, move that wait over to the real key. AE2's
 * own insert then counts it, and the next pattern picks it up through the weak-components input rule. The
 * item itself is never changed.
 */
@Mixin(value = CraftingCpuLogic.class, remap = false)
public abstract class CraftingCpuLogicMixin {

	@Shadow
	private ExecutingCraftingJob job;

	@Inject(method = "insert", at = @At("HEAD"))
	private void pei$countRicherOutput(AEKey what, long amount, Actionable type, CallbackInfoReturnable<Long> cir) {
		// Simulations must not move anything: the real insert may never follow.
		if(type != Actionable.MODULATE || amount <= 0 || job == null
				|| !(what instanceof AEItemKey offered) || !offered.hasComponents()) {
			return;
		}
		ExecutingCraftingJobAccessor running = (ExecutingCraftingJobAccessor)(Object)job;
		ListCraftingInventory waitingFor = running.pei$getWaitingFor();
		if(waitingFor.list.get(what) > 0) {
			return;
		}
		AEItemKey expected = null;
		for(var entry : waitingFor.list) {
			if(entry.getLongValue() > 0 && entry.getKey() instanceof AEItemKey key && key.getItem() == offered.getItem()
					&& ExactInputs.matches(key.getReadOnlyStack(), offered.getReadOnlyStack())) {
				expected = key;
				break;
			}
		}
		if(expected == null) {
			return;
		}
		long moved = waitingFor.extract(expected, amount, Actionable.MODULATE);
		waitingFor.insert(what, moved, Actionable.MODULATE);
		GenericStack finalOutput = running.pei$getFinalOutput();
		if(finalOutput != null && expected.equals(finalOutput.what())) {
			// The amount still to deliver is tracked separately (remainingAmount).
			running.pei$setFinalOutput(new GenericStack(what, finalOutput.amount()));
		}
	}
}
