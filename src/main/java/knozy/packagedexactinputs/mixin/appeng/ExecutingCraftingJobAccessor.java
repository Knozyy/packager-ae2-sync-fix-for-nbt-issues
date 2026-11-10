package knozy.packagedexactinputs.mixin.appeng;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import appeng.api.stacks.GenericStack;
import appeng.crafting.execution.ExecutingCraftingJob;
import appeng.crafting.inv.ListCraftingInventory;

/** The running job's bookkeeping, which AE2 keeps package-private. */
@Mixin(value = ExecutingCraftingJob.class, remap = false)
public interface ExecutingCraftingJobAccessor {

	@Accessor("waitingFor")
	ListCraftingInventory pei$getWaitingFor();

	@Accessor("finalOutput")
	GenericStack pei$getFinalOutput();

	@Accessor("finalOutput")
	void pei$setFinalOutput(GenericStack finalOutput);
}
