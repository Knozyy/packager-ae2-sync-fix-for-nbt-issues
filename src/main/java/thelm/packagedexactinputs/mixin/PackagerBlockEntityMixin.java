package thelm.packagedexactinputs.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.block.entity.BaseBlockEntity;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedauto.block.entity.PackagerExtensionBlockEntity;
import thelm.packagedexactinputs.util.ExactInputs;
import thelm.packagedexactinputs.util.UseOtherItems;

/** Covers the Packager and the Packager Extension: both share the same slot layout and logic. */
@Mixin(value = {PackagerBlockEntity.class, PackagerExtensionBlockEntity.class}, remap = false)
public abstract class PackagerBlockEntityMixin {

	@Shadow
	public IPackagePattern currentPattern;

	@Unique
	private List<ItemStack> pei$before;

	@Inject(method = "finishProcess", at = @At("HEAD"))
	private void pei$snapshot(CallbackInfo ci) {
		BaseBlockEntity self = (BaseBlockEntity)(Object)this;
		pei$before = new ArrayList<>();
		for(ItemStack stack : self.getItemHandler().getStacks().subList(0, 9)) {
			pei$before.add(stack.copy());
		}
	}

	@Inject(method = "finishProcess", at = @At("TAIL"))
	private void pei$record(CallbackInfo ci) {
		BaseBlockEntity self = (BaseBlockEntity)(Object)this;
		List<ItemStack> before = pei$before;
		pei$before = null;
		if(before == null || currentPattern == null || !UseOtherItems.get(currentPattern.getRecipeInfo())) {
			return;
		}
		ItemStack output = self.getItemHandler().getStackInSlot(9);
		// canStart only allows an empty output slot, so a single fresh package is expected here.
		if(output.isEmpty() || output.getCount() != 1 || !(output.getItem() instanceof IPackageItem)) {
			return;
		}
		List<ItemStack> after = self.getItemHandler().getStacks().subList(0, 9);
		List<ItemStack> consumed = ExactInputs.consumed(before, after, currentPattern.getInputs());
		if(!consumed.isEmpty()) {
			ExactInputs.write(output, consumed);
		}
	}

	/**
	 * Packages that carry different real items must not merge into one stack,
	 * so with "use other items" on, only start a new package when the output slot is empty.
	 */
	@Inject(method = "canStart", at = @At("RETURN"), cancellable = true)
	private void pei$noStacking(CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ() && currentPattern != null && UseOtherItems.get(currentPattern.getRecipeInfo())) {
			BaseBlockEntity self = (BaseBlockEntity)(Object)this;
			if(!self.getItemHandler().getStackInSlot(9).isEmpty()) {
				cir.setReturnValue(false);
			}
		}
	}
}
