package thelm.packagedexactinputs.mixin;

import java.util.ArrayList;
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.item.ItemStack;
import thelm.packagedauto.api.IPackageItem;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import thelm.packagedexactinputs.util.ExactInputs;

@Mixin(value = PackagerBlockEntity.class, remap = false)
public abstract class PackagerBlockEntityMixin {

	@Unique
	private List<ItemStack> pei$before;

	@Inject(method = "finishProcess", at = @At("HEAD"))
	private void pei$snapshot(CallbackInfo ci) {
		PackagerBlockEntity self = (PackagerBlockEntity)(Object)this;
		pei$before = new ArrayList<>();
		for(ItemStack stack : self.getItemHandler().getStacks().subList(0, 9)) {
			pei$before.add(stack.copy());
		}
	}

	@Inject(method = "finishProcess", at = @At("TAIL"))
	private void pei$record(CallbackInfo ci) {
		PackagerBlockEntity self = (PackagerBlockEntity)(Object)this;
		List<ItemStack> before = pei$before;
		pei$before = null;
		if(before == null || self.currentPattern == null) {
			return;
		}
		ItemStack output = self.getItemHandler().getStackInSlot(9);
		// canStart only allows an empty output slot, so a single fresh package is expected here.
		if(output.isEmpty() || output.getCount() != 1 || !(output.getItem() instanceof IPackageItem)) {
			return;
		}
		List<ItemStack> after = self.getItemHandler().getStacks().subList(0, 9);
		List<ItemStack> consumed = ExactInputs.consumed(before, after, self.currentPattern.getInputs());
		if(!consumed.isEmpty()) {
			ExactInputs.write(output, consumed);
		}
	}

	/**
	 * Packages that carry different real items must not merge into one stack,
	 * so only start a new package when the output slot is empty.
	 */
	@Inject(method = "canStart", at = @At("RETURN"), cancellable = true)
	private void pei$noStacking(CallbackInfoReturnable<Boolean> cir) {
		if(cir.getReturnValueZ()) {
			PackagerBlockEntity self = (PackagerBlockEntity)(Object)this;
			if(!self.getItemHandler().getStackInSlot(9).isEmpty()) {
				cir.setReturnValue(false);
			}
		}
	}
}
